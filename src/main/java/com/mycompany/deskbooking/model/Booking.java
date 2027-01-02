package com.mycompany.deskbooking.model;

// One booking of a unit by a member, on a date, between two times
public class Booking {

    private int id;
    private int unitId;
    private String unitName;
    private String date;      // format: yyyy-MM-dd
    private String startTime; // format: HH:mm
    private String endTime;   // format: HH:mm
    private int people;
    private String status;    // BOOKED, CHECKED IN or FINISHED

    public Booking(int id, int unitId, String unitName, String date,
                   String startTime, String endTime, int people, String status) {
        this.id = id;
        this.unitId = unitId;
        this.unitName = unitName;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.people = people;
        this.status = status;
    }

    // Two times on the same day overlap when:
    //     old.start < new.end   AND   old.end > new.start
    // compareTo() works here because "HH:mm" text has the same order as the time
    public boolean overlaps(String newDate, String newStart, String newEnd) {
        return date.equals(newDate)
                && startTime.compareTo(newEnd) < 0
                && endTime.compareTo(newStart) > 0;
    }

    public int getId() {
        return id;
    }

    public int getUnitId() {
        return unitId;
    }

    public String getUnitName() {
        return unitName;
    }

    public String getDate() {
        return date;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public int getPeople() {
        return people;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "Booking{" + "id=" + id + ", unit=" + unitName + ", date=" + date
                + ", " + startTime + "-" + endTime + "}";
    }
}
