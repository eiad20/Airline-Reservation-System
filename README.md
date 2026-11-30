# Airline Reservation System

## UML Class Diagram

Colors: M1 blue (flights), M2 green (users and storage), M3 orange (booking), M4 purple (payment and exceptions), M5 yellow (app shell), grey (JDK).

```mermaid
classDiagram
direction TB

class Comparable~T~ {
  <<interface>>
  +compareTo(T other) int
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
   +calculatePrice()* double
   +getFlightType()* String
   +displayInfo() void
   +compareTo(Flight other) int
   +matches(String keyword) boolean
   +getDuration() Duration
   +getAircraft() Aircraft
   +getAirline() Airline
 }
 class DomesticFlight {
   -double domesticFee
   +calculatePrice() double
   +getFlightType() String
 }
 class InternationalFlight {
   -boolean visaRequired
   -double taxRate
   +calculatePrice() double
   +getFlightType() String
 }
 class CharterFlight {
   -double fixedPrice
   -int minPassengers
   +calculatePrice() double
   +getFlightType() String
 }
 class Airline {
   -String name
   -String code
   +addFlight(Flight f) void
   +removeFlight(String flightId) void
 }
 class Aircraft {
   -String model
   -int seatCapacity
   -int seatsPerRow
   +getSeatCapacity() int
   +getSeatsPerRow() int
 }
 class Searchable {
   <<interface>>
   +matches(String keyword) boolean
 }
 class FlightManager {
   +addFlight(Flight f) void
   +removeFlight(String id) void
   +findById(String id) Flight
   +search(String o, String d, LocalDate dt) List~Flight~
   +getAllFlights() List~Flight~
   +getSorted(Comparator~Flight~ c) List~Flight~
 }
 class FlightComparators {
   +byPrice()$ Comparator~Flight~
   +byDeparture()$ Comparator~Flight~
     +byDuration()$ Comparator~Flight~
    +byDestination()$ Comparator~Flight~
   }
   class SortUtils {
     +sort(List~T~ list)$ void
     +sort(List~T~ list, Comparator~T~ cmp)$ void
   }
   class FlightSearchPanel

 class Person {
   <<abstract>>
   -String id
   -String name
   -String email
   -String phone
   -String password
   +getRole()* String
   +displayInfo() void
 }
 class Passenger {
   -String passportNumber
   -String nationality
   -List~String~ bookingIds
   -double walletBalance
   +addBookingId(String id) void
   +getBookingIds() List~String~
   +getWalletBalance() double
   +deposit(double amt) void
   +withdraw(double amt) void
 }
 class RegularPassenger {
   +getRole() String
 }
 class FrequentFlyer {
   -int miles
   +addMiles(int m) void
   +redeemMiles(int m) boolean
   +getDiscountRate() double
   +getRole() String
 }
 class VIPPassenger {
   -int extraBaggageKg
   +getDiscountRate() double
   +getRole() String
 }
 class Admin {
   +getRole() String
 }
 class Discountable {
   <<interface>>
   +getDiscountRate() double
 }
 class UserManager {
   +register(Person p) void
   +login(String email, String pw) Person
   +findById(String id) Passenger
   +getAllPassengers() List~Passenger~
   +removeUser(String id) void
   +restoreUser(Person p) void
 }
 class Validator {
   +validateEmail(String e)$ void
   +validatePassport(String p)$ void
   +validateCard(String no, String exp)$ void
 }
    class FileStorage {
     +saveAll(ReservationSystem rs) void
     +loadAll(ReservationSystem rs) void
   }
   class DataSeeder {
     +seed(ReservationSystem rs) void
   }
   class LoginPanel
   class MyBookingsPanel

 class Seat {
   <<abstract>>
   -String seatNumber
   -boolean available
   -double priceMultiplier
   +getSeatClass()* String
   +getExtraServices()* String
 }
 class EconomySeat {
   +getSeatClass() String
   +getExtraServices() String
 }
 class BusinessSeat {
   +getSeatClass() String
   +getExtraServices() String
 }
 class FirstClassSeat {
   +getSeatClass() String
   +getExtraServices() String
 }
 class SeatMap {
   -String flightId
   +getAvailableSeats() List~Seat~
   +getSeat(String seatNumber) Seat
   +reserve(String seatNumber) void
   +release(String seatNumber) void
 }
 class BookingStatus {
   <<enumeration>>
   PENDING
   CONFIRMED
   CANCELLED
 }
 class Booking {
   -String bookingId
   -BookingStatus status
   -LocalDateTime bookingDate
   -String paymentId
 }
 class Ticket {
   -String ticketId
   +displayTicket() void
 }
 class BookingManager {
   +getSeatMap(String flightId) SeatMap
   +createBooking(Passenger p, Flight f, Seat s) Booking
   +confirmBooking(String bId, String payId) Ticket
   +cancelBooking(String bId) void
   +changeSeat(String bId, String seatNo) void
   +findBookingById(String id) Booking
   +getBookingsByPassenger(String pid) List~Booking~
   +getAllBookings() List~Booking~
   +restoreBooking(Booking b) void
 }
 class BookingPanel
    class TicketView

 class Payable {
   <<interface>>
   +processPayment(double amount) boolean
   +refund(double amount) void
 }
 class Payment {
   <<abstract>>
   -String paymentId
   -String bookingId
   -Passenger payer
   -double amount
   -LocalDateTime date
   -PaymentStatus status
   +setBookingId(String id) void
   +setAmount(double a) void
   +getPayer() Passenger
 }
 class CreditCardPayment {
   -String cardNumber
   -String expiry
   +processPayment(double amount) boolean
   +refund(double amount) void
 }
 class CashPayment {
   +processPayment(double amount) boolean
   +refund(double amount) void
 }
 class WalletPayment {
   +processPayment(double amount) boolean
   +refund(double amount) void
 }
 class PricingService {
   +calculateFinalPrice(Flight f, Seat s, Passenger p) double
   +round2(double v)$ double
 }
 class Invoice {
   -String invoiceId
   +print() void
 }
 class PaymentManager {
   +pay(Booking b, Payment method) Payment
   +refund(String bookingId) void
   +getHistory(String pid) List~Payment~
   +getAllPayments() List~Payment~
   +generateInvoice(Booking b, Payment p) Invoice
   +restorePayment(Payment p) void
 }
 class PaymentPanel

 class AirlineException {
   <<checked>>
 }
 class FlightNotFoundException {
   <<checked>>
 }
 class SeatNotAvailableException {
   <<checked>>
 }
 class BookingNotFoundException {
   <<checked>>
 }
    class InvalidPassengerException {
     <<checked>>
   }
   class PaymentFailedException {
     <<checked>>
   }
   class InsufficientFundsException {
     <<checked>>
   }
   class InvalidInputException {
     <<unchecked>>
   }

 class Main {
   +main(String[] args)$ void
 }
 class ReservationSystem {
   -FlightManager flightManager
   -UserManager userManager
   -BookingManager bookingManager
   -PaymentManager paymentManager
   -PricingService pricingService
   +bookAndPay(Passenger p, String fid, String seat, Payment m) Booking
 }
 class Navigator {
   +goTo(Screen s) void
 }
 class MainFrame
 class AdminPanel
 class RadarView

%% ---------- M1 relationships ----------
Comparable <|.. Flight
Searchable <|.. Flight
Flight <|-- DomesticFlight
Flight <|-- InternationalFlight
Flight <|-- CharterFlight
Airline "1" o-- "*" Flight : operates
Airline "1" o-- "*" Aircraft : owns
Flight "*" --> "1" Aircraft : flown by
FlightManager "1" o-- "*" Flight : manages
FlightManager ..> SortUtils : uses
FlightManager ..> FlightComparators : uses
FlightComparators ..> Flight
SortUtils ..> Comparable : T extends
FlightSearchPanel ..> FlightManager

%% ---------- M2 relationships ----------
Person <|-- Passenger
Person <|-- Admin
Passenger <|-- RegularPassenger
Passenger <|-- FrequentFlyer
Passenger <|-- VIPPassenger
Discountable <|.. FrequentFlyer
Discountable <|.. VIPPassenger
UserManager "1" o-- "*" Person : manages
UserManager ..> Validator : uses
FileStorage ..> ReservationSystem
DataSeeder ..> ReservationSystem
LoginPanel ..> UserManager
MyBookingsPanel ..> BookingManager

%% ---------- M3 relationships ----------
Seat <|-- EconomySeat
Seat <|-- BusinessSeat
Seat <|-- FirstClassSeat
SeatMap "1" *-- "*" Seat : contains
SeatMap "1" --> "1" Flight : belongs to
SeatMap ..> Aircraft : built from
Booking "*" --> "1" Passenger
Booking "*" --> "1" Flight
Booking "*" --> "1" Seat
Booking --> BookingStatus
Ticket "1" --> "1" Booking : issued for
BookingManager "1" o-- "*" Booking
BookingManager "1" o-- "*" SeatMap
BookingManager ..> Ticket : creates
BookingManager ..> Passenger : addBookingId
BookingPanel ..> BookingManager
TicketView ..> Ticket

%% ---------- M4 relationships ----------
Payable <|.. Payment
Payment <|-- CreditCardPayment
Payment <|-- CashPayment
Payment <|-- WalletPayment
Payment "*" --> "1" Passenger : payer
WalletPayment ..> Passenger : withdraw / deposit
PaymentManager "1" o-- "*" Payment
PaymentManager ..> PricingService : uses
PaymentManager ..> Invoice : generates
Invoice --> Booking
Invoice --> Payment
Payment ..> Booking : pays for
PricingService ..> Flight
PricingService ..> Seat
PricingService ..> Discountable
PaymentPanel ..> ReservationSystem

AirlineException <|-- FlightNotFoundException
AirlineException <|-- SeatNotAvailableException
AirlineException <|-- BookingNotFoundException
AirlineException <|-- InvalidPassengerException
AirlineException <|-- PaymentFailedException
PaymentFailedException <|-- InsufficientFundsException

%% ---------- M5 relationships ----------
Main ..> ReservationSystem
Main ..> MainFrame
ReservationSystem *-- FlightManager
ReservationSystem *-- UserManager
ReservationSystem *-- BookingManager
ReservationSystem *-- PaymentManager
ReservationSystem *-- PricingService
MainFrame --> ReservationSystem
MainFrame --> Navigator
Navigator o-- LoginPanel
Navigator o-- FlightSearchPanel
Navigator o-- BookingPanel
Navigator o-- PaymentPanel
Navigator o-- MyBookingsPanel
Navigator o-- AdminPanel
MainFrame *-- RadarView

%% ---------- Module colors ----------
classDef m1 fill:#dbeafe,stroke:#1d4ed8,stroke-width:2px,color:#000
classDef m2 fill:#dcfce7,stroke:#15803d,stroke-width:2px,color:#000
classDef m3 fill:#ffedd5,stroke:#c2410c,stroke-width:2px,color:#000
classDef m4 fill:#f3e8ff,stroke:#7e22ce,stroke-width:2px,color:#000
classDef m5 fill:#fef9c3,stroke:#a16207,stroke-width:2px,color:#000
classDef jdk fill:#e5e7eb,stroke:#6b7280,stroke-dasharray:4,color:#000
cssClass "Flight,DomesticFlight,InternationalFlight,CharterFlight,Airline,Aircraft,Searchable,FlightManager,FlightComparators,SortUtils,FlightSearchPanel" m1
cssClass "Person,Passenger,RegularPassenger,FrequentFlyer,VIPPassenger,Admin,Discountable,UserManager,Validator,FileStorage,DataSeeder,LoginPanel,MyBookingsPanel" m2
cssClass "Seat,EconomySeat,BusinessSeat,FirstClassSeat,SeatMap,BookingStatus,Booking,Ticket,BookingManager,BookingPanel,TicketView" m3
cssClass "Payable,Payment,CreditCardPayment,CashPayment,WalletPayment,PricingService,Invoice,PaymentManager,PaymentPanel,AirlineException,FlightNotFoundException,SeatNotAvailableException,BookingNotFoundException,InvalidPassengerException,PaymentFailedException,InsufficientFundsException,InvalidInputException" m4
cssClass "Main,ReservationSystem,Navigator,MainFrame,AdminPanel,RadarView" m5
cssClass "Comparable" jdk
```
