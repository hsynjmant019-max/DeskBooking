package com.mycompany.deskbooking.db;

import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.exception.DatabaseException;
import com.mycompany.deskbooking.exception.SpaceAlreadyBookedException;
import com.mycompany.deskbooking.model.Booking;
import com.mycompany.deskbooking.model.Desk;
import com.mycompany.deskbooking.model.MeetingRoom;
import com.mycompany.deskbooking.model.Space;
import com.mycompany.deskbooking.util.AppLogger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.logging.Logger;

// All the SQL of the project is in this class (DAO = Data Access Object)
public class BookingDAO {

    private static Logger log = AppLogger.getLogger();

    // Returns the id of the user. If the user is new, he is added first
    public int login(String userName) throws DatabaseException {
        Connection con = DBConnection.getConnection();
        try {
            int userId = findUser(con, userName);
            if (userId == -1) {
                PreparedStatement pstmt = con.prepareStatement(
                        "INSERT INTO users (user_name, full_name) VALUES (?, ?)");
                pstmt.setString(1, userName);
                pstmt.setString(2, userName);
                pstmt.executeUpdate();
                pstmt.close();
                userId = findUser(con, userName);
                log.info("New user added: " + userName);
            }
            return userId;
        } catch (SQLException e) {
            throw new DatabaseException("Login failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    private int findUser(Connection con, String userName) throws SQLException {
        PreparedStatement pstmt = con.prepareStatement(
                "SELECT user_id FROM users WHERE user_name = ?");
        pstmt.setString(1, userName);
        ResultSet rs = pstmt.executeQuery();
        int userId = -1;
        if (rs.next()) {
            userId = rs.getInt("user_id");
        }
        rs.close();
        pstmt.close();
        return userId;
    }

    // Returns the spaces. type can be "ALL", "DESK" or "ROOM"
    public ArrayList<Space> getSpaces(String type) throws DatabaseException {
        ArrayList<Space> list = new ArrayList<Space>();
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt;
            if (type.equals("ALL")) {
                pstmt = con.prepareStatement("SELECT * FROM spaces ORDER BY space_id");
            } else {
                pstmt = con.prepareStatement("SELECT * FROM spaces WHERE space_type = ? ORDER BY space_id");
                pstmt.setString(1, type);
            }
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("space_id");
                String name = rs.getString("space_name");
                int floor = rs.getInt("floor_no");
                // Create a Desk or a MeetingRoom object (inheritance)
                if (rs.getString("space_type").equals("DESK")) {
                    list.add(new Desk(id, name, floor, rs.getBoolean("has_monitor")));
                } else {
                    list.add(new MeetingRoom(id, name, floor, rs.getInt("capacity"),
                            rs.getBoolean("has_projector")));
                }
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            throw new DatabaseException("Can not read spaces: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
        return list;
    }

    // Returns the bookings of one user (uses INNER JOIN to get the space name)
    public ArrayList<Booking> getUserBookings(int userId) throws DatabaseException {
        ArrayList<Booking> list = new ArrayList<Booking>();
        Connection con = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = con.prepareStatement(
                    "SELECT b.booking_id, b.space_id, s.space_name, b.booking_date, b.start_time, b.end_time "
                    + "FROM bookings b INNER JOIN spaces s ON b.space_id = s.space_id "
                    + "WHERE b.user_id = ? ORDER BY b.booking_date, b.start_time");
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
             list.add(new Booking(
        rs.getInt("booking_id"),
        userId,
        rs.getInt("space_id"),
        rs.getString("space_name"),
        rs.getString("booking_date"),
        formatTime(rs.getString("start_time")),
        formatTime(rs.getString("end_time"))));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            throw new DatabaseException("Can not read bookings: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
        return list;
    }

    // Adds a booking inside a TRANSACTION.
    // Steps: lock the space row -> check if the time is free -> insert -> commit.
    // If anything goes wrong we rollback, so nothing half-done stays in the database.
    public int addBooking(int userId, int spaceId, String date, String start, String end)
            throws BookingException {
        Connection con = DBConnection.getConnection();
        try {
            // Start the transaction
            con.setAutoCommit(false);

            // 1) Lock the row of this space until commit/rollback.
            //    Another booking for the same space must wait here.
            PreparedStatement lock = con.prepareStatement(
                    "SELECT space_name FROM spaces WHERE space_id = ? FOR UPDATE");
            lock.setInt(1, spaceId);
            ResultSet rs = lock.executeQuery();
            if (!rs.next()) {
                rs.close();
                lock.close();
                con.rollback();
                throw new BookingException("This space does not exist");
            }
            String spaceName = rs.getString("space_name");
            rs.close();
            lock.close();

            // 2) Is there another booking on the same day that overlaps this time?
            //    Two times overlap when: old.start < new.end AND old.end > new.start
            PreparedStatement check = con.prepareStatement(
                    "SELECT COUNT(*) FROM bookings WHERE space_id = ? AND booking_date = ? "
                    + "AND start_time < ? AND end_time > ?");
            check.setInt(1, spaceId);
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
                throw new SpaceAlreadyBookedException(spaceName + " is already booked on "
                        + date + " between " + start + " and " + end);
            }

            // 3) Insert the new booking
            PreparedStatement insert = con.prepareStatement(
                    "INSERT INTO bookings (user_id, space_id, booking_date, start_time, end_time) "
                    + "VALUES (?, ?, ?, ?, ?)");
            insert.setInt(1, userId);
            insert.setInt(2, spaceId);
            insert.setString(3, date);
            insert.setString(4, start);
            insert.setString(5, end);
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
            try {
                con.rollback();
            } catch (SQLException ex) {
                log.warning("Rollback failed: " + ex.getMessage());
            }
            throw new DatabaseException("Booking failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    // Deletes a booking. A user can only delete his own booking
    public void cancelBooking(int userId, int bookingId) throws BookingException {
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);
            PreparedStatement pstmt = con.prepareStatement(
                    "DELETE FROM bookings WHERE booking_id = ? AND user_id = ?");
            pstmt.setInt(1, bookingId);
            pstmt.setInt(2, userId);
            int result = pstmt.executeUpdate();
            pstmt.close();
            if (result == 0) {
                con.rollback();
                throw new BookingException("Booking not found");
            }
            con.commit();
        } catch (SQLException e) {
            try {
                con.rollback();
            } catch (SQLException ex) {
                log.warning("Rollback failed: " + ex.getMessage());
            }
            throw new DatabaseException("Cancel failed: " + e.getMessage());
        } finally {
            closeConnection(con);
        }
    }

    private void closeConnection(Connection con) {
        try {
            if (con != null) {
                con.close();
            }
        } catch (SQLException e) {
            log.warning("Can not close connection: " + e.getMessage());
        }
    }
    private String formatTime(String rawTime) {
    if (rawTime == null) {
        return "";
    }
    return rawTime.length() >= 5 ? rawTime.substring(0, 5) : rawTime;
}
}
