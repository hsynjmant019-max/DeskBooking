package com.mycompany.deskbooking.client;

import com.mycompany.deskbooking.exception.BookingException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class BookingClient {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 10000;

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public synchronized void connect(String host, int port) throws BookingException {
        close();
        try {
            Socket s = new Socket();
            s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            s.setSoTimeout(READ_TIMEOUT_MS);
            this.socket = s;
            this.in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            this.out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
        } catch (IOException e) {
            closeQuietly();
            throw new BookingException("Cannot connect to server at " + host + ":" + port);
        }
    }

    public synchronized boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    public synchronized int login(String userName) throws BookingException {
        String clean = userName == null ? "" : userName.trim();
        if (clean.isEmpty()) {
            throw new BookingException("Username cannot be empty");
        }
        return parseInt(send("LOGIN;" + clean));
    }

    // Each item is: {id, name, type, info}
    public synchronized ArrayList<String[]> getSpaces(String type) throws BookingException {
        String filter = (type == null || type.trim().isEmpty()) ? "ALL" : type.trim();
        return sendAndReadList("SPACES;" + filter, "SPACE");
    }

    public synchronized int book(int userId, int spaceId, String date, String start, String end)
            throws BookingException {
        String answer = send("BOOK;" + userId + ";" + spaceId + ";" + date + ";" + start + ";" + end);
        return parseInt(answer);
    }

    // Each item is: {id, spaceName, date, start, end}
    public synchronized ArrayList<String[]> getMyBookings(int userId) throws BookingException {
        return sendAndReadList("MYBOOKINGS;" + userId, "BOOKING");
    }

    public synchronized void cancel(int userId, int bookingId) throws BookingException {
        send("CANCEL;" + userId + ";" + bookingId);
    }

    public synchronized void close() {
        try {
            if (isConnected() && out != null) {
                out.println("QUIT");
            }
        } catch (Exception ignored) {
            // Best-effort protocol close
        } finally {
            closeQuietly();
        }
    }

    private void closeQuietly() {
        try {
            if (in != null) {
                in.close();
            }
        } catch (IOException ignored) {
        }
        if (out != null) {
            out.close();
        }
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        in = null;
        out = null;
        socket = null;
    }

    private int parseInt(String text) throws BookingException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new BookingException("Bad answer from server: " + text);
        }
    }

    private String send(String command) throws BookingException {
        String line = sendAndRead(command);
        if (line.startsWith("ERROR;")) {
            throw new BookingException(line.substring(6));
        }
        if (!line.startsWith("OK;")) {
            throw new BookingException("Bad answer from server: " + line);
        }
        return line.substring(3);
    }

    private ArrayList<String[]> sendAndReadList(String command, String expectedPrefix) throws BookingException {
        ArrayList<String[]> list = new ArrayList<>();
        String line = sendAndRead(command);
        while (!"END".equals(line)) {
            if (line.startsWith("ERROR;")) {
                throw new BookingException(line.substring(6));
            }
            String[] parts = line.split(";", -1);
            if (parts.length < 2 || !expectedPrefix.equals(parts[0])) {
                throw new BookingException("Bad list item from server: " + line);
            }
            String[] item = new String[parts.length - 1];
            System.arraycopy(parts, 1, item, 0, parts.length - 1);
            list.add(item);
            line = readLine();
        }
        return list;
    }

    private String sendAndRead(String command) throws BookingException {
        if (!isConnected() || out == null) {
            throw new BookingException("Not connected to server");
        }
        out.println(command);
        return readLine();
    }

    private String readLine() throws BookingException {
        try {
            if (in == null) {
                throw new BookingException("Not connected to server");
            }
            String line = in.readLine();
            if (line == null) {
                closeQuietly();
                throw new BookingException("Server closed the connection");
            }
            return line;
        } catch (IOException e) {
            closeQuietly();
            throw new BookingException("Connection lost: " + e.getMessage());
        }
    }
}