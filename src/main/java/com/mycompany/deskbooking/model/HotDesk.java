package com.mycompany.deskbooking.model;

// A single desk for one person. Inherits from WorkspaceUnit
public class HotDesk extends WorkspaceUnit {

    private boolean hasMonitor;

    public HotDesk(int id, String name, int floor, boolean hasMonitor) {
        // Call constructor of parent WorkspaceUnit
        super(id, name, floor);
        this.hasMonitor = hasMonitor;
    }

    @Override
    public String getType() {
        return "DESK";
    }

    @Override
    public String getInfo() {
        if (hasMonitor) {
            return "Floor " + getFloor() + ", with monitor";
        } else {
            return "Floor " + getFloor();
        }
    }

    // A desk is always for one person
    @Override
    public int getCapacity() {
        return 1;
    }

    public boolean isHasMonitor() {
        return hasMonitor;
    }
}
