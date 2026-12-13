package com.gym.model;

import java.util.ArrayList;
import java.util.List;

public class GymClass {
    private final String id;
    private String name;
    private String trainerId;
    private int startHour;
    private int endHour;
    private int capacity;
    private final List<String> attendeeIds;

    public GymClass(String id, String name, String trainerId, int startHour, int endHour, int capacity) {
        this.id = id;
        this.name = name;
        this.trainerId = trainerId;
        this.startHour = startHour;
        this.endHour = endHour;
        this.capacity = capacity;
        this.attendeeIds = new ArrayList<>();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getTrainerId() { return trainerId; }
    public int getStartHour() { return startHour; }
    public int getEndHour() { return endHour; }
    public int getCapacity() { return capacity; }
    public List<String> getAttendeeIds() { return attendeeIds; }

    public boolean isFull() { return attendeeIds.size() >= capacity; }

    public boolean conflictsWith(GymClass other) {
        boolean sameTrainer = this.trainerId.equals(other.trainerId);
        boolean overlaps = this.startHour < other.endHour && other.startHour < this.endHour;
        return sameTrainer && overlaps;
    }

    @Override
    public String toString() {
        return String.format("ID:%-6s %-12s Trainer:%-6s Time:%02d:00-%02d:00 Enrolled:%d/%d",
                id, name, trainerId, startHour, endHour, attendeeIds.size(), capacity);
    }

    public String toJson() {
        StringBuilder attendees = new StringBuilder("[");
        for (int i = 0; i < attendeeIds.size(); i++) {
            if (i > 0) attendees.append(",");
            attendees.append("\"").append(com.gym.web.JsonUtil.esc(attendeeIds.get(i))).append("\"");
        }
        attendees.append("]");
        return String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"trainerId\":\"%s\",\"startHour\":%d,\"endHour\":%d,\"capacity\":%d,\"attendeeIds\":%s}",
            com.gym.web.JsonUtil.esc(id), com.gym.web.JsonUtil.esc(name), com.gym.web.JsonUtil.esc(trainerId),
            startHour, endHour, capacity, attendees);
    }
}