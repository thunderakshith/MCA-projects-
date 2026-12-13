package com.gym.web;

/**
 * Minimal JSON helper (escaping + simple query-string parsing).
 * No external JSON library needed - keeps the project dependency-free,
 * which matters since a classroom machine may not have internet access
 * to download Maven/Gradle dependencies.
 */
public class JsonUtil {

    public static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Parses "a=1&b=2" (URL-decoded) into a Map, used for both query strings and form-encoded POST bodies. */
    public static java.util.Map<String, String> parseParams(String raw) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx < 0) continue;
            try {
                String key = java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8");
                String value = java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8");
                map.put(key, value);
            } catch (Exception ignored) { }
        }
        return map;
    }
}
