package com.gym.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Transaction {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String memberId;
    private final double amount;
    private final String description;
    private final LocalDateTime timestamp;

    public Transaction(String memberId, double amount, String description) {
        this.memberId = memberId;
        this.amount = amount;
        this.description = description;
        this.timestamp = LocalDateTime.now();
    }

    public String getMemberId() { return memberId; }
    public double getAmount() { return amount; }
    public String getDescription() { return description; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("[%s] %s paid Rs.%.2f - %s", timestamp.format(FMT), memberId, amount, description);
    }

    public String toJson() {
        return String.format(
            "{\"memberId\":\"%s\",\"amount\":%.2f,\"description\":\"%s\",\"timestamp\":\"%s\"}",
            com.gym.web.JsonUtil.esc(memberId), amount, com.gym.web.JsonUtil.esc(description), timestamp.format(FMT));
    }
}