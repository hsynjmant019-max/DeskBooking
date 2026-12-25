package com.mycompany.deskbooking.db;

import com.mycompany.deskbooking.exception.DatabaseException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Opens a connection to the MySQL database
public class DBConnection {

    // Change these values if your MySQL settings are different
    // (WAMP default: user "root" with an empty password)
    private static final String URL = "jdbc:mysql://localhost:3306/desk_booking";
    private static final String USER = "root";
    private static final String PASS = "";

    public static Connection getConnection() throws DatabaseException {
        try {
            // Load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            // Establish Connection
            Connection con = DriverManager.getConnection(URL, USER, PASS);
            return con;
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("MySQL driver not found");
        } catch (SQLException e) {
            throw new DatabaseException("Can not connect to database. Is MySQL running?");
        }
    }
}
