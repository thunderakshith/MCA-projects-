package com.gym.web;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Login system for the Gym Management web app.
 *
 * What it does
 *  - Staff accounts live in memory. Passwords are NEVER stored: only a salted
 *    PBKDF2 hash (65,536 rounds of HMAC-SHA256) is kept.
 *  - A correct login creates a session: a random 256-bit token kept on the
 *    server and sent to the browser in an HttpOnly cookie (JavaScript on the
 *    page cannot read it). Sessions expire after 30 minutes without activity.
 *  - 5 wrong attempts for a username locks that username for 60 seconds.
 *    Unknown usernames are tracked the same way, and the error message is the
 *    same either way, so an attacker cannot discover which usernames exist.
 *  - A request filter protects EVERY page and API endpoint registered through
 *    {@link #route}: no valid session = redirect to the login page (pages) or
 *    HTTP 401 (API calls). Only the login page, its stylesheet and the three
 *    /api/auth/* endpoints are public.
 *
 * To add another staff member, add a line to the static block below, e.g.
 *     addAccount("reception", "SomeStrongPassword1", "Front Desk");
 */
public class AuthService {

    // ---------------- settings ----------------
    private static final String COOKIE_NAME = "gymsession";
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = Long.getLong("gym.lockSeconds", 60L) * 1000;
    private static final long IDLE_MILLIS = Long.getLong("gym.idleSeconds", 30L * 60) * 1000;
    private static final int PBKDF2_ROUNDS = 65_536;
    private static final int MAX_FIELD_LENGTH = 200;

    private static final SecureRandom RANDOM = new SecureRandom();

    // ---------------- data ----------------
    private static class Account {
        final String username, displayName;
        final byte[] salt, hash;
        Account(String username, String displayName, byte[] salt, byte[] hash) {
            this.username = username; this.displayName = displayName; this.salt = salt; this.hash = hash;
        }
    }

    private static class Session {
        final String username;
        volatile long lastSeen;
        Session(String username, long lastSeen) { this.username = username; this.lastSeen = lastSeen; }
    }

    private static class Attempts {
        int failures;
        long lockedUntil;
        long touched;
    }

    private static final Map<String, Account> accounts = new ConcurrentHashMap<>();
    private static final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private static final Map<String, Attempts> attempts = new HashMap<>();   // always used inside synchronized(attempts)
    private static final Account DECOY;   // checked when the username does not exist, so timing doesn't give it away

    static {
        // ---- staff accounts (change the password here before a real deployment!) ----
        addAccount("admin", "Gym@2026", "Administrator");

        byte[] salt = randomBytes(16);
        DECOY = new Account("decoy", "decoy", salt, hash(randomHex(16), salt));
    }

    private static void addAccount(String username, String password, String displayName) {
        byte[] salt = randomBytes(16);
        String key = username.trim().toLowerCase();
        accounts.put(key, new Account(key, displayName, salt, hash(password, salt)));
    }

    // =====================================================================
    // Password hashing and tokens
    // =====================================================================

    private static byte[] hash(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ROUNDS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing is not available on this Java installation", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RANDOM.nextBytes(b);
        return b;
    }

    private static String randomHex(int bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : randomBytes(bytes)) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    // =====================================================================
    // Login / sessions
    // =====================================================================

    static class AuthException extends Exception {
        final int status;
        AuthException(int status, String message) { super(message); this.status = status; }
    }

    /** Checks the credentials. On success returns {sessionToken, username, displayName}. */
    static String[] login(String rawUsername, String password) throws AuthException {
        String key = rawUsername == null ? "" : rawUsername.trim().toLowerCase();
        if (key.length() > 64) key = key.substring(0, 64);
        long now = System.currentTimeMillis();
        purgeExpiredSessions(now);

        synchronized (attempts) {
            purgeStaleAttempts(now);
            Attempts a = attempts.get(key);
            if (a != null && a.lockedUntil > now) {
                long wait = (a.lockedUntil - now + 999) / 1000;
                throw new AuthException(429, "Too many failed attempts. Try again in " + wait + " seconds.");
            }
        }

        Account account = accounts.get(key);
        Account toCheck = (account != null) ? account : DECOY;       // same amount of work either way
        boolean badInput = password == null || password.isEmpty() || password.length() > MAX_FIELD_LENGTH;
        byte[] candidate = hash(badInput ? "" : password, toCheck.salt);
        boolean ok = account != null && !badInput && MessageDigest.isEqual(candidate, toCheck.hash);

        synchronized (attempts) {
            if (!ok) {
                Attempts a = attempts.computeIfAbsent(key, k -> new Attempts());
                a.touched = now;
                a.failures++;
                if (a.failures >= MAX_FAILED_ATTEMPTS) {
                    a.failures = 0;
                    a.lockedUntil = now + LOCK_MILLIS;
                }
                throw new AuthException(401, "Wrong username or password.");
            }
            attempts.remove(key);
        }

        String token = randomHex(32);
        sessions.put(token, new Session(account.username, now));
        return new String[]{token, account.username, account.displayName};
    }

    /** Returns the signed-in username for this request, or null. Refreshes the idle timer. */
    static String currentUser(HttpExchange ex) {
        String token = tokenFrom(ex);
        if (token == null) return null;
        Session s = sessions.get(token);
        if (s == null) return null;
        long now = System.currentTimeMillis();
        if (now - s.lastSeen > IDLE_MILLIS) {
            sessions.remove(token);
            return null;
        }
        s.lastSeen = now;
        return s.username;
    }

    private static String tokenFrom(HttpExchange ex) {
        List<String> headers = ex.getRequestHeaders().get("Cookie");
        if (headers == null) return null;
        String prefix = COOKIE_NAME + "=";
        for (String header : headers) {
            for (String part : header.split(";")) {
                String p = part.trim();
                if (p.startsWith(prefix)) return p.substring(prefix.length());
            }
        }
        return null;
    }

    private static void purgeExpiredSessions(long now) {
        sessions.values().removeIf(s -> now - s.lastSeen > IDLE_MILLIS);
    }

    private static void purgeStaleAttempts(long now) {
        if (attempts.size() > 200) {
            attempts.values().removeIf(a -> now - a.touched > LOCK_MILLIS * 2);
        }
    }

    // =====================================================================
    // The guard: every page / API call goes through this
    // =====================================================================

    private static boolean isPublic(String path) {
        return path.equals("/login.html")
                || path.equals("/style.css")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/status")
                || path.equals("/api/auth/logout");
    }

    private static final Filter GUARD = new Filter() {
        @Override
        public void doFilter(HttpExchange ex, Filter.Chain chain) throws IOException {
            ex.getResponseHeaders().set("Cache-Control", "no-store");   // don't let the back button show old pages
            String path = ex.getRequestURI().getPath();
            if (path == null) path = "";

            if (isPublic(path) || currentUser(ex) != null) {
                chain.doFilter(ex);
            } else if (path.startsWith("/api/")) {
                json(ex, 401, "{\"error\":\"Please sign in first.\"}");
            } else {
                ex.getResponseHeaders().set("Location", "/login.html");
                ex.sendResponseHeaders(302, -1);
                ex.close();
            }
        }

        @Override
        public String description() { return "Only lets signed-in users through"; }
    };

    /** Use this instead of server.createContext(...) so the context is protected by the login. */
    public static HttpContext route(HttpServer server, String path, HttpHandler handler) {
        HttpContext context = server.createContext(path, handler);
        context.getFilters().add(GUARD);
        return context;
    }

    // =====================================================================
    // /api/auth/* endpoints
    // =====================================================================

    public static void register(HttpServer server) {
        route(server, "/api/auth/login", AuthService::handleLogin);
        route(server, "/api/auth/status", AuthService::handleStatus);
        route(server, "/api/auth/logout", AuthService::handleLogout);
    }

    private static void handleLogin(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) {
            json(ex, 405, "{\"error\":\"Use POST to sign in.\"}");
            return;
        }
        Map<String, String> form = JsonUtil.parseParams(readBody(ex));
        try {
            String[] result = login(form.get("username"), form.get("password"));
            // HttpOnly: page scripts can't read it. SameSite=Strict: other websites can't make the browser send it.
            ex.getResponseHeaders().add("Set-Cookie", COOKIE_NAME + "=" + result[0] + "; Path=/; HttpOnly; SameSite=Strict");
            json(ex, 200, "{\"ok\":true,\"user\":\"" + JsonUtil.esc(result[1]) + "\",\"displayName\":\"" + JsonUtil.esc(result[2]) + "\"}");
        } catch (AuthException e) {
            json(ex, e.status, "{\"error\":\"" + JsonUtil.esc(e.getMessage()) + "\"}");
        }
    }

    private static void handleStatus(HttpExchange ex) throws IOException {
        String user = currentUser(ex);
        if (user == null) {
            json(ex, 200, "{\"loggedIn\":false}");
        } else {
            Account a = accounts.get(user);
            json(ex, 200, "{\"loggedIn\":true,\"user\":\"" + JsonUtil.esc(user) + "\",\"displayName\":\""
                    + JsonUtil.esc(a == null ? user : a.displayName) + "\"}");
        }
    }

    private static void handleLogout(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) {
            json(ex, 405, "{\"error\":\"Use POST to sign out.\"}");
            return;
        }
        String token = tokenFrom(ex);
        if (token != null) sessions.remove(token);          // the session dies on the SERVER, not just in the browser
        ex.getResponseHeaders().add("Set-Cookie", COOKIE_NAME + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
        json(ex, 200, "{\"ok\":true}");
    }

    // =====================================================================
    // small helpers
    // =====================================================================

    private static String readBody(HttpExchange ex) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] tmp = new byte[1024];
        int n;
        try (InputStream in = ex.getRequestBody()) {
            while (buf.size() < 8192 && (n = in.read(tmp)) != -1) buf.write(tmp, 0, n);   // never read more than 8 KB
        }
        return buf.toString("UTF-8");
    }

    private static void json(HttpExchange ex, int status, String body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = body.getBytes("UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }
}