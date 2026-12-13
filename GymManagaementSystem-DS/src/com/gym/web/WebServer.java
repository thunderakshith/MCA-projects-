package com.gym.web;

import com.gym.algorithms.InfixToPostfix;
import com.gym.ds.CustomStack;
import com.gym.manager.GymManager;
import com.gym.model.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.util.List;
import java.util.Map;

/**
 * Backend web server for the Gym Management System.
 *
 * Uses only com.sun.net.httpserver.HttpServer (built into the JDK) so the
 * project needs zero external dependencies / no Maven or Gradle setup -
 * everything still compiles with a plain `javac`.
 *
 * All the data-structure logic (linked list, circular list, stacks, queues,
 * priority queue, graph) lives untouched in GymManager / ds / model /
 * algorithms - this class is purely a thin HTTP layer on top of it that the
 * browser frontend (web/index.html + app.js) talks to via fetch().
 */
public class WebServer {

    private static final GymManager gym = new GymManager();
    private static final int PORT = 8080;
    private static final Path WEB_ROOT = Paths.get("web"); // run from project root

    public static void main(String[] args) throws IOException {
        seedSampleData();

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // ---- Static frontend files ----
        AuthService.route(server,"/", WebServer::serveStatic);

        // ---- Members ----
        AuthService.route(server,"/api/members", WebServer::handleMembers);
        AuthService.route(server,"/api/members/search", WebServer::handleMemberSearch);
        AuthService.route(server,"/api/members/delete", WebServer::handleMemberDelete);

        // ---- Trainers ----
        
        AuthService.route(server,"/api/trainers", WebServer::handleTrainers);
        AuthService.route(server,"/api/trainers/assign", WebServer::handleTrainerAssign);

        // ---- Classes ----
        AuthService.route(server,"/api/classes", WebServer::handleClasses);
        AuthService.route(server,"/api/classes/enroll", WebServer::handleEnroll);
        AuthService.route(server,"/api/classes/checkin", WebServer::handleCheckIn);
        AuthService.route(server,"/api/classes/conflicts", WebServer::handleConflicts);

        // ---- Equipment ----
        AuthService.route(server,"/api/equipment", WebServer::handleEquipment);
        AuthService.route(server,"/api/equipment/delete", WebServer::handleEquipmentDelete);

        // ---- Billing ----
        AuthService.route(server,"/api/billing/pay", WebServer::handlePay);
        AuthService.route(server,"/api/billing/history", WebServer::handleHistory);
        AuthService.route(server,"/api/billing/undo", WebServer::handleUndo);

        AuthService.route(server,"/api/trees/bst-search", WebServer::handleBstSearch);
        AuthService.route(server,"/api/trees/bst-sorted", WebServer::handleBstSorted);
        AuthService.route(server,"/api/trees/bst-height", WebServer::handleBstHeight);
        AuthService.route(server,"/api/trees/avl-search", WebServer::handleAvlSearch);
        AuthService.route(server,"/api/trees/avl-sorted", WebServer::handleAvlSorted);
        AuthService.route(server,"/api/trees/avl-height", WebServer::handleAvlHeight);
        
        
        // Phase 3: Sorting & Searching
        AuthService.route(server,"/api/sort/members-merge", WebServer::handleMembersMergeSort);
        AuthService.route(server,"/api/search/member-linear", WebServer::handleMemberLinearSearch);
        AuthService.route(server,"/api/search/member-binary", WebServer::handleMemberBinarySearch);
        server.setExecutor(null);

        // ---- Unit 1 algorithm demos ----
        AuthService.route(server,"/api/algo/infix", WebServer::handleInfix);
        AdvancedApi.register(server, gym);
        AuthService.register(server);
        server.setExecutor(null);
        server.start();
        System.out.println("Gym Management web server running at http://localhost:" + PORT);
    }

    // ==================== STATIC FILE SERVING ====================

    private static void serveStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = WEB_ROOT.resolve(path.substring(1)).normalize();

