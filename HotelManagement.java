import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * HotelManagement — Single-file Core Java (Console) with CSV persistence
 * ---------------------------------------------------------------------
 * Compile:  javac HotelManagement.java
 * Run:      java HotelManagement
 *
 * Starts with EMPTY data. Persists to CSV files in the current folder:
 *   - rooms.csv
 *   - customers.csv
 *   - bookings.csv
 *   - staff.csv
 * Generates reports to:
 *   - report.txt
 *
 * Notes:
 * - CSV is simple (no embedded commas). All writes rewrite the whole file to keep it consistent.
 * - Dates are ISO format: YYYY-MM-DD.
 * - Room/Staff types are FIXED and validated against known sets.
 */
public class HotelManagement {

    // ======= FILE NAMES =======
    static final String ROOMS_CSV = "rooms.csv";
    static final String CUSTOMERS_CSV = "customers.csv";
    static final String BOOKINGS_CSV = "bookings.csv";
    static final String STAFF_CSV = "staff.csv";
    static final String REPORT_TXT = "report.txt";

    // ======= FIXED TYPE SETS (DO NOT CHANGE) =======
    static final List<String> ROOM_TYPES = List.of(
            "Single",
            "Single Deluxe",
            "Double",
            "Double Deluxe",
            "Twin Sharing",
            "Family Room",
            "Suite",
            "Suite Deluxe",
            "Executive Suite",
            "Honeymoon Suite",
            "Junior Suite",
            "Deluxe Suite",
            "Executive Twin",
            "Heritage Suite",
            "Business Suite",
            "Presidential Suite",
            "Penthouse",
            "Royal Penthouse"
    );
    static final LinkedHashSet<String> ROOM_TYPES_SET = new LinkedHashSet<>(ROOM_TYPES);

    static final List<String> STAFF_ROLES = List.of(
            "Manager",
            "Assistant Manager",
            "Receptionist",
            "Concierge",
            "Housekeeping Staff",
            "Room Service",
            "Chef",
            "Waiter",
            "Security Guard",
            "Maintenance Staff",
            "Bellboy",
            "Accountant",
            "Event Coordinator",
            "Valet",
            "IT Support"
    );
    static final LinkedHashSet<String> STAFF_ROLES_SET = new LinkedHashSet<>(STAFF_ROLES);

    // ======= HELPERS =======
    // Returns the canonical allowed value matching input (case-insensitive), or null if not found.
    static String canonicalFrom(String input, java.util.LinkedHashSet<String> allowed) {
        if (input == null) return null;
        String trimmed = input.trim();
        for (String a : allowed) {
            if (a.equalsIgnoreCase(trimmed)) return a; // keep canonical casing
        }
        return null;
    }

    // ======= MODELS =======
    static class Room {
        int number;
        String type; // from ROOM_TYPES
        double pricePerNight;
        boolean occupied;

        Room(int number, String type, double pricePerNight, boolean occupied) {
            this.number = number;
            this.type = type;
            this.pricePerNight = pricePerNight;
            this.occupied = occupied;
        }

        @Override public String toString() {
            return "Room{number=" + number + ", type='" + type + "', price=" + pricePerNight + ", occupied=" + occupied + "}";
        }
    }

    static class Customer {
        int id;
        String name;
        String phone;

        Customer(int id, String name, String phone) {
            this.id = id;
            this.name = name;
            this.phone = phone;
        }

        @Override public String toString() {
            return "Customer{id=" + id + ", name='" + name + "', phone='" + phone + "'}";
        }
    }

    static class Staff {
        int id;
        String name;
        String role; // from STAFF_ROLES
        String phone;

        Staff(int id, String name, String role, String phone) {
            this.id = id;
            this.name = name;
            this.role = role;
            this.phone = phone;
        }

        @Override public String toString() {
            return "Staff{id=" + id + ", name='" + name + "', role='" + role + "', phone='" + phone + "'}";
        }
    }

    static class Booking {
        private static final AtomicInteger SEQ = new AtomicInteger(1000);
        int id;
        int roomNumber;
        int customerId;
        LocalDate checkIn;
        LocalDate checkOut;
        boolean active;
        boolean checkedIn;
        boolean checkedOut;

