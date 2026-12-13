package com.smartpark.model;

public class User {

    private String username;
    private String password;
    private String email;

    public User(String username, String password) {
        this(username, password, "");
    }

    public User(String username, String password, String email) {
        this.username = username;
        this.password = password;
        this.email = email;
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public boolean isValidUsername() {
        return username != null && username.trim().length() >= 4;
    }

    public boolean isValidPassword() {
        return password != null && password.length() >= 6;
    }

    public boolean isValidEmail() {
        return email != null && email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    public boolean isValid() {
        return isValidUsername() && isValidPassword();
    }
}