        if (!file.startsWith(WEB_ROOT) || !Files.exists(file) || Files.isDirectory(file)) {
            respondText(ex, 404, "Not found");
            return;
        }
        byte[] bytes = Files.readAllBytes(file);
        String contentType = guessContentType(file.toString());
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static String guessContentType(String filename) {
        if (filename.endsWith(".html")) return "text/html; charset=utf-8";
        if (filename.endsWith(".css")) return "text/css; charset=utf-8";
        if (filename.endsWith(".js")) return "application/javascript; charset=utf-8";
        return "application/octet-stream";
    }

    // ==================== MEMBERS ====================

    private static void handleMembers(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("GET")) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Member m : gym.getAllMembers()) {
                if (!first) sb.append(",");
                sb.append(m.toJson());
                first = false;
            }
            sb.append("]");
            respondJson(ex, 200, sb.toString());
        } else if (ex.getRequestMethod().equals("POST")) {
            Map<String, String> p = JsonUtil.parseParams(readBody(ex));
            Member m = new Member(p.get("id"), p.get("name"), p.get("contact"), p.get("membershipType"));
            gym.registerMember(m);
            respondJson(ex, 200, m.toJson());
        } else {
            respondText(ex, 405, "Method not allowed");
        }
    }

    private static void handleMemberSearch(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
        String q = p.getOrDefault("q", "");
        List<Member> results = gym.searchMembersByName(q);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < results.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(results.get(i).toJson());
        }
        sb.append("]");
        respondJson(ex, 200, sb.toString());
    }

    private static void handleMemberDelete(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        boolean removed = gym.removeMember(p.get("id"));
        respondJson(ex, 200, "{\"removed\":" + removed + "}");
    }

    // ==================== TRAINERS ====================

    private static void handleTrainers(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("GET")) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Trainer t : gym.getAllTrainers()) {
                if (!first) sb.append(",");
                sb.append(t.toJson());
                first = false;
            }
            sb.append("]");
            respondJson(ex, 200, sb.toString());
        } else if (ex.getRequestMethod().equals("POST")) {
            Map<String, String> p = JsonUtil.parseParams(readBody(ex));
            Trainer t = new Trainer(p.get("id"), p.get("name"), p.get("specialization"));
            gym.addTrainer(t);
            respondJson(ex, 200, t.toJson());
        } else {
            respondText(ex, 405, "Method not allowed");
        }
    }

    private static void handleTrainerAssign(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        Member m = gym.findMemberById(p.get("memberId"));
        if (m == null) { respondJson(ex, 404, "{\"error\":\"Member not found\"}"); return; }
        Trainer t = gym.assignTrainerRoundRobin(m);
        if (t == null) { respondJson(ex, 400, "{\"error\":\"No trainers available\"}"); return; }
        respondJson(ex, 200, t.toJson());
    }

    // ==================== CLASSES ====================

    private static void handleClasses(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("GET")) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (GymClass c : gym.getAllClasses()) {
                if (!first) sb.append(",");
                sb.append(c.toJson());
                first = false;
            }
            sb.append("]");
            respondJson(ex, 200, sb.toString());
        } else if (ex.getRequestMethod().equals("POST")) {
            Map<String, String> p = JsonUtil.parseParams(readBody(ex));
            GymClass c = new GymClass(
                p.get("id"), p.get("name"), p.get("trainerId"),
                Integer.parseInt(p.get("startHour")), Integer.parseInt(p.get("endHour")),
                Integer.parseInt(p.get("capacity")));
            List<String> conflicts = gym.addClass(c);
            StringBuilder conf = new StringBuilder("[");
            for (int i = 0; i < conflicts.size(); i++) {
                if (i > 0) conf.append(",");
                conf.append("\"").append(JsonUtil.esc(conflicts.get(i))).append("\"");
            }
            conf.append("]");
            respondJson(ex, 200, "{\"gymClass\":" + c.toJson() + ",\"conflicts\":" + conf + "}");
        } else {
            respondText(ex, 405, "Method not allowed");
        }
    }

    private static void handleEnroll(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        String result = gym.enroll(p.get("classId"), p.get("memberId"));
        respondJson(ex, 200, "{\"message\":\"" + JsonUtil.esc(result) + "\"}");
    }

    private static void handleCheckIn(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        gym.checkIn(p.get("memberId"), p.get("classId"));
        respondJson(ex, 200, "{\"status\":\"checked in\"}");
    }

    private static void handleConflicts(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
        List<String> cluster = gym.getConflictCluster(p.getOrDefault("classId", ""));
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < cluster.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(JsonUtil.esc(cluster.get(i))).append("\"");
        }
        sb.append("]");
        respondJson(ex, 200, sb.toString());
    }

    // ==================== EQUIPMENT ====================

    private static void handleEquipment(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("GET")) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Equipment e : gym.getAllEquipment()) {
                if (!first) sb.append(",");
                sb.append(e.toJson());
                first = false;
            }
            sb.append("]");
            respondJson(ex, 200, sb.toString());
        } else if (ex.getRequestMethod().equals("POST")) {
            Map<String, String> p = JsonUtil.parseParams(readBody(ex));
            Equipment e = new Equipment(p.get("id"), p.get("name"), Integer.parseInt(p.get("quantity")), p.get("status"));
            gym.addEquipment(e);
            respondJson(ex, 200, e.toJson());
        } else {
            respondText(ex, 405, "Method not allowed");
        }
    }

    private static void handleEquipmentDelete(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        boolean removed = gym.removeEquipment(p.get("id"));
        respondJson(ex, 200, "{\"removed\":" + removed + "}");
    }

    // ==================== BILLING ====================

    private static void handlePay(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        gym.recordPayment(p.get("memberId"), Double.parseDouble(p.get("amount")), p.get("description"));
        respondJson(ex, 200, "{\"status\":\"recorded\"}");
    }

    private static void handleHistory(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
        CustomStack<Transaction> stack = gym.getPaymentHistory(p.getOrDefault("memberId", ""));
        StringBuilder sb = new StringBuilder("[");
        if (stack != null && !stack.isEmpty()) {
            Transaction[] arr = stack.toArrayMostRecentFirst(new Transaction[stack.size()]);
            for (int i = 0; i < arr.length; i++) {
                if (i > 0) sb.append(",");
                sb.append(arr[i].toJson());
            }
        }
        sb.append("]");
        respondJson(ex, 200, sb.toString());
    }

    private static void handleUndo(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        Transaction t = gym.undoLastPayment(p.get("memberId"));
        respondJson(ex, 200, t == null ? "{\"undone\":null}" : "{\"undone\":" + t.toJson() + "}");
    }

    // ==================== UNIT 1 ALGORITHM DEMOS ====================

    private static void handleInfix(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(readBody(ex));
        try {
            String result = InfixToPostfix.convert(p.get("expression"));
            respondJson(ex, 200, "{\"result\":\"" + JsonUtil.esc(result) + "\"}");
        } catch (Exception e) {
            respondJson(ex, 400, "{\"error\":\"" + JsonUtil.esc(e.getMessage()) + "\"}");
        }
    }

    

    

    // ==================== HELPERS ====================
    private static void handleBstSearch(HttpExchange ex) throws IOException {
    Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
    Member m = gym.findMemberByIdBST(p.getOrDefault("id", ""));
    respondJson(ex, 200, m == null ? "{\"found\":false}" : m.toJson());
    }

    private static void handleBstSorted(HttpExchange ex) throws IOException {
    List<Member> sorted = gym.getMembersSortedByBST();
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < sorted.size(); i++) { if (i > 0) sb.append(","); sb.append(sorted.get(i).toJson()); }
    sb.append("]");
    respondJson(ex, 200, sb.toString());
    }

    private static void handleBstHeight(HttpExchange ex) throws IOException {
    int n = gym.getAllMembers().size();
    int ideal = Math.max(1, (int) Math.ceil(Math.log(n + 1) / Math.log(2)));
    respondJson(ex, 200, "{\"height\":" + gym.getMemberBSTHeight() + ",\"idealHeight\":" + ideal + ",\"nodeCount\":" + n + "}");
    }

    private static void handleAvlSearch(HttpExchange ex) throws IOException {
    Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
    Equipment e = gym.findEquipmentByIdAVL(p.getOrDefault("id", ""));
    respondJson(ex, 200, e == null ? "{\"found\":false}" : e.toJson());
    }

    private static void handleAvlSorted(HttpExchange ex) throws IOException {
    List<Equipment> sorted = gym.getEquipmentSortedByAVL();
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < sorted.size(); i++) { if (i > 0) sb.append(","); sb.append(sorted.get(i).toJson()); }
    sb.append("]");
    respondJson(ex, 200, sb.toString());
    }

    private static void handleAvlHeight(HttpExchange ex) throws IOException {
    int n = gym.getAllEquipment().size();
    int ideal = Math.max(1, (int) Math.ceil(Math.log(n + 1) / Math.log(2)));
    respondJson(ex, 200, "{\"height\":" + gym.getEquipmentAVLHeight() + ",\"idealHeight\":" + ideal + ",\"nodeCount\":" + n + "}");
    }

        private static void handleDfs(HttpExchange ex) throws IOException {
    Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
    List<String> bfs = gym.getConflictCluster(p.getOrDefault("classId", ""));
    StringBuilder bfsSb = new StringBuilder("[");
    for (int i = 0; i < bfs.size(); i++) { if (i > 0) bfsSb.append(","); bfsSb.append("\"").append(JsonUtil.esc(bfs.get(i))).append("\""); }
    bfsSb.append("]");
    respondJson(ex, 200, "{\"bfs\":" + bfsSb + ",\"dfs\":[]}");
    }

    // ---------- Phase 3 handlers ----------
    private static void handleMembersMergeSort(HttpExchange ex) throws IOException {
        List<Member> list = gym.getMembersSortedByNameMergeSort();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) { if (i > 0) sb.append(","); sb.append(list.get(i).toJson()); }
        respondJson(ex, 200, sb.append("]").toString());
    }

    
    

    

    private static void handleMemberLinearSearch(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
        Member m = gym.findMemberByContactLinear(p.getOrDefault("contact", ""));
        respondJson(ex, 200, m == null ? "{\"found\":false}" : m.toJson());
    }

    private static void handleMemberBinarySearch(HttpExchange ex) throws IOException {
        Map<String, String> p = JsonUtil.parseParams(ex.getRequestURI().getQuery());
        Member m = gym.findMemberByIdBinarySearch(p.getOrDefault("id", ""));
        respondJson(ex, 200, m == null ? "{\"found\":false}" : m.toJson());
    }

    private static String readBody(HttpExchange ex) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] tmp = new byte[1024];
        int n;
        try (InputStream is = ex.getRequestBody()) {
            while ((n = is.read(tmp)) != -1) buf.write(tmp, 0, n);
        }
        return buf.toString("UTF-8");
    }

    private static void respondJson(HttpExchange ex, int status, String json) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = json.getBytes("UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static void respondText(HttpExchange ex, int status, String text) throws IOException {
        byte[] bytes = text.getBytes("UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    // ==================== SAMPLE DATA ====================

    private static void seedSampleData() {
        gym.registerMember(new Member("M1", "Rahul Sharma", "9990001111", "Premium"));
        gym.registerMember(new Member("M2", "Anita Rao", "9990002222", "Basic"));

        gym.addTrainer(new Trainer("T1", "Vikram Singh", "Strength"));
        gym.addTrainer(new Trainer("T2", "Priya Nair", "Yoga"));

        gym.addEquipment(new Equipment("E1", "Treadmill", 5, "Available"));
        gym.addEquipment(new Equipment("E2", "Dumbbell Set", 20, "Available"));

        gym.addClass(new GymClass("C1", "Morning Yoga", "T2", 6, 7, 15));
        gym.addClass(new GymClass("C2", "Strength Circuit", "T1", 7, 8, 10));

        gym.recordPayment("M1", 1500.0, "Monthly fee - Premium");
    }
}
