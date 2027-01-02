package com.mycompany.deskbooking;

import com.mycompany.deskbooking.client.MainFrame;
import com.mycompany.deskbooking.server.BookingServer;
import com.mycompany.deskbooking.client.ConcurrencyTest;

// Start point of the JAR file.
//   java -jar DeskBooking.jar server          -> starts the server
//   java -jar DeskBooking.jar                 -> opens the client window (server on this computer)
//   java -jar DeskBooking.jar client 10.0.0.5 -> opens the client window (server on another computer)
//   java -jar DeskBooking.jar test            -> 10 clients book the same unit together (server must be running)
public class Main {

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("server")) {
            BookingServer.main(args);
        } else if (args.length > 0 && args[0].equals("test")) {
            ConcurrencyTest.main(args);
        } else {
            String host = "localhost";
            if (args.length > 1) {
                host = args[1];
            }
            MainFrame frame = new MainFrame(host);
            frame.setVisible(true);
        }
    }
}
