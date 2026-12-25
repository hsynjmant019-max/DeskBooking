package com.mycompany.deskbooking.model;

// A meeting room for a group of people. Inherits from Space
public class MeetingRoom extends Space {

    private int capacity;
    private boolean hasProjector;

    public MeetingRoom(int id, String name, int floor, int capacity, boolean hasProjector) {
        // Call constructor of parent Space
        super(id, name, floor);
        this.capacity = capacity;
        this.hasProjector = hasProjector;
    }

    @Override
    public String getType() {
        return "ROOM";
    }

    @Override
    public String getInfo() {
        String info = "Floor " + getFloor() + ", " + capacity + " seats";
        if (hasProjector) {
            info = info + ", projector";
        }
        return info;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isHasProjector() {
        return hasProjector;
    }
}
