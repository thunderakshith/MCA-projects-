package com.gym.algorithms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Graph algorithm from syllabus Unit 4 (greedy technique):
 *   - Dijkstra's algorithm (single-source shortest paths)
 *
 * The graph is a weight matrix: w[i][j] = corridor length, INF = no direct corridor.
 */
public class GraphAlgorithms {

    public static final int INF = 1_000_000;

    public static class ShortestPaths {
        public final int source;
        public final int[] dist;
        public final int[] prev;

        ShortestPaths(int source, int[] dist, int[] prev) {
            this.source = source;
            this.dist = dist;
            this.prev = prev;
        }

        /** Route from the source to target as a list of node indexes (empty if unreachable). */
        public List<Integer> pathTo(int target) {
            List<Integer> path = new ArrayList<>();
            if (dist[target] >= INF) return path;
            for (int v = target; v != -1; v = prev[v]) path.add(v);
            Collections.reverse(path);
            return path;
        }
    }

    /**
     * Dijkstra (greedy): repeatedly pick the closest unfinished zone, finalise it,
     * then update the distances of its neighbours. Zones in `blocked` are closed.
     * O(V^2) time.
     */
    public static ShortestPaths dijkstra(int[][] w, int source, boolean[] blocked) {
        int n = w.length;
        int[] dist = new int[n];
        int[] prev = new int[n];
        boolean[] done = new boolean[n];
        Arrays.fill(dist, INF);
        Arrays.fill(prev, -1);
        if (blocked != null && blocked[source]) return new ShortestPaths(source, dist, prev);

        dist[source] = 0;
        for (int step = 0; step < n; step++) {
            // greedy choice: the nearest zone not yet finalised
            int u = -1;
            for (int v = 0; v < n; v++) {
                if (!done[v] && dist[v] < INF && (u == -1 || dist[v] < dist[u])) u = v;
            }
            if (u == -1) break;              // nothing else is reachable
            done[u] = true;

            for (int v = 0; v < n; v++) {
                if (v == u || done[v] || w[u][v] >= INF) continue;
                if (blocked != null && blocked[v]) continue;
                int candidate = dist[u] + w[u][v];
                if (candidate < dist[v]) {
                    dist[v] = candidate;
                    prev[v] = u;
                }
            }
        }
        return new ShortestPaths(source, dist, prev);
    }
}