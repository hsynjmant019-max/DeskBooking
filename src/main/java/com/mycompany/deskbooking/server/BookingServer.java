package com.mycompany.deskbooking.server;

import com.mycompany.deskbooking.util.AppLogger;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.logging.Logger;

public class BookingServer {

    public static final int PORT = 5000;
    private static final Logger log = AppLogger.getLogger();

    public static void main(String[] args) {
        BookingService service = new BookingService();
        int clientCount = 0;

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            log.info("Server started on port " + PORT);

            while (true) {
                Socket socket = serverSocket.accept();
                clientCount++;
                log.info("Client " + clientCount + " connected from " + socket.getInetAddress());

                ClientHandler handler = new ClientHandler(socket, service, clientCount);
                handler.start();
            }
        } catch (IOException e) {
            log.severe("Server error: " + e.getMessage());
        }
    }
}