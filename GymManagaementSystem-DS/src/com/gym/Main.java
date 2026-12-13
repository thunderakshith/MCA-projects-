package com.gym;

import com.gym.algorithms.InfixToPostfix;
import com.gym.ds.CustomStack;
import com.gym.manager.GymManager;
import com.gym.model.*;

import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final GymManager gym = new GymManager();

    public static void main(String[] args) {
        seedSampleData();
        System.out.println("=======================================");
        System.out.println("   WELCOME TO THE GYM MANAGEMENT SYSTEM");
        System.out.println("=======================================");

        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1": memberMenu(); break;
                case "2": trainerMenu(); break;
                case "3": classMenu(); break;
                case "4": equipmentMenu(); break;
                case "5": billingMenu(); break;
                case "7": treesAndGraphMenu(); break;
                case "0": running = false; break;
                default: System.out.println("Invalid choice, try again.");
            }
        }
        System.out.println("Goodbye!");
    }

    private static void printMainMenu() {
        System.out.println("\n----------- MAIN MENU -----------");
        System.out.println("1. Member Management");
        System.out.println("2. Trainer Management");
        System.out.println("3. Class Scheduling & Attendance");
        System.out.println("4. Equipment Inventory");
        System.out.println("5. Billing & Payments");
        System.out.println("6. Unit 1 Algorithm Demos (stack/recursion)");
        System.out.println("7. Unit 2: Trees & Graph Traversals");
        System.out.println("0. Exit");
        System.out.print("Choose an option: ");
    }

    // ---------------- MEMBER MENU ----------------
    private static void memberMenu() {
        System.out.println("\n-- Member Management --");
        System.out.println("1. Register new member");
        System.out.println("2. Search member by ID (linked list, O(n))");
        System.out.println("3. Search members by name");
        System.out.println("4. Remove member");
        System.out.println("5. List all members");
        System.out.print("Choose: ");
        switch (sc.nextLine().trim()) {
            case "1": {
                System.out.print("Member ID: ");
                String id = sc.nextLine().trim();
                System.out.print("Name: ");
                String name = sc.nextLine().trim();
                System.out.print("Contact: ");
                String contact = sc.nextLine().trim();
                System.out.print("Membership type (Basic/Premium/VIP): ");
                String type = sc.nextLine().trim();
                gym.registerMember(new Member(id, name, contact, type));
                System.out.println("Member registered.");
                break;
            }
            case "2": {
                System.out.print("Member ID: ");
                Member m = gym.findMemberById(sc.nextLine().trim());
                System.out.println(m == null ? "Not found." : m);
                break;
            }
            case "3": {
                System.out.print("Name contains: ");
                List<Member> results = gym.searchMembersByName(sc.nextLine().trim());
                if (results.isEmpty()) System.out.println("No matches.");
                else results.forEach(System.out::println);
                break;
            }
            case "4": {
                System.out.print("Member ID to remove: ");
                boolean removed = gym.removeMember(sc.nextLine().trim());
                System.out.println(removed ? "Removed." : "Not found.");
                break;
            }
            case "5": {
                if (gym.getAllMembers().isEmpty()) System.out.println("No members yet.");
                for (Member m : gym.getAllMembers()) System.out.println(m);
                break;
            }
            default: System.out.println("Invalid choice.");
        }
    }

    // ---------------- TRAINER MENU ----------------
    private static void trainerMenu() {
        System.out.println("\n-- Trainer Management --");
        System.out.println("1. Add trainer");
        System.out.println("2. List trainers");
        System.out.println("3. Auto-assign trainer to member (round robin)");
        System.out.print("Choose: ");
        switch (sc.nextLine().trim()) {
            case "1": {
                System.out.print("Trainer ID: ");
                String id = sc.nextLine().trim();
                System.out.print("Name: ");
                String name = sc.nextLine().trim();
                System.out.print("Specialization: ");
                String spec = sc.nextLine().trim();
                gym.addTrainer(new Trainer(id, name, spec));
                System.out.println("Trainer added.");
                break;
            }
            case "2":
                if (gym.getAllTrainers().isEmpty()) System.out.println("No trainers yet.");
                for (Trainer t : gym.getAllTrainers()) System.out.println(t);
                break;
            case "3": {
                System.out.print("Member ID: ");
                Member m = gym.findMemberById(sc.nextLine().trim());
                if (m == null) { System.out.println("Member not found."); break; }
                Trainer t = gym.assignTrainerRoundRobin(m);
                System.out.println(t == null ? "No trainers available." : "Assigned trainer (round-robin): " + t.getName());
                break;
            }
            default: System.out.println("Invalid choice.");
        }
    }


    

    // ---------------- UNIT 2: TREES & GRAPH TRAVERSALS ----------------
    private static void treesAndGraphMenu() {
        System.out.println("\n-- Unit 2: Trees & Graph Traversals --");
        System.out.println("1. Search member by ID via BST (O(log n) avg)");
        System.out.println("2. List members sorted by ID (BST in-order traversal)");
        System.out.println("3. Show BST height (demonstrates possible imbalance)");
        System.out.println("4. Search equipment by ID via AVL Tree (O(log n) guaranteed)");
        System.out.println("5. List equipment sorted by ID (AVL in-order traversal)");
        System.out.println("6. Show AVL tree height (always close to log2(n))");
        System.out.println("7. Class conflict cluster - BFS");
        
        System.out.print("Choose: ");
        switch (sc.nextLine().trim()) {
            case "1": {
                System.out.print("Member ID: ");
                Member m = gym.findMemberByIdBST(sc.nextLine().trim());
                System.out.println(m == null ? "Not found." : m);
                break;
            }
            case "2": {
                List<Member> sorted = gym.getMembersSortedByBST();
                if (sorted.isEmpty()) System.out.println("No members yet.");
                else sorted.forEach(System.out::println);
                break;
            }
            case "3":
                System.out.println("BST height: " + gym.getMemberBSTHeight()
                    + " (ideal balanced height for n=" + gym.getAllMembers().size() + " would be around "
                    + Math.max(1, (int) Math.ceil(Math.log(gym.getAllMembers().size() + 1) / Math.log(2))) + ")");
                break;
            case "4": {
                System.out.print("Equipment ID: ");
                Equipment e = gym.findEquipmentByIdAVL(sc.nextLine().trim());
                System.out.println(e == null ? "Not found." : e);
                break;
            }
            case "5": {
                List<Equipment> sorted = gym.getEquipmentSortedByAVL();
                if (sorted.isEmpty()) System.out.println("No equipment yet.");
                else sorted.forEach(System.out::println);
                break;
            }
            case "6": {
                System.out.println("AVL tree height: " + gym.getEquipmentAVLHeight() + " (guaranteed O(log n) - never degrades)");
                break;
            }
            
            case "7": {
                System.out.print("Class ID: ");
                List<String> cluster = gym.getConflictCluster(sc.nextLine().trim());
                System.out.println(cluster.isEmpty() ? "No conflicts." : "BFS conflict cluster: " + cluster);
                break;
            }
            
            default: System.out.println("Invalid choice.");
        }
    }

    // ---------------- CLASS MENU ----------------
    private static void classMenu() {
        System.out.println("\n-- Class Scheduling & Attendance --");
        System.out.println("1. Schedule new class");
        System.out.println("2. List classes");
        System.out.println("3. Enroll member in class");
        System.out.println("4. Check in member (attendance)");
        System.out.println("5. View member attendance history");
        System.out.println("6. Show class's schedule-conflict cluster (BFS)");
        System.out.print("Choose: ");
        switch (sc.nextLine().trim()) {
            case "1": {
                System.out.print("Class ID: ");
                String id = sc.nextLine().trim();
                System.out.print("Class name: ");
                String name = sc.nextLine().trim();
                System.out.print("Trainer ID: ");
                String trainerId = sc.nextLine().trim();
                System.out.print("Start hour (0-23): ");
                int start = Integer.parseInt(sc.nextLine().trim());
                System.out.print("End hour (0-23): ");
                int end = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Capacity: ");
                int cap = Integer.parseInt(sc.nextLine().trim());
                List<String> conflicts = gym.addClass(new GymClass(id, name, trainerId, start, end, cap));
                if (conflicts.isEmpty()) System.out.println("Class scheduled, no conflicts.");
                else System.out.println("Class scheduled, but conflicts with: " + conflicts);
                break;
            }
            case "2":
                if (gym.getAllClasses().isEmpty()) System.out.println("No classes yet.");
                for (GymClass c : gym.getAllClasses()) System.out.println(c);
                break;
            case "3": {
                System.out.print("Class ID: ");
                String classId = sc.nextLine().trim();
                System.out.print("Member ID: ");
                String memberId = sc.nextLine().trim();
                System.out.println(gym.enroll(classId, memberId));
                break;
            }
            case "4": {
                System.out.print("Member ID: ");
                String memberId = sc.nextLine().trim();
                System.out.print("Class ID: ");
                String classId = sc.nextLine().trim();
                gym.checkIn(memberId, classId);
                System.out.println("Checked in.");
                break;
            }
            case "5": {
                System.out.print("Member ID: ");
                CustomStack<String> history = gym.getAttendanceHistory(sc.nextLine().trim());
                if (history == null || history.isEmpty()) { System.out.println("No attendance records."); break; }
                String[] arr = history.toArrayMostRecentFirst(new String[history.size()]);
                System.out.println("Most recent first:");
                for (String rec : arr) System.out.println("  " + rec);
                break;
            }
            case "6": {
                System.out.print("Class ID: ");
                List<String> cluster = gym.getConflictCluster(sc.nextLine().trim());
                System.out.println(cluster.isEmpty() ? "No conflicts." : "Conflict cluster: " + cluster);
                break;
            }
            default: System.out.println("Invalid choice.");
        }
    }

    // ---------------- EQUIPMENT MENU ----------------
    private static void equipmentMenu() {
        System.out.println("\n-- Equipment Inventory --");
        System.out.println("1. Add equipment");
        System.out.println("2. Remove equipment");
        System.out.println("3. List equipment");
        System.out.print("Choose: ");
        switch (sc.nextLine().trim()) {
            case "1": {
                System.out.print("Equipment ID: ");
                String id = sc.nextLine().trim();
                System.out.print("Name: ");
                String name = sc.nextLine().trim();
                System.out.print("Quantity: ");
                int qty = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Status (Available/Under Maintenance): ");
                String status = sc.nextLine().trim();
                gym.addEquipment(new Equipment(id, name, qty, status));
                System.out.println("Equipment added.");
                break;
            }
            case "2": {
                System.out.print("Equipment ID: ");
                boolean removed = gym.removeEquipment(sc.nextLine().trim());
                System.out.println(removed ? "Removed." : "Not found.");
                break;
            }
            case "3":
                if (gym.getAllEquipment().isEmpty()) System.out.println("No equipment yet.");
                for (Equipment e : gym.getAllEquipment()) System.out.println(e);
                break;
            default: System.out.println("Invalid choice.");
        }
    }

    // ---------------- BILLING MENU ----------------
    private static void billingMenu() {
        System.out.println("\n-- Billing & Payments --");
        System.out.println("1. Record payment");
        System.out.println("2. View payment history (most recent first)");
        System.out.println("3. Undo last payment");
        System.out.print("Choose: ");
        switch (sc.nextLine().trim()) {
            case "1": {
                System.out.print("Member ID: ");
                String memberId = sc.nextLine().trim();
                System.out.print("Amount: ");
                double amt = Double.parseDouble(sc.nextLine().trim());
                System.out.print("Description (e.g. Monthly fee): ");
                String desc = sc.nextLine().trim();
                gym.recordPayment(memberId, amt, desc);
                System.out.println("Payment recorded.");
                break;
            }
            case "2": {
                System.out.print("Member ID: ");
                CustomStack<Transaction> history = gym.getPaymentHistory(sc.nextLine().trim());
                if (history == null || history.isEmpty()) { System.out.println("No payments yet."); break; }
                Transaction[] arr = history.toArrayMostRecentFirst(new Transaction[history.size()]);
                for (Transaction t : arr) System.out.println("  " + t);
                break;
            }
            case "3": {
                System.out.print("Member ID: ");
                Transaction undone = gym.undoLastPayment(sc.nextLine().trim());
                System.out.println(undone == null ? "No payment to undo." : "Undid: " + undone);
                break;
            }
            default: System.out.println("Invalid choice.");
        }
    }

    // ---------------- SAMPLE DATA ----------------
    private static void seedSampleData() {
        gym.registerMember(new Member("M1", "Rahul Sharma", "9990001111", "Premium"));
        gym.registerMember(new Member("M2", "Anita Rao", "9990002222", "Basic"));
        gym.registerMember(new Member("M5", "Karan Mehta", "9990005555", "VIP"));
        gym.registerMember(new Member("M3", "Sneha Iyer", "9990003333", "Basic"));

        gym.addTrainer(new Trainer("T1", "Vikram Singh", "Strength"));
        gym.addTrainer(new Trainer("T2", "Priya Nair", "Yoga"));

        gym.addEquipment(new Equipment("E1", "Treadmill", 5, "Available"));
        gym.addEquipment(new Equipment("E4", "Rowing Machine", 3, "Available"));
        gym.addEquipment(new Equipment("E2", "Dumbbell Set", 20, "Available"));
        gym.addEquipment(new Equipment("E5", "Kettlebells", 15, "Available"));
        gym.addEquipment(new Equipment("E3", "Yoga Mats", 30, "Available"));

        gym.addClass(new GymClass("C1", "Morning Yoga", "T2", 6, 7, 15));
        gym.addClass(new GymClass("C2", "Strength Circuit", "T1", 7, 8, 10));

        gym.recordPayment("M1", 1500.0, "Monthly fee - Premium");
    }
}