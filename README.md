# Co-Working Space Desk & Meeting Pod Booking (T09)

A hot desk and meeting pod booking system written in Java (group G14).
Many members can connect to one server at the same time.
The server makes sure that **two members can never book the same unit at the same time**.

![Main window](docs/screenshot.png)

## Requirements of topic T09

| Requirement | Where it is in the project |
|---|---|
| Inheritance | `WorkspaceUnit` (abstract base class), subclasses `HotDesk` and `MeetingPod` |
| Client-server | `BookingServer` (`ServerSocket`, port 5000), `ClientHandler extends Thread` (one thread per client), `BookingClient` (`Socket`) |
| Concurrency | `BookingService`: `ConcurrentHashMap` of units and bookings + `synchronized` block for each unit |
| Proof of synchronization | `ConcurrencyTest`: 10 clients book the same pod together, only 1 succeeds |
| Database | 4 tables: `workspace_units`, `member_subscriptions`, `pod_bookings`, `usage_sessions` |
| JDBC | `BookingDAO`: `PreparedStatement` everywhere, a transaction with `commit()` and `rollback()` |
| Custom exceptions | `TimeOverlapException`, `MembershipInactiveException`, `CapacityExceededException` (+ `InvalidBookingException`, `DatabaseException`), all extend `BookingException` |
| GUI | `MainFrame` (Swing), `SwingWorker` keeps the window responsive |
| Logging | `java.util.logging` in `AppLogger`: console + file `booking.log` |

## How to run

You need JDK 17 or newer and MySQL (for example WAMP Server).

**1. Create the database.** Start MySQL, open phpMyAdmin, go to the **SQL** tab and run `database/desk_booking.sql`.
The program uses user `root` with an empty password (WAMP default).
If your MySQL is different, change `URL`, `USER` and `PASS` in `DBConnection.java` and build again.

**2. Start the server** (the database must be running first):

```
java -jar dist/DeskBooking.jar server
```

**3. Start one or more clients:**

```
java -jar dist/DeskBooking.jar
```

To connect to a server on another computer:

```
java -jar dist/DeskBooking.jar client 192.168.1.10
```

**In NetBeans:** File > Open Project, then Clean and Build. Run `BookingServer.java` first (Run File), then `Main.java`.
To make a new JAR run `mvn package`, the file is `target/DeskBooking.jar`.

## What to try

| Try | Result |
|---|---|
| `ahmed` and `sara` book the same pod at the same time | the second one gets `TimeOverlapException` |
| Login as `omar` (his subscription is finished) and book | `MembershipInactiveException` |
| Book `Pod Sahara` (6 seats) for 7 people | `CapacityExceededException` |
| Login as `ahmed`, select today's booking, Check in then Check out | the status changes, and a row is saved in `usage_sessions` |
| A new user name | he is added with a TRIAL subscription for 30 days |

Sample data is made for the day you run the SQL file, so run it again on the day of the demo.

## How double booking is prevented

1. All client threads share **one** `BookingService` object.
2. It has a `ConcurrentHashMap`: key = unit id, value = the list of bookings of this unit.
3. "Check if the time is free" and "add the booking" are inside one `synchronized` block,
   so only one thread can do them. The lock is the list of that unit,
   so members who book **other** units do not wait.
4. Two bookings overlap when `old.start < new.end AND old.end > new.start`.
5. The database is a second protection: the booking is a transaction that locks the unit row
   (`SELECT ... FOR UPDATE`), checks again, inserts, then `commit()`. Any error makes `rollback()`.

To see the proof, keep the server running and run:

```
java -jar dist/DeskBooking.jar test
```

The last lines must be `Booked: 1, rejected: 9` and `TEST PASSED: no double booking`.

## Protocol between client and server

Every request is one line of text, and fields are separated by `;`.

| Request | Answer |
|---|---|
| `LOGIN;ahmed` | `OK;memberId` |
| `UNITS;ALL` (or `DESK` / `POD`) | `UNIT;id;name;type;info` lines, then `END` |
| `MYBOOKINGS` | `BOOKING;id;unit;date;from;to;people;status` lines, then `END` |
| `BOOK;unitId;2027-01-20;09:00;11:00;4` | `OK;bookingId` |
| `CANCEL;bookingId` | `OK;cancelled` |
| `CHECKIN;bookingId` / `CHECKOUT;bookingId` | `OK;checked in` / `OK;checked out` |
| `QUIT` | (connection closed) |

Any error is answered with `ERROR;ExceptionName;message`.
