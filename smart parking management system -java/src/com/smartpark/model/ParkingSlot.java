package com.smartpark.model;

public class ParkingSlot {

    private int slotId;
    private String slotType;      // "Two Wheeler", "Car" or "Bus"
    private boolean occupied;
    private String vehicleNumber;
    private String parkedBy;
    private long entryTime;

    public ParkingSlot(int slotId, String slotType) {
        this.slotId = slotId;
        this.slotType = slotType;
        this.occupied = false;
    }

    public int getSlotId() { return slotId; }
    public String getSlotType() { return slotType; }
    public boolean isOccupied() { return occupied; }
    public String getVehicleNumber() { return vehicleNumber; }
    public String getParkedBy() { return parkedBy; }
    public long getEntryTime() { return entryTime; }

    public void occupy(String vehicleNumber, String parkedBy) {
        this.occupied = true;
        this.vehicleNumber = vehicleNumber;
        this.parkedBy = parkedBy;
        this.entryTime = System.currentTimeMillis();
    }

    public void release() {
        this.occupied = false;
        this.vehicleNumber = null;
        this.parkedBy = null;
        this.entryTime = 0;
    }
}