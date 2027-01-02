package com.mycompany.deskbooking.model;

// A private meeting pod for a group of people. Inherits from WorkspaceUnit
public class MeetingPod extends WorkspaceUnit {

    private int capacity;
    private boolean hasProjector;

    public MeetingPod(int id, String name, int floor, int capacity, boolean hasProjector) {
        // Call constructor of parent WorkspaceUnit
        super(id, name, floor);
        this.capacity = capacity;
        this.hasProjector = hasProjector;
    }

    @Override
    public String getType() {
        return "POD";
    }

    @Override
    public String getInfo() {
        String info = "Floor " + getFloor() + ", " + capacity + " seats";
        if (hasProjector) {
            info = info + ", projector";
        }
        return info;
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    public boolean isHasProjector() {
        return hasProjector;
    }
}