        Booking(int id, int roomNumber, int customerId, LocalDate checkIn, LocalDate checkOut, boolean active, boolean checkedIn, boolean checkedOut) {
            if (id == 0) this.id = SEQ.getAndIncrement();
            else {
                this.id = id;
                // ensure SEQ always larger than any loaded id
                SEQ.updateAndGet(prev -> Math.max(prev, id + 1));
            }
            this.roomNumber = roomNumber;
            this.customerId = customerId;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.active = active;
            this.checkedIn = checkedIn;
            this.checkedOut = checkedOut;
        }

        @Override public String toString() {
            return "Booking{id=" + id + ", room=" + roomNumber + ", customer=" + customerId +
                    ", in=" + checkIn + ", out=" + checkOut + ", active=" + active +
                    ", checkedIn=" + checkedIn + ", checkedOut=" + checkedOut + "}";
        }
    }

    // ======= CSV UTILS =======
    static class Csv {
        static void ensureFile(String path, String header) {
            try {
                if (!Files.exists(Path.of(path))) {
                    Files.write(Path.of(path), (header + System.lineSeparator()).getBytes());
                }
            } catch (IOException e) {
                System.err.println("Failed to ensure file " + path + ": " + e.getMessage());
            }
        }
        static List<String[]> readAll(String path) {
            List<String[]> rows = new ArrayList<>();
            try (BufferedReader br = Files.newBufferedReader(Path.of(path))) {
                String line;
                boolean first = true;
                while ((line = br.readLine()) != null) {
                    if (first) { first = false; continue; } // skip header
                    if (line.trim().isEmpty()) continue;
                    rows.add(line.split(",", -1));
                }
            } catch (IOException e) {
                // ignore, empty list
            }
            return rows;
        }
        static void writeAll(String path, String header, List<String[]> rows) {
            try (BufferedWriter bw = Files.newBufferedWriter(Path.of(path))) {
                bw.write(header);
                bw.newLine();
                for (String[] r : rows) {
                    bw.write(String.join(",", r));
                    bw.newLine();
                }
            } catch (IOException e) {
                System.err.println("Failed to write " + path + ": " + e.getMessage());
            }
        }
    }

    // ======= IN-MEMORY STORE + PERSISTENCE =======
    static class DataStore {
        Map<Integer, Room> rooms = new HashMap<>();
        Map<Integer, Customer> customers = new HashMap<>();
        Map<Integer, Booking> bookings = new HashMap<>();
        Map<Integer, Staff> staff = new HashMap<>();

        int nextCustomerId = 1;
        int nextStaffId = 1;

        void loadAll() {
            // ensure files exist with headers
            Csv.ensureFile(ROOMS_CSV, "number,type,price,occupied");
            Csv.ensureFile(CUSTOMERS_CSV, "id,name,phone");
            Csv.ensureFile(BOOKINGS_CSV, "id,roomNumber,customerId,checkIn,checkOut,active,checkedIn,checkedOut");
            Csv.ensureFile(STAFF_CSV, "id,name,role,phone");

            // Rooms
            for (String[] r : Csv.readAll(ROOMS_CSV)) {
                try {
                    int number = Integer.parseInt(r[0]);
                    String type = r[1];
                    double price = Double.parseDouble(r[2]);
                    boolean occupied = Boolean.parseBoolean(r[3]);
                    rooms.put(number, new Room(number, type, price, occupied));
                } catch (Exception ignored) {}
            }
            // Customers
            for (String[] r : Csv.readAll(CUSTOMERS_CSV)) {
                try {
                    int id = Integer.parseInt(r[0]);
                    String name = r[1];
                    String phone = r[2];
                    customers.put(id, new Customer(id, name, phone));
                    nextCustomerId = Math.max(nextCustomerId, id + 1);
                } catch (Exception ignored) {}
            }
            // Bookings
            for (String[] r : Csv.readAll(BOOKINGS_CSV)) {
                try {
                    int id = Integer.parseInt(r[0]);
                    int roomNumber = Integer.parseInt(r[1]);
                    int customerId = Integer.parseInt(r[2]);
                    LocalDate in = LocalDate.parse(r[3]);
                    LocalDate out = LocalDate.parse(r[4]);
                    boolean active = Boolean.parseBoolean(r[5]);
                    boolean checkedIn = Boolean.parseBoolean(r[6]);
                    boolean checkedOut = Boolean.parseBoolean(r[7]);
                    Booking b = new Booking(id, roomNumber, customerId, in, out, active, checkedIn, checkedOut);
                    bookings.put(b.id, b);
                } catch (Exception ignored) {}
            }
            // Staff
            for (String[] r : Csv.readAll(STAFF_CSV)) {
                try {
                    int id = Integer.parseInt(r[0]);
                    String name = r[1];
                    String role = r[2];
                    String phone = r[3];
                    staff.put(id, new Staff(id, name, role, phone));
                    nextStaffId = Math.max(nextStaffId, id + 1);
                } catch (Exception ignored) {}
            }
        }

