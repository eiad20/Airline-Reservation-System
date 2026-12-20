# Airline Reservation System

A 5-module **Java + JavaFX** desktop Airline Reservation System built with clean Object-Oriented Programming principles, custom exception handling, CSV persistence, and a live interactive aviation UI.

---

## Features

- **Live Flight Radar** — Real-time Flightradar24-style world map with automatic dark/light atlas switching, animated plane markers, solid/dashed flight trails, zoom & pan, search/filter pills, airport hover tooltips, and a slide-in flight details panel.
- **Interactive Digital Passport** — Tier-styled passport cover (8-point compass rose, ICAO e-passport chip, gold VIP / silver Frequent Flyer / bronze Regular foil), spine-hinged page flips, country-specific vector immigration stamps, and tier perks.
- **Flight Search & Cinema Seat Map** — Search by origin, destination, or date; sort by departure, price, duration, or destination; automatic filtering/blocking of departed flights; color-coded Economy, Business, and First Class cabin seat picker.
- **Express Checkout & Thermal Receipt Printer** — Credit Card (auto-detected Visa/Mastercard/Amex/Discover artwork + Luhn & `MM/YY` validation via `Validator`), Wallet, and Cash payments; Wallet Top-Up flow routed through `PaymentPanel`; thermal receipt printer animation followed by an animated boarding pass (`TicketView`).
- **My Bookings & Hold-to-Cancel** — View boarding passes, track flights on radar, change seats via a live cabin overlay, and cancel reservations using an interactive press-and-hold confirmation pill. Automatically locks cancellations and seat changes once a flight is in the air, landed, or inside the pre-departure cutoff.
- **Executive Admin Dashboard** — Live KPI cards, searchable Flights/Users/Bookings tables with status badges (`IN AIR`, `SCHEDULED`, `LANDED`, `CONFIRMED`, `PENDING`, `CANCELLED`), frameless **+ Add Flight** modal (International, Domestic, Charter), and guarded administrative actions.
- **9-Theme Live Switcher & Frameless Window** — Switch live between **Navy & Gold**, **First-Class Ivory**, **Cockpit Emerald**, **Burgundy Lounge**, **Nordic Sky**, **Desert Gold**, **Wizz Air**, **Venice & Merino**, and **Venice Blue** in a custom frameless window with themed titlebar controls.
- **CSV Auto-Persistence** — Automatically saves and restores `flights.csv`, `users.csv`, `bookings.csv`, and `payments.csv` in `data/` with RFC-4180 escaping and collision-safe ID counter syncing (`IdGenerator`).

---

## Module Architecture

| Module | Package(s) | Responsibilities |
|---|---|---|
| **M1 — Flights** | `airline.flights`, `airline.util` | `Flight` hierarchy (`DomesticFlight`, `InternationalFlight`, `CharterFlight`), `Airline`, `Aircraft`, `FlightManager`, `FlightComparators`, `SortUtils` |
| **M2 — Users & Passport UI** | `airline.users`, `airline.preview`, `airline.ui` | `Person` hierarchy (`RegularPassenger`, `FrequentFlyer`, `VIPPassenger`, `Admin`), `Discountable`, `UserManager`, `Validator`, `LoginPanel`, `MyBookingsPanel`, `RadarView`, `PassportCover`, `PassportOverlay` |
| **M3 — Booking & Seats** | `airline.booking`, `airline.ui` | `Seat` hierarchy (`EconomySeat`, `BusinessSeat`, `FirstClassSeat`), `SeatMap`, `Booking`, `Ticket`, `BookingManager`, `BookingPanel`, `TicketView` |
| **M4 — Payment & Storage** | `airline.payment`, `airline.storage`, `airline.exceptions`, `airline.ui` | `Payable`, `Payment` hierarchy (`CreditCardPayment`, `WalletPayment`, `CashPayment`), `PricingService`, `Invoice`, `PaymentManager`, `PaymentPanel`, `CsvUtil`, `FileStorage`, `DataSeeder`, custom exception hierarchy |
| **M5 — Integration & Admin** | `airline`, `airline.ui`, `airline.util` | `Main`, `ReservationSystem`, `MainFrame`, `Navigator`, `Screen`, `FlightsPanel`, `AdminPanel`, `BookingServiceAdapter`, `Theme`, `UiErrors`, `IdGenerator` |

---

## Project Structure

