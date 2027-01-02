package com.mycompany.deskbooking.db;

import com.mycompany.deskbooking.exception.DatabaseException;
import com.mycompany.deskbooking.util.AppLogger;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

// Opens a connection to the MySQL database
public class DBConnection {

    // Change these values if your MySQL settings are different
    // (WAMP default: user "root" with an empty password)
    private static final String URL = "jdbc:mysql://localhost:3306/desk_booking";
    private static final String USER = "root";
    private static final String PASS = "";

    private static final Logger log = AppLogger.getLogger();

    public static Connection getConnection() throws DatabaseException {
        try {
            // Load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            // Establish Connection
            Connection con = DriverManager.getConnection(URL, USER, PASS);
            return con;
        } catch (ClassNotFoundException e) {
            log.log(Level.SEVERE, "MySQL driver not found", e);
            throw new DatabaseException("MySQL driver not found");
        } catch (SQLException e) {
            // The real reason (wrong password, no database, ...) is saved in the log file
            log.log(Level.SEVERE, "Can not connect to database", e);
            throw new DatabaseException("Can not connect to database. Is MySQL running?");
        }
    }
}
