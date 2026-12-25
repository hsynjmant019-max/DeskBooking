package com.mycompany.deskbooking.server;

import com.mycompany.deskbooking.db.BookingDAO;
import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.model.Booking;
import com.mycompany.deskbooking.model.Space;
import com.mycompany.deskbooking.util.AppLogger;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.logging.Logger;

public class ClientHandler extends Thread {

    private final Socket socket;
    private final BookingService service;
    private final int clientNumber;
    private final BookingDAO dao = new BookingDAO();
    private static final Logger log = AppLogger.getLogger();

    public ClientHandler(Socket socket, BookingService service, int clientNumber) {
        this.socket = socket;
        this.service = service;
        this.clientNumber = clientNumber;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            String line;
            while ((line = in.readLine()) != null) {
                if ("QUIT".equals(line.trim())) {
                    break;
                }
                handleCommand(line, out);
            }
            log.info("Client " + clientNumber + " disconnected");
        } catch (IOException e) {
            log.warning("Client " + clientNumber + " connection error: " + e.getMessage());
        } finally {
            try {
                if (!socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException ignored) {
            }
        }
    }

    private void handleCommand(String line, PrintWriter out) {
        String[] parts = line.split(";", -1);
        String command = parts[0].trim();
        try {
            if ("LOGIN".equals(command)) {
                if (parts.length < 2 || parts[1].trim().isEmpty()) {
                    out.println("ERROR;Bad command");
                    return;
                }
                String userName = parts[1].trim();
                int userId = dao.login(userName);
                log.info("User " + userName + " logged in (client " + clientNumber + ")");
                out.println("OK;" + userId);

            } else if ("SPACES".equals(command)) {
                String type = (parts.length < 2 || parts[1].trim().isEmpty()) ? "ALL" : parts[1].trim();
                ArrayList<Space> spaces = dao.getSpaces(type);
                for (Space s : spaces) {
                    out.println("SPACE;" + s.getId() + ";" + s.getName() + ";" + s.getType() + ";" + s.getInfo());
                }
                out.println("END");

            } else if ("BOOK".equals(command)) {
                if (parts.length < 6) {
                    out.println("ERROR;Bad command");
                    return;
                }
                int userId = Integer.parseInt(parts[1].trim());
                int spaceId = Integer.parseInt(parts[2].trim());
                int bookingId = service.book(userId, spaceId, parts[3].trim(), parts[4].trim(), parts[5].trim());
                log.info("Booking " + bookingId + " created: user " + userId + ", space " + spaceId
                        + ", " + parts[3].trim() + " " + parts[4].trim() + "-" + parts[5].trim());
                out.println("OK;" + bookingId);

            } else if ("MYBOOKINGS".equals(command)) {
                if (parts.length < 2) {
                    out.println("ERROR;Bad command");
                    return;
                }
                int userId = Integer.parseInt(parts[1].trim());
                ArrayList<Booking> bookings = dao.getUserBookings(userId);
                for (Booking b : bookings) {
                    out.println("BOOKING;" + b.getId() + ";" + b.getSpaceName() + ";" + b.getDate()
                            + ";" + b.getStartTime() + ";" + b.getEndTime());
                }
                out.println("END");

            } else if ("CANCEL".equals(command)) {
                if (parts.length < 3) {
                    out.println("ERROR;Bad command");
                    return;
                }
                int userId = Integer.parseInt(parts[1].trim());
                int bookingId = Integer.parseInt(parts[2].trim());
                service.cancel(userId, bookingId);
                log.info("Booking " + bookingId + " cancelled by user " + userId);
                out.println("OK;cancelled");

            } else {
                out.println("ERROR;Unknown command");
            }
        } catch (BookingException e) {
            String message = e.getMessage() == null ? "Booking error" : e.getMessage().replace("\r", " ").replace("\n", " ");
            log.warning("Client " + clientNumber + ": " + message);
            out.println("ERROR;" + message);
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            log.warning("Client " + clientNumber + " sent a bad command: " + line);
            out.println("ERROR;Bad command");
        }
    }
}