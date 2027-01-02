package com.mycompany.deskbooking.server;

import com.mycompany.deskbooking.db.BookingDAO;
import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.exception.CapacityExceededException;
import com.mycompany.deskbooking.exception.InvalidBookingException;
import com.mycompany.deskbooking.exception.MembershipInactiveException;
import com.mycompany.deskbooking.exception.TimeOverlapException;
import com.mycompany.deskbooking.model.Booking;
import com.mycompany.deskbooking.model.WorkspaceUnit;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.concurrent.ConcurrentHashMap;

// The rules of booking. ONE object of this class is shared by all client threads,
// so this is the place where a race condition could happen.
public class BookingService {

    private final BookingDAO dao = new BookingDAO();

    // ConcurrentHashMap is a HashMap that many threads can use at the same time.
    // key = unit id, value = the unit
    private final ConcurrentHashMap<Integer, WorkspaceUnit> units = new ConcurrentHashMap<>();
    // key = unit id, value = the coming bookings of this unit
    private final ConcurrentHashMap<Integer, ArrayList<Booking>> schedule = new ConcurrentHashMap<>();

    // Reads the units and the coming bookings from the database.
    // Called one time, before the server accepts clients
    public void load() throws BookingException {
        for (WorkspaceUnit unit : dao.getUnits("ALL")) {
            units.put(unit.getId(), unit);
            schedule.put(unit.getId(), new ArrayList<Booking>());
        }
        for (Booking booking : dao.getComingBookings()) {
            schedule.get(booking.getUnitId()).add(booking);
        }
    }

    // synchronized: two clients can not add the same new name at the same time
    public synchronized int login(String userName) throws BookingException {
        if (userName.isEmpty() || userName.length() > 50) {
            throw new InvalidBookingException("User name must be 1 to 50 letters");
        }
        return dao.login(userName);
    }

    public int book(int memberId, int unitId, String date, String start, String end, int people)
            throws BookingException {
        validate(date, start, end);

        WorkspaceUnit unit = units.get(unitId);
        if (unit == null) {
            throw new InvalidBookingException("This unit does not exist");
        }
        if (people < 1) {
            throw new InvalidBookingException("Number of people must be 1 or more");
        }
        if (people > unit.getCapacity()) {
            throw new CapacityExceededException("The capacity of " + unit.getName() + " is " + unit.getCapacity()
                    + ", you asked for " + people);
        }
        if (!dao.isMembershipActive(memberId, date)) {
            throw new MembershipInactiveException("Your membership is not active on " + date);
        }

        // CRITICAL BLOCK: "check if free" and "add" must be done together by one thread.
        // We lock the list of THIS unit only, so clients who book other units do not wait.
        ArrayList<Booking> bookings = schedule.get(unitId);
        synchronized (bookings) {
            for (Booking old : bookings) {
                if (old.overlaps(date, start, end)) {
                    throw new TimeOverlapException(unit.getName() + " is already booked on " + date
                            + " from " + old.getStartTime() + " to " + old.getEndTime());
                }
            }
            int bookingId = dao.addBooking(memberId, unitId, date, start, end, people);
            bookings.add(new Booking(bookingId, unitId, unit.getName(), date, start, end, people, "BOOKED"));
            return bookingId;
        }
    }

    public void cancel(int memberId, int bookingId) throws BookingException {
        int unitId = dao.getBookingUnit(memberId, bookingId);
        ArrayList<Booking> bookings = schedule.get(unitId);
        // The same lock as book(), because we change the same list
        synchronized (bookings) {
            dao.cancelBooking(memberId, bookingId);
            Iterator<Booking> iterator = bookings.iterator();
            while (iterator.hasNext()) {
                if (iterator.next().getId() == bookingId) {
                    iterator.remove();
                }
            }
        }
    }

    public synchronized void checkIn(int memberId, int bookingId) throws BookingException {
        dao.checkIn(memberId, bookingId);
    }

    public synchronized void checkOut(int memberId, int bookingId) throws BookingException {
        dao.checkOut(memberId, bookingId);
    }

    public ArrayList<WorkspaceUnit> getUnits(String type) throws BookingException {
        return dao.getUnits(type);
    }

    public ArrayList<Booking> getMemberBookings(int memberId) throws BookingException {
        return dao.getMemberBookings(memberId);
    }

    // The server checks the data again, it does not trust what the client sends
    private void validate(String date, String start, String end) throws InvalidBookingException {
        LocalDate day;
        LocalTime from;
        LocalTime to;
        try {
            day = LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new InvalidBookingException("Date must be like yyyy-MM-dd");
        }
        try {
            from = LocalTime.parse(start);
            to = LocalTime.parse(end);
        } catch (DateTimeParseException e) {
            throw new InvalidBookingException("Time must be like HH:mm");
        }
        if (start.length() != 5 || end.length() != 5) {
            throw new InvalidBookingException("Time must be like HH:mm");
        }
        if (!to.isAfter(from)) {
            throw new InvalidBookingException("End time must be after start time");
        }
        if (day.isBefore(LocalDate.now())) {
            throw new InvalidBookingException("You cannot book a day in the past");
        }
        if (day.equals(LocalDate.now()) && !to.isAfter(LocalTime.now())) {
            throw new InvalidBookingException("This time has already passed today");
        }
    }
}
