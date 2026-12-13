package com.gym.manager;

import com.gym.algorithms.MergeSort;
import com.gym.algorithms.SearchAlgorithms;
import com.gym.ds.AVLTree;
import com.gym.ds.BSTree;
import com.gym.ds.CircularLinkedList;
import com.gym.ds.CustomLinkedList;
import com.gym.ds.CustomQueue;
import com.gym.ds.CustomStack;
import com.gym.ds.Graph;
import com.gym.model.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GymManager {

    private final CustomLinkedList<Member> members = new CustomLinkedList<>();
    private final BSTree<Member> memberIndex = new BSTree<>();

    private final List<Trainer> trainers = new ArrayList<>();

    private final List<Equipment> equipment = new ArrayList<>();
    private final AVLTree<Equipment> equipmentIndex = new AVLTree<>();

    private final List<GymClass> classes = new ArrayList<>();
    private final Graph scheduleGraph = new Graph();

    private final CircularLinkedList<Trainer> trainerRotation = new CircularLinkedList<>();

    private final Map<String, CustomStack<Transaction>> paymentHistory = new HashMap<>();
    private final Map<String, CustomStack<String>> attendanceHistory = new HashMap<>();
    private final Map<String, CustomQueue<String>> waitingLists = new HashMap<>();

    public void registerMember(Member m) {
        members.addLast(m);
        memberIndex.insert(m);
        paymentHistory.put(m.getId(), new CustomStack<>());
        attendanceHistory.put(m.getId(), new CustomStack<>());
    }

    public Member findMemberById(String id) {
        return members.find(m -> m.getId().equalsIgnoreCase(id));
    }

    public Member findMemberByIdBST(String id) {
        return memberIndex.search(new Member(id, "", "", ""));
    }

    public List<Member> getMembersSortedByBST() {
        return memberIndex.inorder();
    }

    public int getMemberBSTHeight() { return memberIndex.height(); }

    public List<Member> searchMembersByName(String nameQuery) {
        List<Member> results = new ArrayList<>();
        for (Member m : members) {
            if (m.getName().toLowerCase().contains(nameQuery.toLowerCase())) results.add(m);
        }
        return results;
    }

    public boolean removeMember(String id) {
        return members.removeIf(m -> m.getId().equalsIgnoreCase(id));
    }

    public CustomLinkedList<Member> getAllMembers() { return members; }

    /** Merge Sort - members sorted alphabetically by name. Stable, O(n log n). */
    public List<Member> getMembersSortedByNameMergeSort() {
        List<Member> all = new ArrayList<>();
        for (Member m : members) all.add(m);
        return MergeSort.sort(all, Comparator.comparing(Member::getName, String.CASE_INSENSITIVE_ORDER));
    }

    /** Linear/Sequential Search by phone number. O(n). */
    public Member findMemberByContactLinear(String contact) {
        List<Member> all = new ArrayList<>();
        for (Member m : members) all.add(m);
        return SearchAlgorithms.linearSearch(all, m -> m.getContact().equals(contact));
    }

    /** Binary Search by ID on a list already sorted by ID (BST in-order). */
    public Member findMemberByIdBinarySearch(String id) {
        List<Member> sortedById = memberIndex.inorder();
        Member key = new Member(id, "", "", "");
        return SearchAlgorithms.binarySearch(sortedById, key, Comparator.comparing(Member::getId));
    }

    public void addTrainer(Trainer t) {
        trainers.add(t);
        trainerRotation.add(t);
    }

    public Trainer findTrainerById(String id) {
        for (Trainer t : trainers) if (t.getId().equalsIgnoreCase(id)) return t;
        return null;
    }

    public List<Trainer> getAllTrainers() { return trainers; }

    public Trainer assignTrainerRoundRobin(Member member) {
        if (trainerRotation.isEmpty()) return null;
        Trainer t = trainerRotation.getNextAndAdvance();
        member.setAssignedTrainerId(t.getId());
        t.incrementLoad();
        return t;
    }

    public void addEquipment(Equipment e) {
        equipment.add(e);
        equipmentIndex.insert(e);
    }

    public Equipment findEquipmentById(String id) {
        for (Equipment e : equipment) if (e.getId().equalsIgnoreCase(id)) return e;
        return null;
    }

    public Equipment findEquipmentByIdAVL(String id) {
        return equipmentIndex.search(new Equipment(id, "", 0, ""));
    }

    public List<Equipment> getEquipmentSortedByAVL() {
        return equipmentIndex.inorder();
    }

    public int getEquipmentAVLHeight() { return equipmentIndex.height(); }

    public boolean removeEquipment(String id) {
        return equipment.removeIf(e -> e.getId().equalsIgnoreCase(id));
    }

    public List<Equipment> getAllEquipment() { return equipment; }

    public List<String> addClass(GymClass newClass) {
        List<String> conflicts = new ArrayList<>();
        for (GymClass existing : classes) {
            if (newClass.conflictsWith(existing)) conflicts.add(existing.getId());
        }
        classes.add(newClass);
        scheduleGraph.addNode(newClass.getId());
        for (String conflictId : conflicts) scheduleGraph.addEdge(newClass.getId(), conflictId);
        waitingLists.put(newClass.getId(), new CustomQueue<>());
        return conflicts;
    }

    public GymClass findClassById(String id) {
        for (GymClass c : classes) if (c.getId().equalsIgnoreCase(id)) return c;
        return null;
    }

    public List<GymClass> getAllClasses() { return classes; }

    /** BFS - all classes connected to this one through a chain of clashes. */
    public List<String> getConflictCluster(String classId) {
        return scheduleGraph.getConflictCluster(classId);
    }

    public String enroll(String classId, String memberId) {
        GymClass gc = findClassById(classId);
        if (gc == null) return "Class not found.";
        if (gc.isFull()) {
            waitingLists.get(classId).enqueue(memberId);
            return "Class full - added to the waiting list (first come, first served).";
        }
        gc.getAttendeeIds().add(memberId);
        return "Enrolled successfully.";
    }

    public String promoteFromWaitingList(String classId) {
        GymClass gc = findClassById(classId);
        CustomQueue<String> wl = waitingLists.get(classId);
        if (gc == null || wl == null || wl.isEmpty()) return null;
        String nextMemberId = wl.dequeue();
        gc.getAttendeeIds().add(nextMemberId);
        return nextMemberId;
    }

    public void checkIn(String memberId, String classId) {
        attendanceHistory.computeIfAbsent(memberId, k -> new CustomStack<>())
                .push(classId + " @ " + java.time.LocalDateTime.now().toLocalTime().withNano(0));
    }

    public CustomStack<String> getAttendanceHistory(String memberId) { return attendanceHistory.get(memberId); }

    public void recordPayment(String memberId, double amount, String description) {
        paymentHistory.computeIfAbsent(memberId, k -> new CustomStack<>()).push(new Transaction(memberId, amount, description));
    }

    public CustomStack<Transaction> getPaymentHistory(String memberId) { return paymentHistory.get(memberId); }

    public Transaction undoLastPayment(String memberId) {
        CustomStack<Transaction> stack = paymentHistory.get(memberId);
        if (stack == null || stack.isEmpty()) return null;
        return stack.pop();
    }
}