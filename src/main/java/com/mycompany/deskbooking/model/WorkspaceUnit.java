package com.mycompany.deskbooking.model;

// Base class for every place that can be booked (a hot desk or a meeting pod)
public abstract class WorkspaceUnit {

    private int id;
    private String name;
    private int floor;

    // Constructor
    public WorkspaceUnit(int id, String name, int floor) {
        this.id = id;
        this.name = name;
        this.floor = floor;
    }

    // Each subclass returns its own type ("DESK" or "POD")
    public abstract String getType();

    // Each subclass returns a short description shown in the table
    public abstract String getInfo();

    // How many people can use this unit at the same time
    public abstract int getCapacity();

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getFloor() {
        return floor;
    }

    @Override
    public String toString() {
        return getType() + ": " + name + " (floor " + floor + ")";
    }
}
