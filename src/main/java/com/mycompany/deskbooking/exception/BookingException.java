package com.mycompany.deskbooking.exception;

// Base exception of the project. All our own exceptions extend it
public class BookingException extends Exception {

    public BookingException(String s) {
        // Call constructor of parent Exception
        super(s);
    }
}
