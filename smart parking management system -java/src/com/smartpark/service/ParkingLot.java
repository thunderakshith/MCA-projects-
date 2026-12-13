package com.smartpark.service;

import com.smartpark.model.ParkingSlot;
import java.util.ArrayList;
import java.util.List;

public class ParkingLot {

    public static final String[] TYPES = {"Two Wheeler", "Car", "Bus"};
    private static List<ParkingSlot> slots = new ArrayList<>();

    static {
        int id = 1;
        for (int i = 0; i < 6; i++) slots.add(new ParkingSlot(id++, "Two Wheeler"));
        for (int i = 0; i < 6; i++) slots.add(new ParkingSlot(id++, "Car"));
        for (int i = 0; i < 3; i++) slots.add(new ParkingSlot(id++, "Bus"));
    }

    public static List<ParkingSlot> getAllSlots() { return slots; }

    public static ParkingSlot getSlotById(int id) {
        for (ParkingSlot slot : slots) {
            if (slot.getSlotId() == id) return slot;
        }
        return null;
    }

    public static boolean isValidType(String type) {
        for (String t : TYPES) {
            if (t.equals(type)) return true;
        }
        return false;
    }

    public static int getRate(String type) {
        if (type.equals("Bus")) return 50;
        if (type.equals("Car")) return 20;
        return 10;
    }

    public static int countTotal(String type) {
        int count = 0;
        for (ParkingSlot s : slots) {
            if (s.getSlotType().equals(type)) count++;
        }
        return count;
    }

    public static int countFree(String type) {
        int count = 0;
        for (ParkingSlot s : slots) {
            if (s.getSlotType().equals(type) && !s.isOccupied()) count++;
        }
        return count;
    }

    public static synchronized boolean isVehicleParked(String number) {
        for (ParkingSlot s : slots) {
            if (s.isOccupied() && s.getVehicleNumber().equals(number)) return true;
        }
        return false;
    }

    // Parks the vehicle in the first free slot of its type; returns null if none is free
    public static synchronized ParkingSlot parkVehicle(String type, String number, String user) {
        for (ParkingSlot s : slots) {
            if (s.getSlotType().equals(type) && !s.isOccupied()) {
                s.occupy(number, user);
                return s;
            }
        }
        return null;
    }

    // Releases a slot and returns a bill message; returns null if not allowed
    public static synchronized String release(int slotId, String user) {
        ParkingSlot slot = getSlotById(slotId);
        if (slot == null || !slot.isOccupied()) return null;
        if (!slot.getParkedBy().equals(user) && !"admin".equals(user)) return null;

        long minutes = (System.currentTimeMillis() - slot.getEntryTime()) / 60000;
        long hours = Math.max(1, (minutes + 59) / 60);   // minimum 1 hour, rounded up
        long charge = hours * getRate(slot.getSlotType());

        String msg = "Slot " + slotId + " released. Duration: " + minutes
                   + " min. Charge: Rs. " + charge;
        slot.release();
        return msg;
    }
}