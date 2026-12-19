# Airline Reservation System

## Run

Needs Java 17+ and the JavaFX SDK.

```
PATH_TO_FX=/path/to/javafx-sdk/lib ./run.sh        # build and start the app
PATH_TO_FX=/path/to/javafx-sdk/lib ./run.sh test   # build and run the tests
```

Or with Maven: `mvn javafx:run` and `mvn test`.

Sample logins (from the seeder): `admin@airline.com` / `admin123`, `ziad@airline.com` / `pass1234`.
Data is saved to `data/` when the window closes and loaded on the next start.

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
