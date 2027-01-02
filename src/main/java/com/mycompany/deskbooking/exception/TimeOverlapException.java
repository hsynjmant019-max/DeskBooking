package com.mycompany.deskbooking.exception;

// Thrown when the unit is already booked and the two times overlap
public class TimeOverlapException extends BookingException {

    public TimeOverlapException(String s) {
        super(s);
    }
}