        void saveRooms() {
            List<String[]> rows = new ArrayList<>();
            for (Room r : rooms.values()) {
                rows.add(new String[]{ String.valueOf(r.number), r.type, String.valueOf(r.pricePerNight), String.valueOf(r.occupied) });
            }
            Csv.writeAll(ROOMS_CSV, "number,type,price,occupied", rows);
        }
        void saveCustomers() {
            List<String[]> rows = new ArrayList<>();
            for (Customer c : customers.values()) {
                rows.add(new String[]{ String.valueOf(c.id), c.name, c.phone });
            }
            Csv.writeAll(CUSTOMERS_CSV, "id,name,phone", rows);
        }
        void saveBookings() {
            List<String[]> rows = new ArrayList<>();
            for (Booking b : bookings.values()) {
                rows.add(new String[]{
                        String.valueOf(b.id),
                        String.valueOf(b.roomNumber),
                        String.valueOf(b.customerId),
                        String.valueOf(b.checkIn),
                        String.valueOf(b.checkOut),
                        String.valueOf(b.active),
                        String.valueOf(b.checkedIn),
                        String.valueOf(b.checkedOut)
                });
            }
            Csv.writeAll(BOOKINGS_CSV, "id,roomNumber,customerId,checkIn,checkOut,active,checkedIn,checkedOut", rows);
        }
        void saveStaff() {
            List<String[]> rows = new ArrayList<>();
            for (Staff s : staff.values()) {
                rows.add(new String[]{ String.valueOf(s.id), s.name, s.role, s.phone });
            }
            Csv.writeAll(STAFF_CSV, "id,name,role,phone", rows);
        }
    }

    // ======= SERVICES =======
    static class RoomService {
        private final DataStore db;
        RoomService(DataStore db) { this.db = db; }

        boolean addRoom(int number, String type, double price) {
            if (number <= 0 || price <= 0) return false;
            String canon = canonicalFrom(type, ROOM_TYPES_SET);
            if (canon == null) {
                throw new IllegalArgumentException("Type must be one of: " + String.join(" | ", ROOM_TYPES));
            }
            if (db.rooms.containsKey(number)) return false;
            db.rooms.put(number, new Room(number, canon, price, false));
            db.saveRooms();
            return true;
        }
        List<Room> listRooms() {
            List<Room> list = new ArrayList<>(db.rooms.values());
            list.sort(Comparator.comparingInt(r -> r.number));
            return list;
        }
        List<Room> listAvailable() {
            List<Room> list = new ArrayList<>();
            for (Room r : db.rooms.values()) if (!r.occupied) list.add(r);
            list.sort(Comparator.comparingInt(r -> r.number));
            return list;
        }
        List<Room> listOccupied() {
            List<Room> list = new ArrayList<>();
            for (Room r : db.rooms.values()) if (r.occupied) list.add(r);
            list.sort(Comparator.comparingInt(r -> r.number));
            return list;
        }
    }

    static class CustomerService {
        private final DataStore db;
        CustomerService(DataStore db) { this.db = db; }

        Customer register(String name, String phone) {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("Name required");
            Customer c = new Customer(db.nextCustomerId++, name.trim(), phone == null ? "" : phone.trim());
            db.customers.put(c.id, c);
            db.saveCustomers();
            return c;
        }
        List<Customer> list() {
            List<Customer> list = new ArrayList<>(db.customers.values());
            list.sort(Comparator.comparingInt(c -> c.id));
            return list;
        }
    }

    static class StaffService {
        private final DataStore db;
        StaffService(DataStore db) { this.db = db; }

