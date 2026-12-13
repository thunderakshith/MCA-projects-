package com.gym.algorithms;

import java.util.ArrayList;
import java.util.List;

/**
 * Backtracking from syllabus Unit 5:
 *   - N-Queens problem
 *   - Hamiltonian circuit problem
 *   - Subset-Sum problem
 *
 * Backtracking = build a solution one choice at a time; the moment a choice
 * can't possibly lead to a valid answer, undo it ("backtrack") and try the
 * next option, instead of exploring every possibility blindly.
 */
public class Backtracking {

    // ------------------------------------------------------------------
    // N-Queens: place n queens on an n x n board so no two share a row,
    // column or diagonal. One queen per row; we only choose the column.
    // ------------------------------------------------------------------
    public static class NQueensResult {
        public final int n;
        public final long solutionCount;
        public final int[] firstSolution;   // firstSolution[row] = column, or null if none

        NQueensResult(int n, long solutionCount, int[] firstSolution) {
            this.n = n;
            this.solutionCount = solutionCount;
            this.firstSolution = firstSolution;
        }
    }

    public static NQueensResult nQueens(int n) {
        if (n < 1) throw new IllegalArgumentException("Board size must be at least 1.");
        boolean[] colUsed = new boolean[n];
        boolean[] diagUsed = new boolean[2 * n - 1];   // row - col + (n-1)
        boolean[] antiUsed = new boolean[2 * n - 1];   // row + col
        int[] position = new int[n];
        long[] count = new long[1];
        int[][] first = new int[1][];
        placeQueen(0, n, colUsed, diagUsed, antiUsed, position, count, first);
        return new NQueensResult(n, count[0], first[0]);
    }

    private static void placeQueen(int row, int n, boolean[] colUsed, boolean[] diagUsed, boolean[] antiUsed,
                                   int[] position, long[] count, int[][] first) {
        if (row == n) {
            count[0]++;
            if (first[0] == null) first[0] = position.clone();
            return;
        }
        for (int col = 0; col < n; col++) {
            int d = row - col + n - 1;
            int a = row + col;
            if (colUsed[col] || diagUsed[d] || antiUsed[a]) continue;   // attacked square - skip (prune)
            colUsed[col] = diagUsed[d] = antiUsed[a] = true;            // choose
            position[row] = col;
            placeQueen(row + 1, n, colUsed, diagUsed, antiUsed, position, count, first);
            colUsed[col] = diagUsed[d] = antiUsed[a] = false;           // undo (backtrack)
        }
    }

    // ------------------------------------------------------------------
    // Hamiltonian circuit: a round trip that visits every node exactly once
    // and returns to the start, following only existing corridors.
    // `directedCount` counts each cycle once per direction.
    // ------------------------------------------------------------------
    public static class HamiltonianResult {
        public final List<Integer> firstCycle;   // start ... start, or empty if none
        public final long directedCount;

        HamiltonianResult(List<Integer> firstCycle, long directedCount) {
            this.firstCycle = firstCycle;
            this.directedCount = directedCount;
        }
    }

    public static HamiltonianResult hamiltonianCycle(boolean[][] adj, int start) {
        int n = adj.length;
        List<Integer> first = new ArrayList<>();
        long[] count = new long[1];
        if (n < 3) return new HamiltonianResult(first, 0);

        int[] path = new int[n];
        boolean[] visited = new boolean[n];
        path[0] = start;
        visited[start] = true;
        extend(1, n, start, adj, path, visited, count, first);
        return new HamiltonianResult(first, count[0]);
    }

    private static void extend(int pos, int n, int start, boolean[][] adj, int[] path, boolean[] visited,
                               long[] count, List<Integer> first) {
        if (pos == n) {
            if (adj[path[n - 1]][start]) {               // can we close the loop?
                count[0]++;
                if (first.isEmpty()) {
                    for (int v : path) first.add(v);
                    first.add(start);
                }
            }
            return;
        }
        for (int v = 0; v < n; v++) {
            if (visited[v] || !adj[path[pos - 1]][v]) continue;   // not reachable / already used - prune
            visited[v] = true;
            path[pos] = v;
            extend(pos + 1, n, start, adj, path, visited, count, first);
            visited[v] = false;                                   // backtrack
        }
    }

    // ------------------------------------------------------------------
    // Subset-Sum: which of these positive numbers add up to exactly `target`?
    // Include/exclude each number; prune when the sum overshoots or when even
    // taking everything left could not reach the target.
    // ------------------------------------------------------------------
    public static class SubsetSumResult {
        public final List<Integer> firstSubset;   // item indexes, or empty if none
        public final long count;                  // how many different subsets work

        SubsetSumResult(List<Integer> firstSubset, long count) {
            this.firstSubset = firstSubset;
            this.count = count;
        }
    }

    public static SubsetSumResult subsetSum(int[] nums, int target) {
        for (int x : nums) if (x <= 0) throw new IllegalArgumentException("All amounts must be positive.");
        int n = nums.length;
        int[] suffix = new int[n + 1];                    // suffix[i] = sum of nums[i..]
        for (int i = n - 1; i >= 0; i--) suffix[i] = suffix[i + 1] + nums[i];

        List<Integer> first = new ArrayList<>();
        long[] count = new long[1];
        search(0, 0, target, nums, suffix, new ArrayList<>(), first, count);
        return new SubsetSumResult(first, count[0]);
    }

    private static void search(int idx, int sum, int target, int[] nums, int[] suffix,
                               List<Integer> chosen, List<Integer> first, long[] count) {
        if (sum == target) {
            count[0]++;
            if (first.isEmpty()) first.addAll(chosen);
            return;
        }
        if (idx == nums.length || sum > target || sum + suffix[idx] < target) return;   // prune

        chosen.add(idx);                                   // option 1: take nums[idx]
        search(idx + 1, sum + nums[idx], target, nums, suffix, chosen, first, count);
        chosen.remove(chosen.size() - 1);                  // backtrack
        search(idx + 1, sum, target, nums, suffix, chosen, first, count);   // option 2: skip it
    }
}