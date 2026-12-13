package com.gym.web;

import com.gym.algorithms.Backtracking;
import com.gym.algorithms.DynamicProgramming;
import com.gym.algorithms.GraphAlgorithms;
import com.gym.manager.GymLayout;
import com.gym.manager.GymManager;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Web endpoints for Unit 4 (Dijkstra, knapsack) and Unit 5 (N-Queens, subset-sum).
 */
public class AdvancedApi {

    private interface Handler { void handle(HttpExchange ex) throws Exception; }

    public static void register(HttpServer server, GymManager gym) {
        // ---- Unit 4: routes & planning ----
        AuthService.route(server,"/api/layout/zones", safe(AdvancedApi::zones));
        AuthService.route(server,"/api/layout/dijkstra", safe(AdvancedApi::dijkstra));
        AuthService.route(server,"/api/plan/wishlist", safe(AdvancedApi::wishlist));
        AuthService.route(server,"/api/plan/knapsack", safe(AdvancedApi::knapsack));

        // ---- Unit 5: backtracking ----
        AuthService.route(server,"/api/solve/nqueens", safe(AdvancedApi::nQueens));
        AuthService.route(server,"/api/solve/subsetsum", safe(AdvancedApi::subsetSum));
    }

    // =====================================================================
    // Unit 4
    // =====================================================================

