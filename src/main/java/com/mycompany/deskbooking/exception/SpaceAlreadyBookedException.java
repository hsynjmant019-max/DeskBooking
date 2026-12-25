package com.mycompany.deskbooking.exception;

// Thrown when someone tries to book a space that is already booked at that time
public class SpaceAlreadyBookedException extends BookingException {

    public SpaceAlreadyBookedException(String s) {
        super(s);
    }
}
