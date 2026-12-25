package com.mycompany.deskbooking.model;

// A single desk for one person. Inherits from Space
public class Desk extends Space {

    private boolean hasMonitor;

    public Desk(int id, String name, int floor, boolean hasMonitor) {
        // Call constructor of parent Space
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

    public boolean isHasMonitor() {
        return hasMonitor;
    }
}
