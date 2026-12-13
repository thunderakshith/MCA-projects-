package com.smartpark.service;

import com.smartpark.model.User;
import java.util.HashMap;
import java.util.Map;

// Temporary in-memory storage for registered users (until we add a real database)
public class UserStore {

    // Shared across the whole app — "static" means one single copy exists
    private static Map<String, User> users = new HashMap<>();

    // Pre-load one default user so login still works immediately
    static {
        users.put("admin", new User("admin", "admin123"));
    }

    public static void addUser(User user) {
        users.put(user.getUsername(), user);
    }

    public static User getUser(String username) {
        return users.get(username);
    }

    public static boolean exists(String username) {
        return users.containsKey(username);
    }
}