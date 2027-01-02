# UML Class Diagram

```mermaid
classDiagram
    direction TB

    class WorkspaceUnit {
        <<abstract>>
        -int id
        -String name
        -int floor
        +getType()* String
        +getInfo()* String
        +getCapacity()* int
    }
    class HotDesk {
        -boolean hasMonitor
        +getType() String
        +getInfo() String
        +getCapacity() int
    }
    class MeetingPod {
        -int capacity
        -boolean hasProjector
        +getType() String
        +getInfo() String
        +getCapacity() int
    }
    class Booking {
        -int id
        -int unitId
        -String unitName
        -String date
        -String startTime
        -String endTime
        -int people
        -String status
        +overlaps(String date, String start, String end) boolean
    }
    WorkspaceUnit <|-- HotDesk
    WorkspaceUnit <|-- MeetingPod

    class BookingException
    class TimeOverlapException
    class MembershipInactiveException
    class CapacityExceededException
    class InvalidBookingException
    class DatabaseException
    Exception <|-- BookingException
    BookingException <|-- TimeOverlapException
    BookingException <|-- MembershipInactiveException
    BookingException <|-- CapacityExceededException
    BookingException <|-- InvalidBookingException
    BookingException <|-- DatabaseException

    class BookingServer {
        +int PORT$
        +main(String[] args)$
    }
    class ClientHandler {
        -Socket socket
        -BookingService service
        -int clientNo
        -int memberId
        +run() void
        -handleCommand(String line, PrintWriter out) void
    }
    class BookingService {
        -BookingDAO dao
        -ConcurrentHashMap~Integer, WorkspaceUnit~ units
        -ConcurrentHashMap~Integer, ArrayList~ schedule
        +load() void
        +login(String userName) int
        +book(...) int
        +cancel(int memberId, int bookingId) void
        +checkIn(int memberId, int bookingId) void
        +checkOut(int memberId, int bookingId) void
        -validate(String date, String start, String end) void
    }
    class BookingDAO {
        +login(String userName) int
        +isMembershipActive(int memberId, String date) boolean
        +getUnits(String type) ArrayList~WorkspaceUnit~
        +getMemberBookings(int memberId) ArrayList~Booking~
        +getComingBookings() ArrayList~Booking~
        +addBooking(...) int
        +cancelBooking(int memberId, int bookingId) void
        +checkIn(int memberId, int bookingId) void
        +checkOut(int memberId, int bookingId) void
    }
    class DBConnection {
        +getConnection()$ Connection
    }
    Thread <|-- ClientHandler
    BookingServer ..> ClientHandler : one per client
    ClientHandler --> BookingService : shared object
    BookingService --> BookingDAO
    BookingService o-- WorkspaceUnit
    BookingService o-- Booking
    BookingDAO ..> DBConnection : uses

    class AppLogger {
        +getLogger()$ Logger
    }
    class BookingClient {
        -Socket socket
        -BufferedReader in
        -PrintWriter out
        +connect(String host, int port) void
        +login(String userName) int
        +getUnits(String type) ArrayList~String[]~
        +getMyBookings() ArrayList~String[]~
        +book(...) int
        +cancel(int bookingId) void
        +checkIn(int bookingId) void
        +checkOut(int bookingId) void
        +close() void
    }
    class MainFrame {
        -BookingClient client
        -String host
        +actionPerformed(ActionEvent e) void
    }
    class ConcurrencyTest {
        +main(String[] args)$
    }
    class Main {
        +main(String[] args)$
    }
    JFrame <|-- MainFrame
    ActionListener <|.. MainFrame
    MainFrame --> BookingClient
    ConcurrencyTest ..> BookingClient : 10 threads
    BookingClient ..> ClientHandler : TCP socket (port 5000)
    Main ..> MainFrame
    Main ..> BookingServer
```

## Database (ER)

```mermaid
erDiagram
    member_subscriptions ||--o{ pod_bookings : makes
    workspace_units ||--o{ pod_bookings : "is booked in"
    pod_bookings ||--o| usage_sessions : "is used in"
    workspace_units {
        INT unit_id PK
        VARCHAR unit_name UK
        VARCHAR unit_type "DESK or POD"
        INT floor_no
        INT capacity
        BIT has_monitor
        BIT has_projector
    }
    member_subscriptions {
        INT member_id PK
        VARCHAR user_name UK
        VARCHAR full_name
        VARCHAR plan_name
        DATE start_date
        DATE end_date
        BIT is_active
    }
    pod_bookings {
        INT booking_id PK
        INT member_id FK
        INT unit_id FK
        DATE booking_date
        TIME start_time
        TIME end_time
        INT people_count
        DATETIME created_at
    }
    usage_sessions {
        INT session_id PK
        INT booking_id FK
        DATETIME check_in
        DATETIME check_out
    }
```
