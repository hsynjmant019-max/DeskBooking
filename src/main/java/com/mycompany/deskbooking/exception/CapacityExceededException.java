package com.mycompany.deskbooking.exception;

// Thrown when the number of people is more than the capacity of the unit
public class CapacityExceededException extends BookingException {

    public CapacityExceededException(String s) {
        super(s);
    }
}
