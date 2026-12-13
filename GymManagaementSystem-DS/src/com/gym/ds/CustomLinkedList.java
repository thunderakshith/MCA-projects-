package com.gym.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/**
 * A hand-written generic doubly linked list (no java.util.LinkedList used).
 * Used to store Members so we can demonstrate O(1) insertion at the ends
 * and O(n) search, without relying on built-in collections.
 */
public class CustomLinkedList<T> implements Iterable<T> {

    private class Node {
        T data;
        Node prev, next;
        Node(T data) { this.data = data; }
    }

    private Node head;
    private Node tail;
    private int size;

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    /** Add to the end of the list. O(1). */
    public void addLast(T item) {
        Node node = new Node(item);
        if (head == null) {
            head = tail = node;
        } else {
            tail.next = node;
            node.prev = tail;
            tail = node;
        }
        size++;
    }

    /** Remove the first item matching the predicate. O(n). Returns true if removed. */
    public boolean removeIf(Predicate<T> predicate) {
        Node current = head;
        while (current != null) {
            if (predicate.test(current.data)) {
                unlink(current);
                return true;
            }
            current = current.next;
        }
        return false;
    }

    private void unlink(Node node) {
        if (node.prev != null) node.prev.next = node.next;
        else head = node.next;

        if (node.next != null) node.next.prev = node.prev;
        else tail = node.prev;

        node.prev = node.next = null;
        size--;
    }

    /** Linear search: returns first item matching the predicate, or null. O(n). */
    public T find(Predicate<T> predicate) {
        for (T item : this) {
            if (predicate.test(item)) return item;
        }
        return null;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Node current = head;

            @Override
            public boolean hasNext() { return current != null; }

            @Override
            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                T data = current.data;
                current = current.next;
                return data;
            }
        };
    }
}