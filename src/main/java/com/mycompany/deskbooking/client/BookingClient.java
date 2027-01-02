package com.mycompany.deskbooking.client;

import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.exception.CapacityExceededException;
import com.mycompany.deskbooking.exception.InvalidBookingException;
import com.mycompany.deskbooking.exception.MembershipInactiveException;
import com.mycompany.deskbooking.exception.TimeOverlapException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

// Talks with the server through a TCP socket. The window uses this class only
public class BookingClient {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 10000;

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public synchronized void connect(String host, int port) throws BookingException {
        close();
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        } catch (IOException e) {
            closeSocket();
            throw new BookingException("Cannot connect to server at " + host + ":" + port);
        }
    }

    public synchronized boolean isConnected() {
        return socket != null;
    }

    // The server remembers who logged in, so the other commands do not send the member id
    public synchronized int login(String userName) throws BookingException {
        if (userName.contains(";")) {
            throw new InvalidBookingException("User name can not contain ;");
        }
        return Integer.parseInt(send("LOGIN;" + userName));
    }

    // Each item is: {id, name, type, info}
    public synchronized ArrayList<String[]> getUnits(String type) throws BookingException {
        return sendAndReadList("UNITS;" + type);
    }

    // Each item is: {id, unitName, date, start, end, people, status}
    public synchronized ArrayList<String[]> getMyBookings() throws BookingException {
        return sendAndReadList("MYBOOKINGS");
    }

    public synchronized int book(int unitId, String date, String start, String end, int people)
            throws BookingException {
        return Integer.parseInt(send("BOOK;" + unitId + ";" + date + ";" + start + ";" + end + ";" + people));
    }

    public synchronized void cancel(int bookingId) throws BookingException {
        send("CANCEL;" + bookingId);
    }

    public synchronized void checkIn(int bookingId) throws BookingException {
        send("CHECKIN;" + bookingId);
    }

    public synchronized void checkOut(int bookingId) throws BookingException {
        send("CHECKOUT;" + bookingId);
    }

    public synchronized void close() {
        if (out != null) {
            out.println("QUIT");
        }
        closeSocket();
    }

    private void closeSocket() {
        try {
            if (socket != null) {
                // Closing the socket closes its input and output streams too
                socket.close();
            }
        } catch (IOException e) {
            System.out.println("Can not close socket: " + e.getMessage());
        }
        socket = null;
        in = null;
        out = null;
    }

    // Sends one command and returns the text after "OK;"
    private String send(String command) throws BookingException {
        String line = sendAndRead(command);
        checkError(line);
        return line.substring(3);
    }

    // Sends one command and reads lines until "END"
    private ArrayList<String[]> sendAndReadList(String command) throws BookingException {
        ArrayList<String[]> list = new ArrayList<>();
        String line = sendAndRead(command);
        while (!line.equals("END")) {
            checkError(line);
            // Remove the first word (UNIT or BOOKING), then split the fields
            list.add(line.substring(line.indexOf(";") + 1).split(";", -1));
            line = readLine();
        }
        return list;
    }

    // The server answers errors as: ERROR;ExceptionName;message
    // Here we throw the same exception again in the client
    private void checkError(String line) throws BookingException {
        if (!line.startsWith("ERROR;")) {
            return;
        }
        String[] parts = line.split(";", 3);
        String name = parts[1];
        String message = parts[2];
        if (name.equals("TimeOverlapException")) {
            throw new TimeOverlapException(message);
        } else if (name.equals("MembershipInactiveException")) {
            throw new MembershipInactiveException(message);
        } else if (name.equals("CapacityExceededException")) {
            throw new CapacityExceededException(message);
        } else if (name.equals("InvalidBookingException")) {
            throw new InvalidBookingException(message);
        } else {
            throw new BookingException(message);
        }
    }

    private String sendAndRead(String command) throws BookingException {
        if (out == null) {
            throw new BookingException("Not connected to server");
        }
        out.println(command);
        return readLine();
    }

    private String readLine() throws BookingException {
        try {
            String line = in.readLine();
            if (line == null) {
                closeSocket();
                throw new BookingException("Server closed the connection");
            }
            return line;
        } catch (IOException e) {
            closeSocket();
            throw new BookingException("Connection lost: " + e.getMessage());
        }
    }
}
