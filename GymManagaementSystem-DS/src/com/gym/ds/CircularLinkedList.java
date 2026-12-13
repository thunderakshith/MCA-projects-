package com.gym.ds;

import java.util.NoSuchElementException;

/**
 * Circular singly linked list. The last node's next pointer wraps back to
 * the first node. Used here to drive trainer round-robin assignment.
 *
 * Complexity: add O(1), getNextAndAdvance O(1), space O(n)
 */
public class CircularLinkedList<T> {

    private class Node {
        T data;
        Node next;
        Node(T data) { this.data = data; }
    }

    private Node tail;    // last node added; tail.next always points to the head
    private Node current; // rotation pointer: next item to hand out
    private int size;

    /** Add an item to the rotation. O(1). */
    public void add(T item) {
        Node node = new Node(item);
        if (tail == null) {
            node.next = node; // circular list of one
            tail = node;
            current = node;
        } else {
            node.next = tail.next; // new node points to old head
            tail.next = node;      // old tail points to new node
            tail = node;           // new node becomes the tail
        }
        size++;
    }

    /** Return the current item, then advance the rotation pointer. O(1). */
    public T getNextAndAdvance() {
        if (current == null) throw new NoSuchElementException("Circular list is empty");
        T data = current.data;
        current = current.next;
        return data;
    }

    public boolean isEmpty() { return current == null; }
    public int size() { return size; }
}