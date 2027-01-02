package com.mycompany.deskbooking.server;

import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.model.Booking;
import com.mycompany.deskbooking.model.WorkspaceUnit;
import com.mycompany.deskbooking.util.AppLogger;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

// Handles each client using a separate Thread
public class ClientHandler extends Thread {

    private static final Logger log = AppLogger.getLogger();

    private final Socket socket;
    private final BookingService service;
    private final int clientNo;

    // Set by LOGIN. The client never sends the member id,
    // so he can not book or cancel in the name of another member
    private int memberId = -1;

    public ClientHandler(Socket socket, BookingService service, int clientNo) {
        this.socket = socket;
        this.service = service;
        this.clientNo = clientNo;
    }

    @Override
    public void run() {
        // try-with-resources closes the socket and the streams at the end
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

            String line = in.readLine();
            while (line != null && !line.equals("QUIT")) {
                handleCommand(line, out);
                line = in.readLine();
            }
            log.info("Client " + clientNo + " disconnected");
        } catch (IOException e) {
            log.warning("Client " + clientNo + " connection error: " + e.getMessage());
        }
    }

    // One request is one line, and its fields are separated by ;
    private void handleCommand(String line, PrintWriter out) {
        String[] parts = line.split(";", -1);
        String command = parts[0];
        try {
            if (command.equals("LOGIN")) {
                memberId = service.login(parts[1].trim());
                log.info("Member " + parts[1].trim() + " logged in (client " + clientNo + ")");
                out.println("OK;" + memberId);

            } else if (memberId == -1) {
                throw new BookingException("Please login first");

            } else if (command.equals("UNITS")) {
                for (WorkspaceUnit u : service.getUnits(parts[1])) {
                    out.println("UNIT;" + u.getId() + ";" + u.getName() + ";" + u.getType() + ";" + u.getInfo());
                }
                out.println("END");

            } else if (command.equals("MYBOOKINGS")) {
                for (Booking b : service.getMemberBookings(memberId)) {
                    out.println("BOOKING;" + b.getId() + ";" + b.getUnitName() + ";" + b.getDate() + ";"
                            + b.getStartTime() + ";" + b.getEndTime() + ";" + b.getPeople() + ";" + b.getStatus());
                }
                out.println("END");

            } else if (command.equals("BOOK")) {
                int unitId = Integer.parseInt(parts[1]);
                int people = Integer.parseInt(parts[5]);
                int bookingId = service.book(memberId, unitId, parts[2], parts[3], parts[4], people);
                log.info("Booking " + bookingId + " created: member " + memberId + ", unit " + unitId
                        + ", " + parts[2] + " " + parts[3] + "-" + parts[4]);
                out.println("OK;" + bookingId);

            } else if (command.equals("CANCEL")) {
                service.cancel(memberId, Integer.parseInt(parts[1]));
                log.info("Booking " + parts[1] + " cancelled by member " + memberId);
                out.println("OK;cancelled");

            } else if (command.equals("CHECKIN")) {
                service.checkIn(memberId, Integer.parseInt(parts[1]));
                log.info("Booking " + parts[1] + " check in by member " + memberId);
                out.println("OK;checked in");

            } else if (command.equals("CHECKOUT")) {
                service.checkOut(memberId, Integer.parseInt(parts[1]));
                log.info("Booking " + parts[1] + " check out by member " + memberId);
                out.println("OK;checked out");

            } else {
                throw new BookingException("Unknown command");
            }
        } catch (BookingException e) {
            // Send the name of the exception too, so the client can throw the same one
            String name = e.getClass().getSimpleName();
            String message = e.getMessage().replace("\r", " ").replace("\n", " ");
            log.warning("Client " + clientNo + ": " + name + ": " + message);
            out.println("ERROR;" + name + ";" + message);
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            log.warning("Client " + clientNo + " sent a bad command: " + line);
            out.println("ERROR;BookingException;Bad command");
        }
    }
}
