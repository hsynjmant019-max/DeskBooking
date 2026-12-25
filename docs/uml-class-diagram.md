# UML Class Diagram

```mermaid
classDiagram
    direction TB

    class Space {
        <<abstract>>
        -int id
        -String name
        -int floor
        +Space(int id, String name, int floor)
        +getType()* String
        +getInfo()* String
        +getId() int
        +getName() String
        +getFloor() int
        +toString() String
    }
    class Desk {
        -boolean hasMonitor
        +Desk(int id, String name, int floor, boolean hasMonitor)
        +getType() String
        +getInfo() String
    }
    class MeetingRoom {
        -int capacity
        -boolean hasProjector
        +MeetingRoom(int id, String name, int floor, int capacity, boolean hasProjector)
        +getType() String
        +getInfo() String
    }
    class Booking {
        -int id
        -int userId
        -int spaceId
        -String spaceName
        -String date
        -String startTime
        -String endTime
    }
    Space <|-- Desk
    Space <|-- MeetingRoom

    class BookingException
    class SpaceAlreadyBookedException
    class InvalidBookingException
    class DatabaseException
    Exception <|-- BookingException
    BookingException <|-- SpaceAlreadyBookedException
    BookingException <|-- InvalidBookingException
    BookingException <|-- DatabaseException

    class DBConnection {
        -String URL$
        -String USER$
        -String PASS$
        +getConnection()$ Connection
    }
    class BookingDAO {
        +login(String userName) int
        +getSpaces(String type) ArrayList~Space~
        +getUserBookings(int userId) ArrayList~Booking~
        +addBooking(int userId, int spaceId, String date, String start, String end) int
        +cancelBooking(int userId, int bookingId) void
    }
    BookingDAO ..> DBConnection : uses
    BookingDAO ..> Space : creates
    BookingDAO ..> Booking : creates

    class BookingServer {
        +int PORT$
        +main(String[] args)$
    }
    class ClientHandler {
        -Socket socket
        -BookingService service
        -int clientNumber
        +run() void
        -handleCommand(String line, PrintWriter out) void
    }
    class BookingService {
        -BookingDAO dao
        +synchronized book(...) int
        +synchronized cancel(int userId, int bookingId) void
        -validate(String date, String start, String end) void
    }
    Thread <|-- ClientHandler
    BookingServer ..> ClientHandler : starts one per client
    ClientHandler --> BookingService : shared object
    ClientHandler --> BookingDAO
    BookingService --> BookingDAO

    class AppLogger {
        -Logger logger$
        +getLogger()$ Logger
    }

    class BookingClient {
        -Socket socket
        -BufferedReader in
        -PrintWriter out
        +connect(String host, int port) void
        +login(String userName) int
        +getSpaces(String type) ArrayList~String[]~
        +book(...) int
        +getMyBookings(int userId) ArrayList~String[]~
        +cancel(int userId, int bookingId) void
        +close() void
    }
    class MainFrame {
        -BookingClient client
        -int userId
        -int selectedSpaceId
        +actionPerformed(ActionEvent e) void
    }
    class Main {
        +main(String[] args)$
    }
    JFrame <|-- MainFrame
    ActionListener <|.. MainFrame
    MainFrame --> BookingClient
    BookingClient ..> ClientHandler : TCP socket (port 5000)
    Main ..> MainFrame
    Main ..> BookingServer
```

## Database (ER)

```mermaid
erDiagram
    users ||--o{ bookings : makes
    spaces ||--o{ bookings : "is booked in"
    users {
        INT user_id PK
        VARCHAR user_name UK
        VARCHAR full_name
    }
    spaces {
        INT space_id PK
        VARCHAR space_name
        VARCHAR space_type "DESK or ROOM"
        INT floor_no
        BIT has_monitor
        INT capacity
        BIT has_projector
    }
    bookings {
        INT booking_id PK
        INT user_id FK
        INT space_id FK
        DATE booking_date
        TIME start_time
        TIME end_time
        DATETIME created_at
    }
```
