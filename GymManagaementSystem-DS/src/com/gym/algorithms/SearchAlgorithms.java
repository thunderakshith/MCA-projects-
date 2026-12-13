package com.gym.algorithms;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Linear/Sequential Search and Binary Search (Unit 3).
 * Linear and Sequential Search are the same algorithm under two textbook names.
 */
public class SearchAlgorithms {

    /** Linear / Sequential Search. O(n). */
    public static <T> T linearSearch(List<T> list, Predicate<T> matcher) {
        for (T item : list) {
            if (matcher.test(item)) return item;
        }
        return null;
    }

    /** Binary Search - list must already be sorted ascending by comparator. O(log n). */
    public static <T> T binarySearch(List<T> sortedList, T target, Comparator<T> comparator) {
        int low = 0, high = sortedList.size() - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            int cmp = comparator.compare(sortedList.get(mid), target);
            if (cmp == 0) return sortedList.get(mid);
            else if (cmp < 0) low = mid + 1;
            else high = mid - 1;
        }
        return null;
    }
}