        Staff add(String name, String role, String phone) {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("Name required");
            String canon = canonicalFrom(role, STAFF_ROLES_SET);
            if (canon == null) {
                throw new IllegalArgumentException("Role must be one of: " + String.join(" | ", STAFF_ROLES));
            }
            Staff s = new Staff(db.nextStaffId++, name.trim(), canon, phone == null ? "" : phone.trim());
            db.staff.put(s.id, s);
            db.saveStaff();
            return s;
        }
        boolean remove(int staffId) {
            if (db.staff.remove(staffId) != null) { db.saveStaff(); return true; }
            return false;
        }
        List<Staff> list() {
            List<Staff> list = new ArrayList<>(db.staff.values());
            list.sort(Comparator.comparingInt(s -> s.id));
            return list;
        }
    }

    static class BookingService {
        private final DataStore db;
        BookingService(DataStore db) { this.db = db; }

        Booking book(int roomNumber, int customerId, LocalDate in, LocalDate out) {
            if (out.isBefore(in) || out.isEqual(in)) throw new IllegalArgumentException("Check-out must be after check-in");
            Room r = db.rooms.get(roomNumber);
            if (r == null) throw new IllegalArgumentException("Room not found: " + roomNumber);
            if (!db.customers.containsKey(customerId)) throw new IllegalArgumentException("Customer not found: " + customerId);
            if (!isRoomFreeOnDates(roomNumber, in, out)) throw new IllegalStateException("Room not available");
            Booking b = new Booking(0, roomNumber, customerId, in, out, true, false, false);
            db.bookings.put(b.id, b);
            db.saveBookings();
            return b;
        }
        boolean isRoomFreeOnDates(int roomNumber, LocalDate in, LocalDate out) {
            for (Booking b : db.bookings.values()) {
                if (!b.active) continue;
                if (b.roomNumber != roomNumber) continue;
                // overlap if NOT (out <= in_existing || in >= out_existing-1)
                if (!(out.isBefore(b.checkIn) || in.isAfter(b.checkOut.minusDays(1)))) return false;
            }
            return true;
        }
        String cancel(int bookingId) {
            Booking b = db.bookings.get(bookingId);
            if (b == null) return "Not found.";
            if (!b.active) return "Already cancelled.";
            if (b.checkedIn) return "Cannot cancel after check-in. Please check-out first.";
            b.active = false;
            db.saveBookings();
            return "Cancelled.";
        }
        String checkIn(int bookingId) {
            Booking b = db.bookings.get(bookingId);
            if (b == null) return "Not found.";
            if (!b.active) return "Booking is cancelled.";
            if (b.checkedIn) return "Already checked in.";
            b.checkedIn = true;
            Room r = db.rooms.get(b.roomNumber);
            if (r != null) r.occupied = true;
            db.saveBookings(); db.saveRooms();
            return "Checked in.";
        }
        String checkOut(int bookingId) {
            Booking b = db.bookings.get(bookingId);
            if (b == null) return "Not found.";
            if (!b.checkedIn) return "Cannot check-out before check-in.";
            if (b.checkedOut) return "Already checked out.";
            b.checkedOut = true;
            Room r = db.rooms.get(b.roomNumber);
            if (r != null) r.occupied = false;
            db.saveBookings(); db.saveRooms();
            return "Checked out.";
        }
        List<Booking> list() {
            List<Booking> list = new ArrayList<>(db.bookings.values());
            list.sort(Comparator.comparingInt(b -> b.id));
            return list;
        }
    }

