package com.mycompany.deskbooking.server;

import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.util.AppLogger;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

// The server: waits for clients and starts one thread for each client
public class BookingServer {

    public static final int PORT = 5000;
    private static final Logger log = AppLogger.getLogger();

    public static void main(String[] args) {
        // One service object, shared by all clients
        BookingService service = new BookingService();
        try {
            service.load();
        } catch (BookingException e) {
            log.severe("Server can not start: " + e.getMessage());
            return;
        }

        int clientNo = 1;
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            log.info("Server started on port " + PORT);

            while (true) {
                // Wait for the next client
                Socket socket = serverSocket.accept();
                log.info("Client " + clientNo + " connected from " + socket.getInetAddress());

                ClientHandler handler = new ClientHandler(socket, service, clientNo);
                handler.start();
                clientNo++;
            }
        } catch (IOException e) {
            log.log(Level.SEVERE, "Server error", e);
        }
    }
}
