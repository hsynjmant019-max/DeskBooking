package com.mycompany.deskbooking.db;

import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.exception.DatabaseException;
import com.mycompany.deskbooking.exception.TimeOverlapException;
import com.mycompany.deskbooking.model.Booking;
import com.mycompany.deskbooking.model.HotDesk;
import com.mycompany.deskbooking.model.MeetingPod;
import com.mycompany.deskbooking.model.WorkspaceUnit;
import com.mycompany.deskbooking.util.AppLogger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.logging.Logger;

// All the SQL of the project is in this class (DAO = Data Access Object)
public class BookingDAO {

    private static final Logger log = AppLogger.getLogger();

    // The same SELECT is used for "my bookings" and for loading the schedule.
    // LEFT JOIN: a booking without a session (no check in yet) must also appear
    private static final String SELECT_BOOKINGS =
            "SELECT b.booking_id, b.unit_id, u.unit_name, b.booking_date, b.start_time, b.end_time, "
            + "b.people_count, s.check_in, s.check_out "
            + "FROM pod_bookings b INNER JOIN workspace_units u ON b.unit_id = u.unit_id "
            + "LEFT JOIN usage_sessions s ON s.booking_id = b.booking_id ";

    // ==================== members ====================

    // Returns the id of the member. A new name gets a TRIAL subscription for 30 days
    public int login(String userName) throws DatabaseException {
        Connection con = DBConnection.getConnection();
        try {
            int memberId = findMember(con, userName);
            if (memberId == -1) {
                PreparedStatement pstmt = con.prepareStatement(
                        "INSERT INTO member_subscriptions (user_name, full_name, plan_name, start_date, end_date) "
                        + "VALUES (?, ?, 'TRIAL', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY))");
                pstmt.setString(1, userName);
                pstmt.setString(2, userName);
                pstmt.executeUpdate();
                pstmt.close();
                memberId = findMember(con, userName);
                log.info("New member added: " + userName);
            }
            return memberId;
        } catch (SQLException e) {
            throw new DatabaseException("Login failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    private int findMember(Connection con, String userName) throws SQLException {
        PreparedStatement pstmt = con.prepareStatement(
                "SELECT member_id FROM member_subscriptions WHERE user_name = ?");
        pstmt.setString(1, userName);
        ResultSet rs = pstmt.executeQuery();
        int memberId = -1;
        if (rs.next()) {
            memberId = rs.getInt("member_id");
        }
        rs.close();
        pstmt.close();
        return memberId;
    }

    // Is the subscription of this member active on this day?
    public boolean isMembershipActive(int memberId, String date) throws DatabaseException {
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(
                    "SELECT member_id FROM member_subscriptions "
                    + "WHERE member_id = ? AND is_active = 1 AND start_date <= ? AND end_date >= ?");
            pstmt.setInt(1, memberId);
            pstmt.setString(2, date);
            pstmt.setString(3, date);
            ResultSet rs = pstmt.executeQuery();
            boolean active = rs.next();
            rs.close();
            pstmt.close();
            return active;
        } catch (SQLException e) {
            throw new DatabaseException("Can not read the membership: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // ==================== units ====================

    // Returns the units. type can be "ALL", "DESK" or "POD"
    public ArrayList<WorkspaceUnit> getUnits(String type) throws DatabaseException {
        ArrayList<WorkspaceUnit> list = new ArrayList<WorkspaceUnit>();
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt;
            if (type.equals("ALL")) {
                pstmt = con.prepareStatement("SELECT * FROM workspace_units ORDER BY unit_id");
            } else {
                pstmt = con.prepareStatement("SELECT * FROM workspace_units WHERE unit_type = ? ORDER BY unit_id");
                pstmt.setString(1, type);
            }
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("unit_id");
                String name = rs.getString("unit_name");
                int floor = rs.getInt("floor_no");
                // Create a HotDesk or a MeetingPod object (inheritance)
                if (rs.getString("unit_type").equals("DESK")) {
                    list.add(new HotDesk(id, name, floor, rs.getBoolean("has_monitor")));
                } else {
                    list.add(new MeetingPod(id, name, floor, rs.getInt("capacity"),
                            rs.getBoolean("has_projector")));
                }
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            throw new DatabaseException("Can not read units: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
        return list;
    }

    // ==================== bookings ====================

    // Returns the bookings of one member
    public ArrayList<Booking> getMemberBookings(int memberId) throws DatabaseException {
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(SELECT_BOOKINGS
                    + "WHERE b.member_id = ? ORDER BY b.booking_date, b.start_time");
            pstmt.setInt(1, memberId);
            ArrayList<Booking> list = readBookings(pstmt.executeQuery());
            pstmt.close();
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Can not read bookings: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // Returns the bookings of all members from today. The server reads them once when it starts
    public ArrayList<Booking> getComingBookings() throws DatabaseException {
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(SELECT_BOOKINGS
                    + "WHERE b.booking_date >= CURDATE()");
            ArrayList<Booking> list = readBookings(pstmt.executeQuery());
            pstmt.close();
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Can not read bookings: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    private ArrayList<Booking> readBookings(ResultSet rs) throws SQLException {
        ArrayList<Booking> list = new ArrayList<Booking>();
        while (rs.next()) {
            String status = "BOOKED";
            if (rs.getString("check_out") != null) {
                status = "FINISHED";
            } else if (rs.getString("check_in") != null) {
                status = "CHECKED IN";
            }
            // MySQL returns the time as 09:00:00, we only need 09:00
            list.add(new Booking(rs.getInt("booking_id"), rs.getInt("unit_id"), rs.getString("unit_name"),
                    rs.getString("booking_date"), rs.getString("start_time").substring(0, 5),
                    rs.getString("end_time").substring(0, 5), rs.getInt("people_count"), status));
        }
        rs.close();
        return list;
    }

    // Adds a booking inside a TRANSACTION and returns its number.
    // Steps: lock the unit row -> check if the time is free -> insert -> commit.
    // If anything goes wrong we rollback, so nothing half-done stays in the database.
    public int addBooking(int memberId, int unitId, String date, String start, String end, int people)
            throws BookingException {
        Connection con = DBConnection.getConnection();
        try {
            // Start the transaction
            con.setAutoCommit(false);

            // 1) Lock the row of this unit until commit/rollback.
            //    Another booking for the same unit must wait here.
            PreparedStatement lock = con.prepareStatement(
                    "SELECT unit_name FROM workspace_units WHERE unit_id = ? FOR UPDATE");
            lock.setInt(1, unitId);
            ResultSet rs = lock.executeQuery();
            if (!rs.next()) {
                con.rollback();
                throw new BookingException("This unit does not exist");
            }
            String unitName = rs.getString("unit_name");
            rs.close();
            lock.close();

            // 2) Is there another booking on the same day that overlaps this time?
            PreparedStatement check = con.prepareStatement(
                    "SELECT COUNT(*) FROM pod_bookings WHERE unit_id = ? AND booking_date = ? "
                    + "AND start_time < ? AND end_time > ?");
            check.setInt(1, unitId);
            check.setString(2, date);
            check.setString(3, end);
            check.setString(4, start);
            ResultSet rs2 = check.executeQuery();
            rs2.next();
            int count = rs2.getInt(1);
            rs2.close();
            check.close();
            if (count > 0) {
                con.rollback();
                throw new TimeOverlapException(unitName + " is already booked on "
                        + date + " between " + start + " and " + end);
            }

            // 3) Insert the new booking
            PreparedStatement insert = con.prepareStatement(
                    "INSERT INTO pod_bookings (member_id, unit_id, booking_date, start_time, end_time, people_count) "
                    + "VALUES (?, ?, ?, ?, ?, ?)");
            insert.setInt(1, memberId);
            insert.setInt(2, unitId);
            insert.setString(3, date);
            insert.setString(4, start);
            insert.setString(5, end);
            insert.setInt(6, people);
            insert.executeUpdate();
            insert.close();

            // 4) Read the id of the new booking
            PreparedStatement last = con.prepareStatement("SELECT LAST_INSERT_ID()");
            ResultSet rs3 = last.executeQuery();
            rs3.next();
            int bookingId = rs3.getInt(1);
            rs3.close();
            last.close();

            // Everything is OK, save it
            con.commit();
            return bookingId;
        } catch (SQLException e) {
            rollback(con);
            throw new DatabaseException("Booking failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // Returns the unit id of a booking. A member can only use his own bookings
    public int getBookingUnit(int memberId, int bookingId) throws BookingException {
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(
                    "SELECT unit_id FROM pod_bookings WHERE booking_id = ? AND member_id = ?");
            pstmt.setInt(1, bookingId);
            pstmt.setInt(2, memberId);
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) {
                throw new BookingException("Booking not found");
            }
            int unitId = rs.getInt("unit_id");
            rs.close();
            pstmt.close();
            return unitId;
        } catch (SQLException e) {
            throw new DatabaseException("Can not read the booking: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // Deletes a booking that was not used yet
    public void cancelBooking(int memberId, int bookingId) throws BookingException {
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(
                    "DELETE FROM pod_bookings WHERE booking_id = ? AND member_id = ? "
                    + "AND booking_id NOT IN (SELECT booking_id FROM usage_sessions)");
            pstmt.setInt(1, bookingId);
            pstmt.setInt(2, memberId);
            int result = pstmt.executeUpdate();
            pstmt.close();
            if (result == 0) {
                throw new BookingException("You can not cancel a booking after check in");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Cancel failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // ==================== usage sessions ====================

    // Check in: the member starts to use the unit. Allowed only on the day of the booking
    public void checkIn(int memberId, int bookingId) throws BookingException {
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(
                    "INSERT INTO usage_sessions (booking_id, check_in) "
                    + "SELECT booking_id, NOW() FROM pod_bookings "
                    + "WHERE booking_id = ? AND member_id = ? AND booking_date = CURDATE() "
                    + "AND booking_id NOT IN (SELECT booking_id FROM usage_sessions)");
            pstmt.setInt(1, bookingId);
            pstmt.setInt(2, memberId);
            int result = pstmt.executeUpdate();
            pstmt.close();
            if (result == 0) {
                throw new BookingException("Check in is allowed one time, on the day of the booking");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Check in failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // Check out: the member finished using the unit
    public void checkOut(int memberId, int bookingId) throws BookingException {
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(
                    "UPDATE usage_sessions SET check_out = NOW() WHERE check_out IS NULL AND booking_id IN "
                    + "(SELECT booking_id FROM pod_bookings WHERE booking_id = ? AND member_id = ?)");
            pstmt.setInt(1, bookingId);
            pstmt.setInt(2, memberId);
            int result = pstmt.executeUpdate();
            pstmt.close();
            if (result == 0) {
                throw new BookingException("You must check in before check out");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Check out failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // ==================== helpers ====================

    private void rollback(Connection con) {
        try {
            con.rollback();
        } catch (SQLException e) {
            log.warning("Rollback failed: " + e.getMessage());
        }
    }

    private void closeConnection(Connection con) {
        try {
            con.close();
        } catch (SQLException e) {
            log.warning("Can not close connection: " + e.getMessage());
        }
    }
}
