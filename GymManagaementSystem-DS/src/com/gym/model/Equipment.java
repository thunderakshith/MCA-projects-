package com.gym.model;

public class Equipment implements Comparable<Equipment> {
    private final String id;
    private String name, status;
    private int quantity;

    public Equipment(String id, String name, int quantity, String status) {
        this.id = id; this.name = name; this.quantity = quantity; this.status = status;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getQuantity() { return quantity; }
    public String getStatus() { return status; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public int compareTo(Equipment other) { return this.id.compareTo(other.id); }

    @Override
    public String toString() { return String.format("ID:%-6s Name:%-15s Qty:%-4d Status:%s", id, name, quantity, status); }

    public String toJson() {
        return String.format("{\"id\":\"%s\",\"name\":\"%s\",\"quantity\":%d,\"status\":\"%s\"}",
            com.gym.web.JsonUtil.esc(id), com.gym.web.JsonUtil.esc(name), quantity, com.gym.web.JsonUtil.esc(status));
    }
}