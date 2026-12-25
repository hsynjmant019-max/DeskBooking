package com.mycompany.deskbooking.server;

import com.mycompany.deskbooking.db.BookingDAO;
import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.exception.InvalidBookingException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public class BookingService {

    private final BookingDAO dao = new BookingDAO();

    public synchronized int book(int userId, int spaceId, String date, String start, String end)
            throws BookingException {
        if (userId <= 0 || spaceId <= 0) {
            throw new InvalidBookingException("Invalid user or space id");
        }
        validate(date, start, end);
        return dao.addBooking(userId, spaceId, date, start, end);
    }

    public synchronized void cancel(int userId, int bookingId) throws BookingException {
        if (userId <= 0 || bookingId <= 0) {
            throw new InvalidBookingException("Invalid user or booking id");
        }
        dao.cancelBooking(userId, bookingId);
    }

    private void validate(String date, String start, String end) throws InvalidBookingException {
        LocalDate day;
        LocalTime from;
        LocalTime to;
        try {
            day = LocalDate.parse(date == null ? "" : date.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidBookingException("Date must be like yyyy-MM-dd");
        }
        try {
            from = LocalTime.parse(start == null ? "" : start.trim());
            to = LocalTime.parse(end == null ? "" : end.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidBookingException("Time must be like HH:mm");
        }
        if (day.isBefore(LocalDate.now())) {
            throw new InvalidBookingException("You cannot book a day in the past");
        }
        if (!to.isAfter(from)) {
            throw new InvalidBookingException("End time must be after start time");
        }
    }
}