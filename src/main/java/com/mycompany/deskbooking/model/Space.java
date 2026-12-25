package com.mycompany.deskbooking.model;

// Base class for every place that can be booked (a desk or a meeting room)
public abstract class Space {

    private int id;
    private String name;
    private int floor;

    // Constructor
    public Space(int id, String name, int floor) {
        this.id = id;
        this.name = name;
        this.floor = floor;
    }

    // Each subclass returns its own type ("DESK" or "ROOM")
    public abstract String getType();

    // Each subclass returns a short description shown in the table
    public abstract String getInfo();

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getFloor() {
        return floor;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setFloor(int floor) {
        this.floor = floor;
    }

    @Override
    public String toString() {
        return getType() + ": " + name + " (floor " + floor + ")";
    }
}
