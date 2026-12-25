package com.mycompany.deskbooking;

import com.mycompany.deskbooking.client.MainFrame;
import com.mycompany.deskbooking.server.BookingServer;

// Start point of the JAR file.
//   java -jar DeskBooking.jar server          -> starts the server
//   java -jar DeskBooking.jar                 -> opens the client window (server on this computer)
//   java -jar DeskBooking.jar client 10.0.0.5 -> opens the client window (server on another computer)
public class Main {

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("server")) {
            BookingServer.main(args);
        } else {
            String host = "localhost";
            if (args.length > 1) {
                host = args[1];
            }
            MainFrame frame = new MainFrame("Office Booking System", host);
            frame.setVisible(true);
        }
    }
}
