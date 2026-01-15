# 🏨 Hotel Management System (Core Java, Console-Based)

A **single-file Core Java Hotel Management System** with full **CSV persistence** and **report generation**.  
It manages rooms, customers, bookings, and staff — following real-world hotel operations (booking, check-in, check-out).

---

## 🚀 Features

### 🔹 Room Management
- Add new rooms (validated against fixed room types)
- List all rooms, available rooms, or occupied rooms
- Automatically marks rooms as occupied/unoccupied upon check-in/out

### 🔹 Customer Management
- Register new customers
- View all registered customers

### 🔹 Staff Management
- Add, list, and remove staff members
- Roles validated against fixed allowed roles (case-insensitive)

### 🔹 Booking Management
- Create new bookings (reservation only — does not auto-check-in)
- Prevent overlapping bookings for same room
- Cancel, check-in, and check-out bookings with proper validations:
  - Prevent double check-in
  - Prevent check-out before check-in
  - Prevent cancelling after check-in (must check-out first)

### 🔹 Reporting
- Generates a detailed `report.txt` showing:
  - Total rooms, customers, staff, bookings
  - Occupied room count
  - Active and upcoming bookings

---

## 📂 File Persistence

The system uses simple CSV files (auto-created on first run):

| File | Purpose |
|------|----------|
| `rooms.csv` | Stores all room details |
| `customers.csv` | Stores registered customers |
| `staff.csv` | Stores hotel staff records |
| `bookings.csv` | Stores booking data |
| `report.txt` | Auto-generated hotel summary report |

All data is stored in the **current directory** — no database required.

---

## 🧠 Fixed Room Types

| # | Room Type |
|---|------------|
| 1 | Single |
| 2 | Single Deluxe |
| 3 | Double |
| 4 | Double Deluxe |
| 5 | Twin Sharing |
| 6 | Family Room |
| 7 | Suite |
| 8 | Suite Deluxe |
| 9 | Executive Suite |
| 10 | Honeymoon Suite |
| 11 | Junior Suite |
| 12 | Deluxe Suite |
| 13 | Executive Twin |
| 14 | Heritage Suite |
| 15 | Business Suite |
| 16 | Presidential Suite |
| 17 | Penthouse |
| 18 | Royal Penthouse |

---

## 🧰 Fixed Staff Roles

| # | Role |
|---|------|
| 1 | Manager |
| 2 | Assistant Manager |
| 3 | Receptionist |
| 4 | Concierge |
| 5 | Housekeeping Staff |
| 6 | Room Service |
| 7 | Chef |
| 8 | Waiter |
| 9 | Security Guard |
| 10 | Maintenance Staff |
| 11 | Bellboy |
| 12 | Accountant |
| 13 | Event Coordinator |
| 14 | Valet |
| 15 | IT Support |

---

## ⚙️ How to Run

### **1. Compile**
```bash
javac HotelManagement.java
```

### **2. Run**
```bash
java HotelManagement
```

The app will auto-create CSV files and start with an empty dataset.

---

## 🖥️ Menu Overview

```
=== HOTEL MANAGEMENT ===
1. Rooms
2. Customers
3. Bookings
4. Staff
5. Reports
0. Exit
```

Each section contains sub-menus for adding, listing, and managing data.

---

## 🧾 Example Workflow

1. Add rooms and customers.  
2. Create a booking (sets check-in/check-out dates only).  
3. On arrival day → use **Check-In**.  
4. On departure day → use **Check-Out**.  
5. Generate report (`report.txt`).

---

## 🧱 Project Structure

```
HotelManagement.java     # Main source file (single-file project)
rooms.csv                # Room records
customers.csv            # Customer records
staff.csv                # Staff data
bookings.csv             # Booking records
report.txt               # Auto-generated report
```

---

## ✅ Realistic Behavior

- Room is **occupied only after check-in** (not just booking).
- Bookings specify **planned dates**, but occupancy depends on check-in/out.
- Prevents double or conflicting operations.

---

## 📦 No External Libraries

Everything uses **pure Core Java** (`java.io`, `java.time`, `java.util`).  
No dependencies, works on any JDK 8+.

---

## 👩‍💻 Author
- **Gayatri Shelar**  
- B.Sc. Information Technology (2022–2026)  
- Narsee Monjee College of Commerce and Economics, Mumbai  