package com.gym.algorithms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Dynamic programming from syllabus Unit 4:
 *   - 0/1 Knapsack
 *   - Travelling Salesman Problem (Held-Karp)
 *
 * Dynamic programming = solve each small sub-problem once, remember the
 * answer in a table, and build bigger answers from smaller ones.
 */
public class DynamicProgramming {

    // ------------------------------------------------------------------
    // 0/1 Knapsack: pick items (each at most once) within a budget so the
    // total value is as large as possible.
    // dp[i][c] = best value using only the first i items with budget c.
    // O(n * capacity) time and space.
    // ------------------------------------------------------------------
    public static class KnapsackResult {
        public final List<Integer> chosen;   // item indexes
        public final int totalCost;
        public final int totalValue;

        KnapsackResult(List<Integer> chosen, int totalCost, int totalValue) {
            this.chosen = chosen;
            this.totalCost = totalCost;
            this.totalValue = totalValue;
        }
    }

    public static KnapsackResult knapsack(int[] cost, int[] value, int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("Budget cannot be negative.");
        int n = cost.length;
        int[][] dp = new int[n + 1][capacity + 1];

        for (int i = 1; i <= n; i++) {
            for (int c = 0; c <= capacity; c++) {
                dp[i][c] = dp[i - 1][c];                                   // skip item i
                if (cost[i - 1] <= c) {
                    dp[i][c] = Math.max(dp[i][c], dp[i - 1][c - cost[i - 1]] + value[i - 1]); // take item i
                }
            }
        }

        // Walk back through the table to find WHICH items were taken.
        List<Integer> chosen = new ArrayList<>();
        int c = capacity;
        int totalCost = 0;
        for (int i = n; i >= 1; i--) {
            if (dp[i][c] != dp[i - 1][c]) {
                chosen.add(i - 1);
                c -= cost[i - 1];
                totalCost += cost[i - 1];
            }
        }
        Collections.reverse(chosen);
        return new KnapsackResult(chosen, totalCost, dp[n][capacity]);
    }

    // ------------------------------------------------------------------
    // Travelling Salesman (Held-Karp): shortest round trip that visits every
    // node exactly once and returns to the start.
    // dp[mask][last] = shortest way to visit exactly the nodes in `mask`,
    // starting at `start` and currently standing at `last`.
    // O(2^n * n^2) time, O(2^n * n) space - fine for small n (we cap at 15).
    // ------------------------------------------------------------------
    public static class TspResult {
        public final List<Integer> tour;   // start ... start (empty if impossible)
        public final int distance;

        TspResult(List<Integer> tour, int distance) {
            this.tour = tour;
            this.distance = distance;
        }
    }

    public static TspResult tsp(int[][] d, int start) {
        int n = d.length;
        if (n > 15) throw new IllegalArgumentException("Too many stops for this demo (max 15).");
        final int INF = GraphAlgorithms.INF;

        if (n == 1) {
            List<Integer> single = new ArrayList<>();
            single.add(start);
            single.add(start);
            return new TspResult(single, 0);
        }

        int full = 1 << n;
        int[][] dp = new int[full][n];
        int[][] from = new int[full][n];
        for (int[] row : dp) java.util.Arrays.fill(row, INF);
        for (int[] row : from) java.util.Arrays.fill(row, -1);
        dp[1 << start][start] = 0;

        for (int mask = 0; mask < full; mask++) {
            for (int last = 0; last < n; last++) {
                if ((mask & (1 << last)) == 0 || dp[mask][last] >= INF) continue;
                for (int next = 0; next < n; next++) {
                    if ((mask & (1 << next)) != 0 || d[last][next] >= INF) continue;
                    int nm = mask | (1 << next);
                    int candidate = dp[mask][last] + d[last][next];
                    if (candidate < dp[nm][next]) {
                        dp[nm][next] = candidate;
                        from[nm][next] = last;
                    }
                }
            }
        }

        int best = INF;
        int bestLast = -1;
        for (int last = 0; last < n; last++) {
            if (last == start || dp[full - 1][last] >= INF || d[last][start] >= INF) continue;
            int total = dp[full - 1][last] + d[last][start];
            if (total < best) { best = total; bestLast = last; }
        }
        if (bestLast == -1) return new TspResult(new ArrayList<>(), INF);

        List<Integer> tour = new ArrayList<>();
        int mask = full - 1;
        int cur = bestLast;
        while (cur != -1) {
            tour.add(cur);
            int prev = from[mask][cur];
            mask ^= (1 << cur);
            cur = prev;
        }
        Collections.reverse(tour);   // start ... bestLast
        tour.add(start);             // return home
        return new TspResult(tour, best);
    }
}