    private static void zones(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"zones\":").append(strArr(GymLayout.ZONES));
        sb.append(",\"short\":").append(strArr(GymLayout.SHORT));
        sb.append(",\"edges\":[");
        for (int i = 0; i < GymLayout.CORRIDORS.length; i++) {
            int[] c = GymLayout.CORRIDORS[i];
            if (i > 0) sb.append(",");
            sb.append("{\"a\":").append(q(GymLayout.ZONES[c[0]]))
              .append(",\"b\":").append(q(GymLayout.ZONES[c[1]]))
              .append(",\"weight\":").append(c[2]).append("}");
        }
        sb.append("]}");
        respond(ex, 200, sb.toString());
    }

    private static void dijkstra(HttpExchange ex) throws IOException {
        Map<String, String> p = params(ex);
        int from = zoneParam(p, "from", 0);
        int to = zoneParam(p, "to", 5);
        boolean[] closed = parseClosed(p.get("closed"));

        String note = "";
        boolean reachable = false;
        int distance = 0;
        List<Integer> path = new ArrayList<>();

        if (closed[from] || closed[to]) {
            note = "The start or destination zone is closed for maintenance.";
        } else {
            GraphAlgorithms.ShortestPaths sp = GraphAlgorithms.dijkstra(GymLayout.weights(), from, closed);
            if (sp.dist[to] < GraphAlgorithms.INF) {
                reachable = true;
                distance = sp.dist[to];
                path = sp.pathTo(to);
            } else {
                note = "No open route exists between these zones.";
            }
        }
        respond(ex, 200, "{\"from\":" + q(GymLayout.ZONES[from]) + ",\"to\":" + q(GymLayout.ZONES[to])
                + ",\"reachable\":" + reachable
                + ",\"distance\":" + (reachable ? String.valueOf(distance) : "null")
                + ",\"path\":" + zoneNames(path) + ",\"note\":" + q(note) + "}");
    }

    private static void wishlist(HttpExchange ex) throws IOException {
        respond(ex, 200, "{\"items\":" + itemsJson(allIndexes(), true) + "}");
    }

    private static void knapsack(HttpExchange ex) throws IOException {
        int budget = intParam(params(ex), "budget", 100);
        if (budget < 0 || budget > 1000) throw new IllegalArgumentException("Budget must be between 0 and 1000 (Rs. thousand).");
        DynamicProgramming.KnapsackResult r = DynamicProgramming.knapsack(GymLayout.WISH_COST, GymLayout.WISH_VALUE, budget);
        respond(ex, 200, "{\"budget\":" + budget + ",\"totalCost\":" + r.totalCost + ",\"totalValue\":" + r.totalValue
                + ",\"chosen\":" + itemsJson(r.chosen, true) + "}");
    }

    // =====================================================================
    // Unit 5
    // =====================================================================

    private static void nQueens(HttpExchange ex) throws IOException {
        int n = intParam(params(ex), "n", 8);
        if (n < 1 || n > 12) throw new IllegalArgumentException("Board size must be between 1 and 12.");
        Backtracking.NQueensResult r = Backtracking.nQueens(n);

        StringBuilder board = new StringBuilder("[");
        if (r.firstSolution != null) {
            for (int row = 0; row < n; row++) {
                if (row > 0) board.append(",");
                StringBuilder line = new StringBuilder();
                for (int col = 0; col < n; col++) line.append(r.firstSolution[row] == col ? 'Q' : '.');
                board.append(q(line.toString()));
            }
        }
        board.append("]");
        respond(ex, 200, "{\"n\":" + n + ",\"solutionCount\":" + r.solutionCount + ",\"board\":" + board + "}");
    }

    private static void subsetSum(HttpExchange ex) throws IOException {
        int target = intParam(params(ex), "target", 70);
        if (target < 1 || target > 1000) throw new IllegalArgumentException("Target must be between 1 and 1000 (Rs. thousand).");
        Backtracking.SubsetSumResult r = Backtracking.subsetSum(GymLayout.WISH_COST, target);
        boolean found = !r.firstSubset.isEmpty();
        respond(ex, 200, "{\"target\":" + target + ",\"found\":" + found + ",\"solutionCount\":" + r.count
                + ",\"items\":" + itemsJson(r.firstSubset, false) + "}");
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private static HttpHandler safe(Handler h) {
        return ex -> {
            try {
                h.handle(ex);
            } catch (IllegalArgumentException e) {
                respond(ex, 400, "{\"error\":" + q(e.getMessage()) + "}");
            } catch (Exception e) {
                respond(ex, 500, "{\"error\":" + q("Something went wrong: " + e) + "}");
            }
        };
    }

    private static Map<String, String> params(HttpExchange ex) {
        return JsonUtil.parseParams(ex.getRequestURI().getRawQuery());
    }

    private static int intParam(Map<String, String> p, String key, int def) {
        String v = p.get(key);
        if (v == null || v.trim().isEmpty()) return def;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + key + "' must be a whole number.");
        }
    }

    private static int zoneParam(Map<String, String> p, String key, int def) {
        int z = intParam(p, key, def);
        if (z < 0 || z >= GymLayout.ZONES.length) throw new IllegalArgumentException("Unknown zone number: " + z);
        return z;
    }

    /** "2,5" -> closed[2] = closed[5] = true */
    private static boolean[] parseClosed(String raw) {
        boolean[] closed = new boolean[GymLayout.ZONES.length];
        if (raw == null || raw.trim().isEmpty()) return closed;
        for (String part : raw.split(",")) {
            if (part.trim().isEmpty()) continue;
            int z;
            try {
                z = Integer.parseInt(part.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Closed zones must be numbers like 2,5.");
            }
            if (z < 0 || z >= closed.length) throw new IllegalArgumentException("Unknown zone number: " + z);
            closed[z] = true;
        }
        return closed;
    }

    private static List<Integer> allIndexes() {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < GymLayout.WISH_NAMES.length; i++) all.add(i);
        return all;
    }

    private static String itemsJson(List<Integer> idx, boolean withValue) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < idx.size(); i++) {
            int k = idx.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"name\":").append(q(GymLayout.WISH_NAMES[k])).append(",\"cost\":").append(GymLayout.WISH_COST[k]);
            if (withValue) sb.append(",\"value\":").append(GymLayout.WISH_VALUE[k]);
            sb.append("}");
        }
        return sb.append("]").toString();
    }

    private static String zoneNames(List<Integer> idx) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < idx.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(q(GymLayout.ZONES[idx.get(i)]));
        }
        return sb.append("]").toString();
    }

    private static String q(String s) { return "\"" + JsonUtil.esc(s) + "\""; }

    private static String strArr(String[] a) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(","); sb.append(q(a[i])); }
        return sb.append("]").toString();
    }

    private static void respond(HttpExchange ex, int status, String json) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = json.getBytes("UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }
}