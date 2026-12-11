# Cinema Hall Booking & Management System

A pure Java (JDK 25, UTF-8, zero external dependencies) Object-Oriented Programming (OOP) project for **CSE391**, featuring a Swing desktop GUI, polymorphic seat/VIP pricing, a polymorphic payment system, atomic multi-seat booking, 80% refund cancellation, full admin back-end maintenance (movies, halls, and shows), and Java serialization persistence.

## Project Overview

- **Polymorphic Pricing & Discounts**:
  - `RegularSeat` (`1.0x` base price) vs. `VipSeat` (`1.5x` base price)
  - `Customer` with optional VIP membership (`10%` discount) vs. `Admin`
- **Polymorphic Payment System (`payment.PaymentMethod`)**:
  - `CashPayment`, `CreditCardPayment` (with digit validation and last-4 masking), and `MobilePayment` (e.g., LINE Pay), supporting both payment receipts and polymorphic refunds.
- **Atomic Booking & Seat Management**:
  - Each `Show` composes a `Seat[][]` grid (last row as `VipSeat`, earlier rows as `RegularSeat`).
  - `bookTickets(...)` validates every requested seat and processes payment before locking any seat, preventing partial reservations on `SeatUnavailableException`.
- **Cancellation & Revenue Tracking**:
  - `Booking.cancel(reason)` releases all reserved seats, refunds `80%` (`REFUND_RATE = 0.80`), triggers `paymentMethod.refund(...)`, and records an optional cancellation reason.
  - `CinemaSystem.getTotalRevenue()` sums active booking totals plus retained fees (`totalPrice - refundAmount`) from cancelled bookings.
- **Persistence**:
  - `DataStorage.save(...)` and `DataStorage.load(...)` serialize each branch's `CinemaSystem` to its own `.ser` file (`cinema_taipei.ser`, `cinema_kaohsiung.ser`, and `cinema_<branch>.ser` for dynamically added branches; `CinemaSystem.DEFAULT_DATA_FILE` fallback) using `ObjectOutputStream` / `ObjectInputStream` with explicit `try-catch-finally` resource handling.
- **Swing Multi-Branch Desktop UI (`ui.CinemaGUI` + `ui.CinemaBranchPanel`)**:
  - **Two-Row Tab Layout**: Outer tabs switch independent cinema branches (`Taipei Branch`, `Kaohsiung Branch`, plus `+ Add Branch` to create new branches on the fly); each branch owns its own `CinemaSystem` instance and `.ser` file.
  - **Available Shows & Booking**: Search shows, enter customer/VIP details, select seats on a color-coded seat map, preview live total price, choose a payment method, and book tickets.
  - **My Bookings & Cancellation**: View booking history (including payment method) and cancel bookings with an optional reason.
  - **Back-End Maintenance (Admin)**: Add movies, add/edit cinema halls, schedule/edit/remove shows (with active-booking protection), view live revenue summary, and save/reload serialized data.

## Directory Structure

```text
oop-new/
├── README.md
├── run.bat                       # Windows one-click compile & launch script
├── docs/
│   └── PROJECT_GUIDE.md          # Traditional Chinese guide, UML diagrams, CSE391 mapping & 6-member outline
├── src/
│   ├── Main.java                 # Application entry point (loads/seeds Taipei & Kaohsiung branches and launches CinemaGUI)
│   ├── exception/
│   │   ├── BookingException.java
│   │   └── SeatUnavailableException.java
│   ├── model/
│   │   ├── Admin.java
│   │   ├── Booking.java
│   │   ├── CinemaHall.java
│   │   ├── Customer.java
│   │   ├── Movie.java
│   │   ├── RegularSeat.java
│   │   ├── Seat.java
│   │   ├── Show.java
│   │   ├── User.java
│   │   └── VipSeat.java
│   ├── payment/
│   │   ├── CashPayment.java
│   │   ├── CreditCardPayment.java
│   │   ├── MobilePayment.java
│   │   └── PaymentMethod.java
│   ├── service/
│   │   ├── CinemaHallService.java
│   │   ├── CinemaSystem.java
│   │   └── DataStorage.java
│   └── ui/
│       ├── CinemaBranchPanel.java
│       └── CinemaGUI.java
└── test/
    └── CinemaSystemTest.java     # Pure Java assertion-based test suite (8 test groups)
```

## Build, Test & Run

### Quick Launch (Windows)
Double-click `run.bat` in the project root (`D:\code\oop-new`), or run `.\run.bat` in PowerShell to compile `src` and launch the GUI.

### Manual Commands (Windows PowerShell)

Run the following commands from `D:\code\oop-new`:

#### 1. Compile all source and test files
```powershell
javac -d out -encoding UTF-8 (Get-ChildItem -Recurse -Filter *.java src, test | ForEach-Object FullName)
```

#### 2. Run the automated test suite (`-ea` enables assertions)
```powershell
java -ea -cp out CinemaSystemTest
```
Expected output: `ALL TESTS PASSED (8/8 test groups)`

#### 3. Launch the Swing GUI application
```powershell
java -cp out Main
```

## Documentation

For split, presentation-ready UML Class Diagrams, updated Sequence Diagrams, CSE391 topic mappings, a 6-member 15-minute presentation outline, and an assignment report template, see [docs/PROJECT_GUIDE.md](docs/PROJECT_GUIDE.md).
