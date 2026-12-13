package com.gym.model;

import java.time.LocalDate;

public class Member implements Comparable<Member> {
    private final String id;
    private String name, contact, membershipType;
    private final LocalDate joinDate;
    private String assignedTrainerId;

    public Member(String id, String name, String contact, String membershipType) {
        this.id = id; this.name = name; this.contact = contact; this.membershipType = membershipType;
        this.joinDate = LocalDate.now(); this.assignedTrainerId = null;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContact() { return contact; }
    public String getMembershipType() { return membershipType; }
    public LocalDate getJoinDate() { return joinDate; }
    public String getAssignedTrainerId() { return assignedTrainerId; }
    public void setName(String name) { this.name = name; }
    public void setContact(String contact) { this.contact = contact; }
    public void setMembershipType(String membershipType) { this.membershipType = membershipType; }
    public void setAssignedTrainerId(String trainerId) { this.assignedTrainerId = trainerId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Member)) return false;
        return id.equals(((Member) o).id);
    }
    @Override public int hashCode() { return id.hashCode(); }

    @Override
    public int compareTo(Member other) { return this.id.compareTo(other.id); }

    @Override
    public String toString() {
        return String.format("ID:%-6s Name:%-15s Contact:%-12s Plan:%-8s Joined:%-10s Trainer:%s",
                id, name, contact, membershipType, joinDate, assignedTrainerId == null ? "None" : assignedTrainerId);
    }

    public String toJson() {
        return String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"contact\":\"%s\",\"membershipType\":\"%s\",\"joinDate\":\"%s\",\"assignedTrainerId\":%s}",
            com.gym.web.JsonUtil.esc(id), com.gym.web.JsonUtil.esc(name), com.gym.web.JsonUtil.esc(contact),
            com.gym.web.JsonUtil.esc(membershipType), joinDate,
            assignedTrainerId == null ? "null" : "\"" + com.gym.web.JsonUtil.esc(assignedTrainerId) + "\"");
    }
}