    // ======= REPORTS =======
    static class Reports {
        static void writeReport(DataStore db) {
            int totalRooms = db.rooms.size();
            long occupied = db.rooms.values().stream().filter(r -> r.occupied).count();
            int totalCustomers = db.customers.size();
            int totalStaff = db.staff.size();
            int totalBookings = db.bookings.size();
            long activeBookings = db.bookings.values().stream().filter(b -> b.active).count();

            List<String> lines = new ArrayList<>();
            lines.add("HOTEL REPORT");
            lines.add("============");
            lines.add("Generated: " + java.time.LocalDateTime.now());
            lines.add("");
            lines.add("Rooms: " + totalRooms);
            lines.add(" - Occupied now: " + occupied);
            lines.add("Customers: " + totalCustomers);
            lines.add("Staff: " + totalStaff);
            lines.add("Bookings (all-time): " + totalBookings);
            lines.add(" - Active: " + activeBookings);
            lines.add("");
            lines.add("Upcoming Active Bookings:");
            db.bookings.values().stream()
                    .filter(b -> b.active && b.checkIn.isAfter(LocalDate.now().minusDays(1)))
                    .sorted(Comparator.comparing(b -> b.checkIn))
                    .forEach(b -> lines.add("   #" + b.id + " Room " + b.roomNumber + " for Customer " + b.customerId + " [" + b.checkIn + " -> " + b.checkOut + "]"));

            try {
                Files.write(Path.of(REPORT_TXT), lines);
                System.out.println("Report written to " + REPORT_TXT);
            } catch (IOException e) {
                System.out.println("Failed to write report: " + e.getMessage());
            }
        }
    }

    // ======= CLI UI =======
    static class Menu {
        private final Scanner sc = new Scanner(System.in);
        private final DataStore db = new DataStore();
        private final RoomService roomSvc = new RoomService(db);
        private final CustomerService custSvc = new CustomerService(db);
        private final BookingService bookingSvc = new BookingService(db);
        private final StaffService staffSvc = new StaffService(db);

        void start() {
            db.loadAll(); // Start EMPTY unless CSVs already have data
            while (true) {
                System.out.println("\n=== HOTEL MANAGEMENT ===");
                System.out.println("1. Rooms");
                System.out.println("2. Customers");
                System.out.println("3. Bookings");
                System.out.println("4. Staff");
                System.out.println("5. Reports");
                System.out.println("0. Exit");
                System.out.print("Choice: ");
                String ch = sc.nextLine().trim();
                switch (ch) {
                    case "1": roomsMenu(); break;
                    case "2": customersMenu(); break;
                    case "3": bookingsMenu(); break;
                    case "4": staffMenu(); break;
                    case "5": Reports.writeReport(db); break;
                    case "0": System.out.println("Bye!"); return;
                    default: System.out.println("Invalid choice");
                }
            }
        }

        String joinList(List<String> items) {
            return String.join(", ", items);
        }

        void roomsMenu() {
            while (true) {
                System.out.println("\n-- Rooms --");
                System.out.println("1. Add Room");
                System.out.println("2. List Rooms (all)");
                System.out.println("3. List Available Rooms");
                System.out.println("4. List Occupied Rooms");
                System.out.println("0. Back");
                System.out.print("Choice: ");
                String ch = sc.nextLine().trim();
                switch (ch) {
                    case "1":
                        try {
                            System.out.print("Number (int): ");
                            int num = Integer.parseInt(sc.nextLine());
                            System.out.print("Type (one of: " + joinList(ROOM_TYPES) + "): ");
                            String type = sc.nextLine().trim();
                            System.out.print("Price per night (double): ");
                            double price = Double.parseDouble(sc.nextLine());
                            boolean ok = roomSvc.addRoom(num, type, price);
                            System.out.println(ok ? "Added." : "Room exists/invalid.");
                        } catch (Exception ex) {
                            System.out.println("Error: " + ex.getMessage());
                        }
                        break;
                    case "2":
                        List<Room> rooms = roomSvc.listRooms();
                        if (rooms.isEmpty()) System.out.println("(No rooms)");
                        for (Room r : rooms) System.out.println(r);
                        break;
                    case "3":
                        List<Room> free = roomSvc.listAvailable();
                        if (free.isEmpty()) System.out.println("(No available rooms)");
                        for (Room r : free) System.out.println(r);
                        break;
                    case "4":
                        List<Room> occ = roomSvc.listOccupied();
                        if (occ.isEmpty()) System.out.println("(No occupied rooms)");
                        for (Room r : occ) System.out.println(r);
                        break;
                    case "0": return;
                    default: System.out.println("Invalid");
                }
            }
        }

