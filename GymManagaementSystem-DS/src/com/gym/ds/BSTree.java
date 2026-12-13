package com.gym.ds;

import java.util.ArrayList;
import java.util.List;

/**
 * Binary Search Tree (syllabus Unit 2: "Binary Trees: Introduction,
 * Implementation, Applications; Binary Tree Traversals; Binary Search Tree
 * implementation").
 *
 * Keys must implement Comparable. Standard BST rule: left subtree < node <
 * right subtree. No self-balancing here on purpose - this is deliberately
 * contrasted with AVLTree.java, which DOES self-balance. A BST built from
 * already-sorted input degrades to a linked list (O(n) operations); an AVL
 * tree never does (guaranteed O(log n)).
 *
 * Complexity (n = number of nodes, h = tree height):
 *   insert, search : O(h) - O(log n) average/best case, O(n) worst case
 *                    (e.g. inserting IDs 1,2,3,4,5 in that order)
 *   traversals      : O(n) - every node visited once
 */
public class BSTree<T extends Comparable<T>> {

    private class Node {
        T data;
        Node left, right;
        Node(T data) { this.data = data; }
    }

    private Node root;
    private int size;

    public int size() { return size; }
    public boolean isEmpty() { return root == null; }

    public void insert(T value) {
        root = insertRec(root, value);
    }

    private Node insertRec(Node node, T value) {
        if (node == null) { size++; return new Node(value); }
        int cmp = value.compareTo(node.data);
        if (cmp < 0) node.left = insertRec(node.left, value);
        else if (cmp > 0) node.right = insertRec(node.right, value);
        // equal keys are ignored (no duplicates)
        return node;
    }

    public boolean contains(T value) {
        return search(value) != null;
    }

    /** Returns the matching value stored in the tree, or null if not found. O(h). */
    public T search(T value) {
        Node current = root;
        while (current != null) {
            int cmp = value.compareTo(current.data);
            if (cmp == 0) return current.data;
            current = (cmp < 0) ? current.left : current.right;
        }
        return null;
    }

    /** In-order traversal (left, node, right) - visits keys in ascending sorted order. O(n). */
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

    /** Pre-order traversal (node, left, right) - useful for copying/serializing the tree's shape. O(n). */
    public List<T> preorder() {
        List<T> result = new ArrayList<>();
        preorderRec(root, result);
        return result;
    }

    private void preorderRec(Node node, List<T> result) {
        if (node == null) return;
        result.add(node.data);
        preorderRec(node.left, result);
        preorderRec(node.right, result);
    }

    /** Post-order traversal (left, right, node) - useful for deleting/freeing the tree bottom-up. O(n). */
    public List<T> postorder() {
        List<T> result = new ArrayList<>();
        postorderRec(root, result);
        return result;
    }

    private void postorderRec(Node node, List<T> result) {
        if (node == null) return;
        postorderRec(node.left, result);
        postorderRec(node.right, result);
        result.add(node.data);
    }

    /** Height of the tree (0 for an empty tree, 1 for just a root). Useful for demonstrating BST's worst-case imbalance. */
    public int height() {
        return heightRec(root);
    }

    private int heightRec(Node node) {
        if (node == null) return 0;
        return 1 + Math.max(heightRec(node.left), heightRec(node.right));
    }
}