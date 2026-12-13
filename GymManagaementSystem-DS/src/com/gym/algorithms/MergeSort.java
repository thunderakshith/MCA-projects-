package com.gym.algorithms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Merge Sort (Unit 3: Divide and Conquer).
 * Split in half, sort each half recursively, merge the sorted halves.
 * Stable. O(n log n) in every case. Space O(n).
 */
public class MergeSort {

    public static <T> List<T> sort(List<T> input, Comparator<T> comparator) {
        List<T> copy = new ArrayList<>(input);
        if (copy.size() <= 1) return copy;
        mergeSort(copy, 0, copy.size() - 1, comparator);
        return copy;
    }

    private static <T> void mergeSort(List<T> list, int left, int right, Comparator<T> comparator) {
        if (left >= right) return;
        int mid = left + (right - left) / 2;
        mergeSort(list, left, mid, comparator);
        mergeSort(list, mid + 1, right, comparator);
        merge(list, left, mid, right, comparator);
    }

    private static <T> void merge(List<T> list, int left, int mid, int right, Comparator<T> comparator) {
        List<T> leftPart = new ArrayList<>(list.subList(left, mid + 1));
        List<T> rightPart = new ArrayList<>(list.subList(mid + 1, right + 1));
        int i = 0, j = 0, k = left;
        while (i < leftPart.size() && j < rightPart.size()) {
            if (comparator.compare(leftPart.get(i), rightPart.get(j)) <= 0) list.set(k++, leftPart.get(i++));
            else list.set(k++, rightPart.get(j++));
        }
        while (i < leftPart.size()) list.set(k++, leftPart.get(i++));
        while (j < rightPart.size()) list.set(k++, rightPart.get(j++));
    }
}