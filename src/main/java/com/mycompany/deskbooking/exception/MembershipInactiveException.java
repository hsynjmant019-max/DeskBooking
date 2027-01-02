package com.mycompany.deskbooking.exception;

// Thrown when the member has no active subscription on the booking day
public class MembershipInactiveException extends BookingException {

    public MembershipInactiveException(String s) {
        super(s);
    }
}
