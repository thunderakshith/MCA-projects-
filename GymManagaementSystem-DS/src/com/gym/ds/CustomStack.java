package com.gym.ds;

import java.util.EmptyStackException;

public class CustomStack<T> {

    private class Node {
        T data;
        Node next;
        Node(T data) { this.data = data; }
    }

    private Node top;
    private int size;

    public void push(T item) {
        Node node = new Node(item);
        node.next = top;
        top = node;
        size++;
    }

    public T pop() {
        if (isEmpty()) throw new EmptyStackException();
        T data = top.data;
        top = top.next;
        size--;
        return data;
    }

    public T peek() {
        if (isEmpty()) throw new EmptyStackException();
        return top.data;
    }

    public boolean isEmpty() { return top == null; }
    public int size() { return size; }

    @SuppressWarnings("unchecked")
    public T[] toArrayMostRecentFirst(T[] a) {
        Node current = top;
        int i = 0;
        while (current != null) {
            a[i++] = current.data;
            current = current.next;
        }
        return a;
    }
}