```text
Airline-Reservation-System/
├── src/
│   └── airline/
│       ├── Main.java                 # JavaFX entry point & CSV load/save lifecycle
│       ├── ReservationSystem.java    # Facade coordinating all 4 managers
│       ├── flights/                  # M1: Flight hierarchy, Aircraft, Airline, FlightManager
│       ├── users/                    # M2: Person/Passenger/Admin hierarchy, UserManager, Validator
│       ├── booking/                  # M3: Seat hierarchy, SeatMap, Booking, Ticket, BookingManager
│       ├── payment/                  # M4: Payment methods, PricingService, Invoice, PaymentManager
│       ├── storage/                  # M4: CsvUtil, FileStorage, DataSeeder
│       ├── exceptions/               # Checked AirlineException hierarchy + InvalidInputException
│       ├── util/                     # SortUtils, IdGenerator
│       ├── preview/                  # Live RadarView, PassportCover/Overlay, Stamps, world maps
│       └── ui/                       # MainFrame, Theme, Login/Flights/Booking/Payment/Bookings/Admin panels
├── test/                             # JUnit 5 test suite (192 tests across all 5 modules)
├── data/                             # Auto-generated CSV persistence files (gitignored)
├── docs/                             # Design specs & module handoff guides
└── lib/                              # JUnit 5 standalone console runner
```

---

## Demo Accounts

The login screen includes **1-click Quick Demo Sign-In** pills, or you can enter any seeded account manually:

| Role / Tier | Name | Email | Password |
|---|---|---|---|
| **Admin** | System Admin | `admin@airline.com` | `admin123` |
| **VIP (20% off)** | Eiad Salama | `eiad@airline.com` | `pass1234` |
| **Frequent Flyer (10% off)** | Omar Khaled | `omar@airline.com` | `pass1234` |
| **Regular** | Sara Hassan | `sara@airline.com` | `pass1234` |

---

## Build, Run & Test

Requires a **JDK matching your JavaFX SDK major version** (minimum Java 17; e.g., **JavaFX SDK 27** requires **JDK 25/27**, while **JavaFX SDK 21** requires **JDK 21**). Note that if your IDE defaults to JDK 21 while using JavaFX SDK 27, point your project/terminal to JDK 27 to avoid `UnsupportedClassVersionError`.

### macOS / Linux / Git Bash
```bash
JAVAFX_LIB=/path/to/javafx-sdk/lib ./run.sh        # build and launch the app
JAVAFX_LIB=/path/to/javafx-sdk/lib ./run.sh test   # compile and run the JUnit 5 test suite
```

### Windows (PowerShell)
```powershell
$javac = "C:\Users\ziads\.jdks\openjdk-27.0.1.1\bin\javac.exe"
$java  = "C:\Users\ziads\.jdks\openjdk-27.0.1.1\bin\java.exe"
$jfx   = "G:\javafx-sdk-27.0.1.1\lib"
$out   = "out\production\Airline-Reservation-System"

New-Item -ItemType Directory -Force -Path $out | Out-Null
$src = Get-ChildItem -Path "src" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName }
& $javac --module-path $jfx --add-modules javafx.controls,javafx.graphics -d $out $src

Copy-Item "src\airline\preview\resources\*" "$out\airline\preview\resources" -Recurse -Force
Copy-Item "src\airline\ui\resources\*" "$out\airline\ui\resources" -Recurse -Force

& $java --module-path $jfx --add-modules javafx.controls,javafx.graphics -cp $out airline.Main
```

### Run Tests (JUnit 5)
```powershell
$junit = "lib\junit-platform-console-standalone-1.11.4.jar"
$testOut = "out\test"
New-Item -ItemType Directory -Force -Path $testOut | Out-Null
$tests = Get-ChildItem -Path "test" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName }
& $javac --module-path $jfx --add-modules javafx.controls,javafx.graphics -cp "$out;$junit" -d $testOut $tests
& $java --module-path $jfx --add-modules javafx.controls,javafx.graphics -jar $junit execute --class-path "$out;$testOut" --scan-class-path --details=summary
```

---

## UML Class Diagram


