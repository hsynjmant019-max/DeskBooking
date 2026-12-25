package com.mycompany.deskbooking.model;

// One booking of a space by a user, on a date, between two times
public class Booking {

    private int id;
    private int userId;
    private int spaceId;
    private String spaceName;
    private String date;      // format: yyyy-MM-dd
    private String startTime; // format: HH:mm
    private String endTime;   // format: HH:mm

    public Booking(int id, int userId, int spaceId, String spaceName,
                   String date, String startTime, String endTime) {
        this.id = id;
        this.userId = userId;
        this.spaceId = spaceId;
        this.spaceName = spaceName;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public int getSpaceId() {
        return spaceId;
    }

    public String getSpaceName() {
        return spaceName;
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

    @Override
    public String toString() {
        return "Booking{" + "id=" + id + ", space=" + spaceName + ", date=" + date
                + ", " + startTime + "-" + endTime + "}";
    }
}
