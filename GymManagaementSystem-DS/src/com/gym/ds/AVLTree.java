package com.gym.ds;

import java.util.ArrayList;
import java.util.List;

public class AVLTree<T extends Comparable<T>> {

    private class Node {
        T data;
        Node left, right;
        int height;
        Node(T data) { this.data = data; this.height = 1; }
    }

    private Node root;
    private int size;

    public int size() { return size; }
    public boolean isEmpty() { return root == null; }

    private int height(Node n) { return n == null ? 0 : n.height; }

    private int balanceFactor(Node n) {
        return n == null ? 0 : height(n.left) - height(n.right);
    }

    private void updateHeight(Node n) {
        n.height = 1 + Math.max(height(n.left), height(n.right));
    }

    private Node rotateRight(Node y) {
        Node x = y.left;
        Node t2 = x.right;
        x.right = y;
        y.left = t2;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    private Node rotateLeft(Node x) {
        Node y = x.right;
        Node t2 = y.left;
        y.left = x;
        x.right = t2;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    public void insert(T value) {
        root = insertRec(root, value);
    }

    private Node insertRec(Node node, T value) {
        if (node == null) { size++; return new Node(value); }

        int cmp = value.compareTo(node.data);
        if (cmp < 0) node.left = insertRec(node.left, value);
        else if (cmp > 0) node.right = insertRec(node.right, value);
        else return node;

        updateHeight(node);
        int balance = balanceFactor(node);

        if (balance > 1 && value.compareTo(node.left.data) < 0) {
            return rotateRight(node);
        }
        if (balance < -1 && value.compareTo(node.right.data) > 0) {
            return rotateLeft(node);
        }
        if (balance > 1 && value.compareTo(node.left.data) > 0) {
            node.left = rotateLeft(node.left);
            return rotateRight(node);
        }
        if (balance < -1 && value.compareTo(node.right.data) < 0) {
            node.right = rotateRight(node.right);
            return rotateLeft(node);
        }

        return node;
    }

    public boolean contains(T value) {
        return search(value) != null;
    }

    public T search(T value) {
        Node current = root;
        while (current != null) {
            int cmp = value.compareTo(current.data);
            if (cmp == 0) return current.data;
            current = (cmp < 0) ? current.left : current.right;
        }
        return null;
    }

    public List<T> inorder() {
        List<T> result = new ArrayList<>();
        inorderRec(root, result);
        return result;
    }

    private void inorderRec(Node node, List<T> result) {
        if (node == null) return;
        inorderRec(node.left, result);
        result.add(node.data);
        inorderRec(node.right, result);
    }

    public int height() {
        return height(root);
    }
}