```mermaid
classDiagram
direction TB

namespace flights_M1 {
  class Searchable {
    <<interface>>
    +matches(keyword) boolean
  }
  class Flight {
    <<abstract>>
    -String flightId
    -String origin
    -String destination
    -LocalDateTime departureTime
    -LocalDateTime arrivalTime
    -double basePrice
    -Aircraft aircraft
    -Airline airline
    +calculatePrice() double*
    +getFlightType() String*
    +displayInfo() void
    +compareTo(other) int
    +getAircraft() Aircraft
    +getAirline() Airline
  }
  class DomesticFlight
  class InternationalFlight {
    -boolean visaRequired
    -double taxes
  }
  class CharterFlight {
    -double fixedPrice
    -int minPassengers
  }
  class Airline {
    -String name
    -String code
  }
  class Aircraft {
    -String model
    -int seatCapacity
    -int seatsPerRow
  }
  class FlightManager {
    -HashMap flights
    +addFlight(f) void
    +removeFlight(id) void
    +findById(id) Flight
    +search(origin, dest, date) List
    +getAllFlights() List
    +getSorted(cmp) List
  }
  class FlightComparators {
    <<utility>>
    +byPrice() Comparator
    +byDeparture() Comparator
    +byDuration() Comparator
    +byDestination() Comparator
  }
}

namespace util_M1_M5 {
  class SortUtils {
    <<utility>>
    +sort(list) void
    +sort(list, cmp) void
  }
  class IdGenerator {
    <<utility>>
    +next(prefix, start) String
    +observe(id) void
  }
}

namespace users_M2 {
  class Person {
    <<abstract>>
    -String id
    -String name
    -String email
    -String phone
    -String passwordHash
    +getRole() String*
    +displayInfo() void
    +checkPassword(plain) boolean
  }
  class Passenger {
    -String passport
    -String nationality
    -List bookingIds
    -double walletBalance
    +addBookingId(id) void
    +getBookingIds() List
    +getWalletBalance() double
    +deposit(amount) void
    +withdraw(amount) void
  }
  class RegularPassenger
  class FrequentFlyer {
    -int miles
    +getDiscountRate() double
  }
  class VIPPassenger {
    -int extraBaggageKg
    +getDiscountRate() double
  }
  class Admin
  class Discountable {
    <<interface>>
    +getDiscountRate() double
  }
  class UserManager {
    -HashMap users
    +register(p) void
    +login(email, password) Person
    +findById(id) Passenger
    +getAllPassengers() List
    +getAllUsers() List
    +removeUser(id) void
    +restoreUser(p) void
  }
  class Validator {
    <<utility>>
    +validateEmail(email) void
    +validatePassport(passport) void
    +validateCard(number, expiry) void
  }
}

namespace storage_M2 {
  class FileStorage {
    +saveAll(rs) void
    +loadAll(rs) void
  }
  class DataSeeder {
    +seed(rs) void
  }
  class CsvUtil {
    <<utility>>
    +quote(field) String
    +writeLine(fields) String
    +parseLine(line) List
  }
}

namespace booking_M3 {
  class Seat {
    <<abstract>>
    -String seatNumber
    -boolean available
    -double priceMultiplier
    +getSeatClass() String*
    +getExtraServices() List*
    ~setAvailable(flag) void
  }
  class EconomySeat
  class BusinessSeat
  class FirstClassSeat
  class SeatMap {
    -String flightId
    -List seats
    +getAvailableSeats() List
    +getSeat(number) Seat
    +reserve(number) void
    +release(number) void
  }
  class BookingStatus {
    <<enumeration>>
    PENDING
    CONFIRMED
    CANCELLED
  }
  class Booking {
    -String bookingId
    -Passenger passenger
    -Flight flight
    -Seat seat
    -BookingStatus status
    -LocalDateTime createdAt
  }
  class Ticket {
    -String ticketId
    -Booking booking
  }
  class BookingManager {
    -HashMap bookings
    +getSeatMap(flightId) SeatMap
    +createBooking(p, f, s) Booking
    +confirmBooking(id, paymentId) Ticket
    +cancelBooking(id) void
    +changeSeat(id, newSeat) void
    +findBookingById(id) Booking
    +getBookingsByPassenger(pid) List
    +getAllBookings() List
    +getTicket(bookingId) Ticket
    +restoreBooking(b) void
  }
}

namespace payment_M4 {
  class Payable {
    <<interface>>
    +processPayment(amount) boolean
    +refund(amount) void
  }
  class Payment {
    <<abstract>>
    -String paymentId
    -String bookingId
    -double amount
    -PaymentStatus status
    -Passenger payer
    +setBookingId(id) void
    +setAmount(a) void
    +getPayer() Passenger
  }
  class CreditCardPayment {
    -String cardNumber
    -String expiry
  }
  class CashPayment
  class WalletPayment
  class PaymentStatus {
    <<enumeration>>
    PENDING
    COMPLETED
    FAILED
    REFUNDED
  }
  class PricingService {
    -double SERVICE_FEE
    +calculateFinalPrice(f, s, p) double
    +round2(value) double
  }
  class Invoice {
    -Booking booking
    -Payment payment
  }
  class PaymentManager {
    -HashMap payments
    +pay(b, method) Payment
    +refund(bookingId) void
    +getHistory(passengerId) List
    +getAllPayments() List
    +generateInvoice(b, p) Invoice
    +restorePayment(p) void
  }
}

namespace exceptions_M4 {
  class AirlineException {
    <<checked>>
  }
  class FlightNotFoundException
  class SeatNotAvailableException
  class BookingNotFoundException
  class InvalidPassengerException
  class PaymentFailedException
  class InsufficientFundsException
  class InvalidInputException {
    <<unchecked>>
  }
}

namespace app_and_ui_M5 {
  class Main {
    +main(args) void
  }
  class ReservationSystem {
    -FlightManager flightManager
    -UserManager userManager
    -BookingManager bookingManager
    -PaymentManager paymentManager
    +bookAndPay(p, flightId, seat, method) Booking
    +getFlightManager() FlightManager
    +getUserManager() UserManager
    +getBookingManager() BookingManager
    +getPaymentManager() PaymentManager
  }
  class Navigator {
    +goTo(screen) void
  }
  class Screen {
    <<enumeration>>
    LOGIN
    FLIGHT_SEARCH
    BOOKING
    PAYMENT
    MY_BOOKINGS
    ADMIN
  }
  class MainFrame
  class UiErrors {
    <<utility>>
    +run(action) void
  }
  class AdminPanel
  class RadarView
  class FlightSearchPanel
  class LoginPanel
  class MyBookingsPanel
  class BookingPanel
  class TicketView
  class PaymentPanel
}

class Comparable {
  <<interface>>
}
class RuntimeException

%% M1 flights
Flight <|-- DomesticFlight
Flight <|-- InternationalFlight
Flight <|-- CharterFlight
Flight ..|> Searchable
Flight ..|> Comparable
Flight --> Airline
Flight --> Aircraft
FlightManager o-- Flight
FlightManager ..> SortUtils
FlightManager ..> FlightComparators
FlightManager ..> FlightNotFoundException
FlightComparators ..> Flight

%% M2 users
Person <|-- Passenger
Person <|-- Admin
Passenger <|-- RegularPassenger
Passenger <|-- FrequentFlyer
Passenger <|-- VIPPassenger
FrequentFlyer ..|> Discountable
VIPPassenger ..|> Discountable
UserManager o-- Person
UserManager ..> Validator
UserManager ..> InvalidInputException
UserManager ..> InvalidPassengerException
Passenger ..> InsufficientFundsException
Validator ..> InvalidInputException

%% M2 storage
FileStorage ..> CsvUtil
FileStorage ..> IdGenerator
FileStorage ..> ReservationSystem
DataSeeder ..> IdGenerator
DataSeeder ..> ReservationSystem

%% M3 booking
Seat <|-- EconomySeat
Seat <|-- BusinessSeat
Seat <|-- FirstClassSeat
SeatMap o-- Seat
Booking --> Passenger
Booking --> Flight
Booking --> Seat
Booking --> BookingStatus
Ticket --> Booking
BookingManager o-- Booking
BookingManager o-- SeatMap
BookingManager ..> Ticket
BookingManager ..> IdGenerator
BookingManager ..> SeatNotAvailableException
BookingManager ..> BookingNotFoundException
BookingManager ..> FlightNotFoundException

%% M4 payment
Payable <|.. Payment
Payment <|-- CreditCardPayment
Payment <|-- CashPayment
Payment <|-- WalletPayment
Payment --> Passenger
Payment --> PaymentStatus
PaymentManager o-- Payment
PaymentManager ..> PricingService
PaymentManager ..> Invoice
PaymentManager ..> IdGenerator
PricingService ..> Discountable
CreditCardPayment ..> Validator
CreditCardPayment ..> PaymentFailedException
WalletPayment ..> Passenger
Invoice --> Booking
Invoice --> Payment

%% M4 exceptions
AirlineException <|-- FlightNotFoundException
AirlineException <|-- SeatNotAvailableException
AirlineException <|-- BookingNotFoundException
AirlineException <|-- InvalidPassengerException
AirlineException <|-- PaymentFailedException
PaymentFailedException <|-- InsufficientFundsException
RuntimeException <|-- InvalidInputException

%% M5 app and UI
Main ..> ReservationSystem
Main ..> MainFrame
ReservationSystem o-- FlightManager
ReservationSystem o-- UserManager
ReservationSystem o-- BookingManager
ReservationSystem o-- PaymentManager
MainFrame --> Navigator
Navigator --> Screen
MainFrame o-- FlightSearchPanel
MainFrame o-- LoginPanel
MainFrame o-- MyBookingsPanel
MainFrame o-- BookingPanel
MainFrame o-- PaymentPanel
MainFrame o-- AdminPanel
BookingPanel ..> TicketView
AdminPanel ..> RadarView
FlightSearchPanel ..> UiErrors
LoginPanel ..> UiErrors
MyBookingsPanel ..> UiErrors
BookingPanel ..> UiErrors
PaymentPanel ..> UiErrors
AdminPanel ..> UiErrors
FlightSearchPanel ..> ReservationSystem
LoginPanel ..> ReservationSystem
MyBookingsPanel ..> ReservationSystem
BookingPanel ..> ReservationSystem
PaymentPanel ..> ReservationSystem
AdminPanel ..> ReservationSystem
```
