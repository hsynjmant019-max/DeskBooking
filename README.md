# Office Booking System (T09)

A desk and meeting room booking system written in Java.
Many users can connect to one server at the same time and book desks or meeting rooms.
The server makes sure that **two people can never book the same space at the same time**.

![Main window](docs/screenshot.png)

## Features

| Requirement | Where it is in the project |
|---|---|
| OOP and inheritance | `Space` (abstract base class) and its subclasses `Desk` and `MeetingRoom` (package `model`) |
| Multithreading and concurrency | `ClientHandler extends Thread` (one thread per client). `BookingService.book()` is `synchronized`, and `BookingDAO.addBooking()` locks the space row with `SELECT ... FOR UPDATE` inside a transaction |
| Client-server with TCP sockets | `BookingServer` (`ServerSocket` on port 5000) and `BookingClient` (`Socket`) |
| Database and JDBC | MySQL, 3 related tables (`users`, `spaces`, `bookings`), `PreparedStatement` everywhere, transactions with `setAutoCommit(false)`, `commit()` and `rollback()` |
| GUI | Swing, one window (`MainFrame`) |
| Custom exceptions | `BookingException`, `SpaceAlreadyBookedException`, `InvalidBookingException`, `DatabaseException` |
| Logging | `java.util.logging` (`AppLogger`), saved in the file `booking.log` |

## Project structure

```
DeskBooking/
├── pom.xml                      Maven project (opens directly in NetBeans)
├── dist/DeskBooking.jar         ready-to-run JAR
├── database/desk_booking.sql    DDL schema + sample data
├── docs/
│   ├── uml-class-diagram.md     UML class diagram + ER diagram (Mermaid)
│   ├── uml-class-diagram.png
│   ├── er-diagram.png
│   └── screenshot.png
└── src/main/java/com/mycompany/deskbooking/
    ├── Main.java                start point (server or client)
    ├── model/                   Space, Desk, MeetingRoom, Booking
    ├── exception/               the custom exceptions
    ├── db/                      DBConnection, BookingDAO (all SQL)
    ├── server/                  BookingServer, ClientHandler, BookingService
    ├── client/                  BookingClient, MainFrame (GUI)
    └── util/                    AppLogger
```

## Requirements

- JDK 17 or newer
- MySQL 5.5 or newer (for example WAMP Server)
- Maven (NetBeans already has it) only if you want to build the project yourself

## How to run

### 1. Create the database

Start MySQL (WAMP), open phpMyAdmin, go to the **SQL** tab and run the file `database/desk_booking.sql`.
Or from the MySQL console:

```
mysql -u root -p < database/desk_booking.sql
```

The program connects with user `root` and an empty password (WAMP default).
If your MySQL is different, change `URL`, `USER` and `PASS` in `src/main/java/com/mycompany/deskbooking/db/DBConnection.java` and build again.

### 2. Start the server

```
java -jar DeskBooking.jar server
```

### 3. Start one or more clients

```
java -jar DeskBooking.jar
```

To connect to a server on another computer:

```
java -jar DeskBooking.jar client 192.168.1.10
```

Open two clients with two different user names and try to book the same room at the same time: one of them gets the message *"... is already booked ..."*.

### Build the JAR yourself

Open the folder in NetBeans (File > Open Project) and press **Clean and Build**, or run:

```
mvn package
```

The runnable file is created at `target/DeskBooking.jar` (the MySQL driver is inside it).

## How the client talks to the server

Every request is one line of text, and fields are separated by `;`.

| Request | Answer |
|---|---|
| `LOGIN;ahmed` | `OK;1` |
| `SPACES;ALL` (or `DESK` / `ROOM`) | `SPACE;id;name;type;info` lines, then `END` |
| `BOOK;userId;spaceId;2026-12-20;09:00;11:00` | `OK;bookingId` |
| `MYBOOKINGS;userId` | `BOOKING;id;space;date;from;to` lines, then `END` |
| `CANCEL;userId;bookingId` | `OK;cancelled` |
| `QUIT` | (connection closed) |

Any error is answered with `ERROR;message`.

## How double booking is prevented

1. All client threads share one `BookingService` object, and its `book()` method is `synchronized`, so only one booking is processed at a time.
2. Inside the database the booking is one transaction:
   lock the space row (`SELECT ... FOR UPDATE`), check that no booking overlaps the time
   (`old.start < new.end AND old.end > new.start`), insert, then `commit()`.
   If anything fails, `rollback()` is called and nothing is saved.
