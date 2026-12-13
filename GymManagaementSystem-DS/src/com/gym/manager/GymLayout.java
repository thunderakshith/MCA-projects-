package com.gym.manager;

import com.gym.algorithms.GraphAlgorithms;

/**
 * The gym floor plan and planning data used by Unit 4 and Unit 5 features.
 *
 *  - The floor is a GRAPH: zones are nodes, corridors are weighted edges (metres).
 *  - The equipment wishlist feeds the Knapsack and Subset-Sum problems.
 *  - The trainer-vs-class cost table feeds the Assignment problem.
 */
public class GymLayout {

    public static final String[] ZONES = {
        "Reception", "Cardio Area", "Weights Area", "Yoga Studio",
        "Locker Room", "Swimming Pool", "Juice Bar", "Spin Studio"
    };

    /** Short labels for matrix column headings. */
    public static final String[] SHORT = {
        "Reception", "Cardio", "Weights", "Yoga", "Locker", "Pool", "Juice", "Spin"
    };

    /** Corridors: {zoneA, zoneB, length in metres}. Two-way. */
    public static final int[][] CORRIDORS = {
        {0, 1, 20},   // Reception - Cardio
        {0, 4, 15},   // Reception - Locker
        {0, 6, 10},   // Reception - Juice Bar
        {1, 2, 12},   // Cardio - Weights
        {1, 7, 18},   // Cardio - Spin
        {2, 3, 25},   // Weights - Yoga
        {2, 4, 30},   // Weights - Locker
        {3, 5, 35},   // Yoga - Pool
        {4, 5, 22},   // Locker - Pool
        {6, 7, 28},   // Juice Bar - Spin
        {7, 3, 14}    // Spin - Yoga
    };

    public static int[][] weights() {
        int n = ZONES.length;
        int[][] w = new int[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                w[i][j] = (i == j) ? 0 : GraphAlgorithms.INF;
        for (int[] c : CORRIDORS) {
            w[c[0]][c[1]] = c[2];
            w[c[1]][c[0]] = c[2];
        }
        return w;
    }

    /** Adjacency (true = direct corridor) between zones that are not closed. */
    public static boolean[][] adjacency(int[][] w, boolean[] closed) {
        int n = w.length;
        boolean[][] adj = new boolean[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                adj[i][j] = i != j && w[i][j] < GraphAlgorithms.INF
                        && (closed == null || (!closed[i] && !closed[j]));
        return adj;
    }

    // ---- Equipment wishlist (costs in Rs. thousand) ----
    public static final String[] WISH_NAMES = {
        "Treadmill", "Rowing Machine", "Squat Rack", "Dumbbell Set",
        "Spin Bike", "Kettlebells", "Yoga Mats (pack)", "Cable Machine"
    };
    public static final int[] WISH_COST  = {40, 25, 35, 15, 30, 10, 5, 50};
    public static final int[] WISH_VALUE = {70, 40, 60, 30, 45, 20, 10, 80};

    // ---- Assignment problem: cost of putting each trainer on each class ----
    // 1 = perfect fit ... 9 = poor fit
    public static final String[] ASSIGN_TRAINERS = {"Vikram", "Priya", "Arjun", "Meera"};
    public static final String[] ASSIGN_CLASSES  = {"Morning Yoga", "Strength Circuit", "HIIT", "Pilates"};
    // Columns: Morning Yoga, Strength Circuit, HIIT, Pilates.
    // Priya and Meera both fit Yoga best, so the optimiser has to decide who takes it.
    public static final int[][] ASSIGN_COST = {
        {7, 1, 3, 8},   // Vikram (strength coach)
        {1, 8, 6, 3},   // Priya  (yoga coach)
        {6, 2, 1, 7},   // Arjun  (cardio / HIIT coach)
        {1, 9, 7, 4}    // Meera  (pilates / yoga coach)
    };
}