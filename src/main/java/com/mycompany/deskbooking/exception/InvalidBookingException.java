package com.mycompany.deskbooking.exception;

// Thrown when the booking data is wrong (bad date, end time before start time, ...)
public class InvalidBookingException extends BookingException {

    public InvalidBookingException(String s) {
        super(s);
    }
}
