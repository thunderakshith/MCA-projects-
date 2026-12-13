package com.gym.ds;

import java.util.*;

public class Graph {
    private final Map<String, List<String>> adjacency = new HashMap<>();

    public void addNode(String classId) {
        adjacency.putIfAbsent(classId, new ArrayList<>());
    }

    public void addEdge(String classIdA, String classIdB) {
        addNode(classIdA);
        addNode(classIdB);
        adjacency.get(classIdA).add(classIdB);
        adjacency.get(classIdB).add(classIdA);
    }

    public void removeNode(String classId) {
        adjacency.remove(classId);
        for (List<String> neighbors : adjacency.values()) {
            neighbors.remove(classId);
        }
    }

    public List<String> getDirectConflicts(String classId) {
        return adjacency.getOrDefault(classId, Collections.emptyList());
    }

    /** BFS: all classes connected to this one through a chain of clashes. */
    public List<String> getConflictCluster(String startClassId) {
        List<String> visited = new ArrayList<>();
        if (!adjacency.containsKey(startClassId)) return visited;

        Queue<String> queue = new LinkedList<>();
        Set<String> seen = new HashSet<>();
        queue.add(startClassId);
        seen.add(startClassId);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            visited.add(current);
            for (String neighbor : adjacency.getOrDefault(current, Collections.emptyList())) {
                if (!seen.contains(neighbor)) {
                    seen.add(neighbor);
                    queue.add(neighbor);
                }
            }
        }
        visited.remove(startClassId);
        return visited;
    }

    public boolean hasConflict(String classId) {
        return !getDirectConflicts(classId).isEmpty();
    }
}