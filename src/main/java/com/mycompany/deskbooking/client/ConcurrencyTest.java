package com.mycompany.deskbooking.client;

import com.mycompany.deskbooking.exception.BookingException;
import com.mycompany.deskbooking.exception.TimeOverlapException;
import com.mycompany.deskbooking.server.BookingServer;
import java.time.LocalDate;

// Proof of synchronization: 10 clients (10 threads, 10 sockets) try to book
// the same pod at the same time. Only ONE must succeed.
// Start the server first, then run this class.
public class ConcurrencyTest {

    private static final int CLIENTS = 10;
    private static final int UNIT_ID = 8; // Pod Medina

    private static int booked = 0;
    private static int rejected = 0;

    // Many threads change the counters, so the methods are synchronized
    private static synchronized void addBooked() {
        booked++;
    }

    private static synchronized void addRejected() {
        rejected++;
    }

    public static void main(String[] args) throws InterruptedException {
        // A day next week, so the test does not touch today's bookings
        String date = LocalDate.now().plusDays(7).toString();

        Runnable task = () -> {
            String name = Thread.currentThread().getName();
            BookingClient client = new BookingClient();
            try {
                client.connect("localhost", BookingServer.PORT);
                client.login(name);
                int bookingId = client.book(UNIT_ID, date, "10:00", "12:00", 2);
                addBooked();
                System.out.println(name + " BOOKED, number " + bookingId);
                // Wait until the other clients try, then delete the test booking
                Thread.sleep(2000);
                client.cancel(bookingId);
            } catch (TimeOverlapException e) {
                addRejected();
                System.out.println(name + " rejected: " + e.getMessage());
            } catch (BookingException | InterruptedException e) {
                System.out.println(name + " error: " + e.getMessage());
            } finally {
                client.close();
            }
        };

        Thread[] threads = new Thread[CLIENTS];
        for (int i = 0; i < CLIENTS; i++) {
            threads[i] = new Thread(task, "test" + (i + 1));
            threads[i].start();
        }
        // join(): wait for all threads before printing the result
        for (Thread t : threads) {
            t.join();
        }

        System.out.println("Booked: " + booked + ", rejected: " + rejected);
        if (booked == 1 && rejected == CLIENTS - 1) {
            System.out.println("TEST PASSED: no double booking");
        } else {
            System.out.println("TEST FAILED");
        }
    }
}
