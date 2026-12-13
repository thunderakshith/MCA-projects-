package com.gym.model;

public class Trainer {
    private final String id;
    private String name;
    private String specialization; // e.g. Cardio, Yoga, Strength
    private int assignedMemberCount;

    public Trainer(String id, String name, String specialization) {
        this.id = id;
        this.name = name;
        this.specialization = specialization;
        this.assignedMemberCount = 0;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getSpecialization() { return specialization; }
    public int getAssignedMemberCount() { return assignedMemberCount; }

    public void incrementLoad() { assignedMemberCount++; }

    @Override
    public String toString() {
        return String.format("ID:%-6s Name:%-15s Specialization:%-12s Members Assigned:%d",
                id, name, specialization, assignedMemberCount);
    }

    public String toJson() {
        return String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"specialization\":\"%s\",\"assignedMemberCount\":%d}",
            com.gym.web.JsonUtil.esc(id), com.gym.web.JsonUtil.esc(name),
            com.gym.web.JsonUtil.esc(specialization), assignedMemberCount);
    }
}