package com.mycompany.deskbooking.exception;

// Thrown when the database can not be reached or a query fails
public class DatabaseException extends BookingException {

    public DatabaseException(String s) {
        super(s);
    }
}