        void customersMenu() {
            while (true) {
                System.out.println("\n-- Customers --");
                System.out.println("1. Register");
                System.out.println("2. List Customers");
                System.out.println("0. Back");
                System.out.print("Choice: ");
                String ch = sc.nextLine().trim();
                switch (ch) {
                    case "1":
                        try {
                            System.out.print("Name: ");
                            String name = sc.nextLine();
                            System.out.print("Phone: ");
                            String phone = sc.nextLine();
                            Customer c = custSvc.register(name, phone);
                            System.out.println("Registered: " + c);
                        } catch (Exception ex) {
                            System.out.println("Error: " + ex.getMessage());
                        }
                        break;
                    case "2":
                        List<Customer> customers = custSvc.list();
                        if (customers.isEmpty()) System.out.println("(No customers)");
                        for (Customer c2 : customers) System.out.println(c2);
                        break;
                    case "0": return;
                    default: System.out.println("Invalid");
                }
            }
        }

        void bookingsMenu() {
            while (true) {
                System.out.println("\n-- Bookings --");
                System.out.println("1. New Booking (set dates only)");
                System.out.println("2. List Bookings");
                System.out.println("3. Cancel Booking");
                System.out.println("4. Mark Guest Check-In (on arrival)");
                System.out.println("5. Mark Guest Check-Out (on departure)");
                System.out.println("0. Back");
                System.out.print("Choice: ");
                String ch = sc.nextLine().trim();
                try {
                    switch (ch) {
                        case "1":
                            System.out.print("Room number (int): ");
                            int rn = Integer.parseInt(sc.nextLine());
                            System.out.print("Customer ID (int): ");
                            int cid = Integer.parseInt(sc.nextLine());
                            System.out.print("Check-in (YYYY-MM-DD): ");
                            LocalDate in = LocalDate.parse(sc.nextLine());
                            System.out.print("Check-out (YYYY-MM-DD): ");
                            LocalDate out = LocalDate.parse(sc.nextLine());
                            Booking b = bookingSvc.book(rn, cid, in, out);
                            System.out.println("Booked: " + b);
                            break;
                        case "2":
                            List<Booking> bs = bookingSvc.list();
                            if (bs.isEmpty()) System.out.println("(No bookings)");
                            for (Booking bb : bs) System.out.println(bb);
                            break;
                        case "3":
                            System.out.print("Booking ID (int): ");
                            int bid = Integer.parseInt(sc.nextLine());
                            System.out.println(bookingSvc.cancel(bid));
                            break;
                        case "4":
                            System.out.print("Booking ID (int): ");
                            int bid2 = Integer.parseInt(sc.nextLine());
                            System.out.println(bookingSvc.checkIn(bid2));
                            break;
                        case "5":
                            System.out.print("Booking ID (int): ");
                            int bid3 = Integer.parseInt(sc.nextLine());
                            System.out.println(bookingSvc.checkOut(bid3));
                            break;
                        case "0": return;
                        default: System.out.println("Invalid");
                    }
                } catch (Exception ex) {
                    System.out.println("Error: " + ex.getMessage());
                }
            }
        }

        void staffMenu() {
            while (true) {
                System.out.println("\n-- Staff --");
                System.out.println("1. Add Staff");
                System.out.println("2. List Staff");
                System.out.println("3. Remove Staff");
                System.out.println("0. Back");
                System.out.print("Choice: ");
                String ch = sc.nextLine().trim();
                switch (ch) {
                    case "1":
                        try {
                            System.out.print("Name: ");
                            String name = sc.nextLine();
                            System.out.print("Role (one of: " + String.join(", ", STAFF_ROLES) + "): ");
                            String role = sc.nextLine();
                            System.out.print("Phone: ");
                            String phone = sc.nextLine();
                            Staff s = staffSvc.add(name, role, phone);
                            System.out.println("Added: " + s);
                        } catch (Exception ex) {
                            System.out.println("Error: " + ex.getMessage());
                        }
                        break;
                    case "2":
                        List<Staff> list = staffSvc.list();
                        if (list.isEmpty()) System.out.println("(No staff)");
                        for (Staff s : list) System.out.println(s);
                        break;
                    case "3":
                        try {
                            System.out.print("Staff ID (int): ");
                            int sid = Integer.parseInt(sc.nextLine());
                            System.out.println(staffSvc.remove(sid) ? "Removed." : "Not found.");
                        } catch (Exception ex) {
                            System.out.println("Error: " + ex.getMessage());
                        }
                        break;
                    case "0": return;
                    default: System.out.println("Invalid");
                }
            }
        }
    }

    // ======= ENTRYPOINT =======
    public static void main(String[] args) {
        new Menu().start();
    }
}
