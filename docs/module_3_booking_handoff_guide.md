# Module 3 (Seats, Bookings, Tickets & Cinema Seat-Map UI) — Team Handoff Guide

This document summarizes the completed classes, signatures, business rules, persistence hooks, exception behavior, and UI components for **`airline.booking`**, **`airline.ui.BookingPanel`**, **`airline.ui.TicketView`**, and **`src/airline/ui/resources/style.css`** so Modules 1, 2, 4, and 5 can integrate directly against Shared Contract v2.1.

---

## 1. Seat Hierarchy (`airline.booking`)

### `Seat` (Abstract Base Class)
* **Fields & Getters:** `seatNumber` (`getSeatNumber()`, normalized trimmed uppercase), `available` (`isAvailable()`), `priceMultiplier` (`getPriceMultiplier()`).
* **Single Source of Truth Rule (Contract v2.1):** `void setAvailable(boolean available)` is **package-private** so only `SeatMap` can mutate seat availability via `reserve(...)` and `release(...)`.
* **Constructors:**
  * `protected Seat(String seatNumber, double priceMultiplier)` (defaults `available = true`).
  * `protected Seat(String seatNumber, boolean available, double priceMultiplier)` (full-args constructor).
* **Abstract Methods:** `public abstract String getSeatClass()` and `public abstract List<String> getExtraServices()`.
* **Common Methods:** `displayInfo()`, `toString()`, `equals(Object)` & `hashCode()` (strictly by normalized `seatNumber`).

### Concrete Seat Subclasses

| Class | `getSeatClass()` | `getPriceMultiplier()` | Creation Constructor | Full-Args Constructor | Extra Services |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `EconomySeat` | `"ECONOMY"` | `1.0` | `(String seatNumber)` | `(String seatNumber, boolean available)` | Standard legroom, under-seat carry-on bag, complimentary water |
| `BusinessSeat` | `"BUSINESS"` | `2.0` | `(String seatNumber)` | `(String seatNumber, boolean available)` | Extra legroom & wider seat, priority boarding, airport lounge access, complimentary hot meal |
| `FirstClassSeat` | `"FIRST"` | `3.5` | `(String seatNumber)` | `(String seatNumber, boolean available)` | Private suite & flat-bed seat, chauffeur airport transfer, priority check-in & boarding, First Class lounge access, gourmet multi-course dining |

---

## 2. Seat Map (`airline.booking.SeatMap`)

Owns every seat instance for a flight and enforces the **Shared Contract v2.1 Seat Creation Rule**:
1. `rows = ceil(seatCapacity / seatsPerRow)`. Seat letters run `A, B, C...` (up to `26`); last row may be partial.
2. If `rows < 3`, all seats are `EconomySeat`. Otherwise:
   * `firstRows = max(1, rows / 10)` (`FirstClassSeat`, rows `1..firstRows`)
   * `businessRows = max(1, (rows * 2) / 10)` (`BusinessSeat`, next `businessRows` rows)
   * Remaining rows are `EconomySeat`.
3. Example verified by unit test: `180` seats, `6` per row = `30` rows → rows `1–3` First, `4–9` Business, `10–30` Economy.

| Method | Behavior & Exceptions |
| :--- | :--- |
| `SeatMap(String flightId, Aircraft aircraft)` | Builds the cabin layout from `aircraft`. Throws `InvalidInputException` on blank ID, null aircraft, or non-positive/over-26 layout dimensions. |
| `SeatMap(String flightId, List<Seat> seats)` | Full-args constructor for custom seat layouts or testing. |
| `List<Seat> getAllSeats()` | Returns a defensive copy of all seats in cabin order (both available and occupied) for UI rendering. |
| `List<Seat> getAvailableSeats()` | Returns a defensive copy of only unreserved seats. Never returns `null`. |
| `Seat getSeat(String seatNumber) throws SeatNotAvailableException` | Case-insensitive lookup. Throws `SeatNotAvailableException` if blank or unknown. |
| `void reserve(String seatNumber) throws SeatNotAvailableException` | Marks seat unavailable via package-private `setAvailable(false)`. Throws `SeatNotAvailableException` if unknown or already occupied. |
| `void release(String seatNumber)` | Marks seat available via package-private `setAvailable(true)`. Ignores null/blank/unknown seat numbers safely. |
| `getFlightId()`, `getSeatsPerRow()`, `getRowCount()`, `getTotalCount()`, `getAvailableCount()` | Layout and occupancy getters. |

---

## 3. Booking, Status & Ticket (`airline.booking`)

### `BookingStatus` (Enum)
`PENDING`, `CONFIRMED`, `CANCELLED`

### `Booking`
* **Constructors:**
  * `Booking(String bookingId, Passenger passenger, Flight flight, Seat seat, BookingStatus status, LocalDateTime createdAt)` (6-arg contract constructor).
  * `Booking(String bookingId, Passenger passenger, Flight flight, Seat seat, BookingStatus status, LocalDateTime createdAt, String paymentId)` (7-arg overload with optional `paymentId`).
* **Getters:** `getBookingId()`, `getPassenger()`, `getFlight()`, `getSeat()`, `getStatus()`, `getCreatedAt()`, `getPaymentId()`.
* **Package-Private Mutators (owned by `BookingManager`):** `setSeat(Seat)`, `setStatus(BookingStatus)`, `setPaymentId(String)`.
* **Identity & Output:** `displayInfo()`, `toString()`, `equals(Object)` & `hashCode()` (strictly by `bookingId`).

### `Ticket`
* **Constructor:** `Ticket(String ticketId, Booking booking)`.
* **Deterministic ID Rule (Contract v2.1):** Tickets are **never persisted**. `Ticket.deriveTicketId(bookingId)` adds offset `+2000` to the numeric part of `BK-XXXX` (`BK-4001` → `TK-6001`, `BK-4042` → `TK-6042`). Non-numeric IDs fall back deterministically to `"TK-" + normalized`.
* **Getters:** `getTicketId()`, `getBooking()`.
* **Identity & Output:** `displayInfo()`, `toString()`, `equals(Object)` & `hashCode()` (strictly by `ticketId`).

---

## 4. Booking Management & Cutoff Policy (`airline.booking.BookingManager`)

Backed by `HashMap<String, Booking>` and `HashMap<String, SeatMap>`. Uses `IdGenerator.next("BK", 4001)` for new bookings. Never returns `null`.

### Constructors
* `BookingManager(FlightManager flightManager)` — Uses `DEFAULT_MODIFICATION_CUTOFF = Duration.ofHours(2)` and `LocalDateTime::now`.
* `BookingManager(FlightManager flightManager, Duration modificationCutoff)` — Custom pre-departure lead time.
* `BookingManager(FlightManager flightManager, Duration modificationCutoff, Supplier<LocalDateTime> clock)` — Custom cutoff and injectable clock for deterministic unit testing.

### Pre-Departure Modification / Cancellation Cutoff Rule
A passenger **cannot cancel a confirmed booking or change seats** when:
* the flight has already **arrived** (`now >= arrivalTime`),
* the flight has already **departed / passenger is on the plane** (`now >= departureTime`), or
* the current time is within the **pre-departure cutoff margin** (`now >= departureTime - modificationCutoff`, default **2 hours**).

Violations throw `InvalidInputException` with a clear user-facing message (caught centrally by `UiErrors.run(...)` and `MyBookingsPanel`). Unpaid `PENDING` reservations remain cancellable so checkout rollback (`ReservationSystem.abandonCheckout` / failed payment) can always release held seats.

### Key Methods

| Method | Behavior & Exceptions |
| :--- | :--- |
| `SeatMap getSeatMap(String flightId) throws FlightNotFoundException` | Builds and caches the flight's `SeatMap` on first call; reuses it thereafter. |
| `Booking createBooking(Passenger p, Flight f, Seat s) throws SeatNotAvailableException` | Resolves the canonical seat from `SeatMap`, reserves it, generates `BK-XXXX` via `IdGenerator.next("BK", 4001)`, stores as `PENDING`, and calls `p.addBookingId(bookingId)`. |
| `Ticket confirmBooking(String bookingId, String paymentId) throws BookingNotFoundException` | Marks `PENDING` booking `CONFIRMED`, records `paymentId`, and returns deterministic `Ticket`. Throws if missing, cancelled, or already confirmed. |
| `void cancelBooking(String bookingId) throws BookingNotFoundException` | Rejects double-cancel (`BookingNotFoundException`). Enforces pre-departure cutoff for `CONFIRMED` bookings (`InvalidInputException`). Releases the seat and marks `CANCELLED`. |
| `void changeSeat(String bookingId, String newSeatNumber) throws BookingNotFoundException, SeatNotAvailableException` | Rejects cancelled bookings (`BookingNotFoundException`) and cutoff violations (`InvalidInputException`). Reserves the **new seat first** before releasing the old seat so a failed move never loses the passenger's seat. |
| `Booking findBookingById(String id) throws BookingNotFoundException` | Case-insensitive lookup; never returns `null`. |
| `List<Booking> getBookingsByPassenger(String passengerId)` | Case-insensitive filter returning a defensive copy (empty list if none/blank). |
| `List<Booking> getAllBookings()` | Returns a defensive copy for `FileStorage.saveAll`. |
| `Ticket getTicket(String bookingId) throws BookingNotFoundException` | Deterministically rebuilds `Ticket` for `CONFIRMED` bookings; throws `BookingNotFoundException` otherwise. |
| `void restoreBooking(Booking b)` | Persistence hook (no cutoff/validation checks). Stores booking and reserves its seat on the `SeatMap` **only if `CONFIRMED`**. |
| `boolean canModifyOrCancel(Booking b)` | Helper returning `true` only when active and strictly before `departureTime - modificationCutoff`. |
| `String getModificationRestriction(Booking b, String action)` | Returns user-facing restriction text or `null` if permitted. |
| `Duration getModificationCutoff()` | Returns configured cutoff duration (default 2 hours). |

---

## 5. Module 3 UI Components & Shared Stylesheet

Matches the navy (`#0B1626` / `#0F2347`), ivory (`#FDFBF7`), and gold (`#D4AF37`) theme used across `LoginPanel`, `MyBookingsPanel`, and `PaymentPanel`.

### `src/airline/ui/resources/style.css`
* Preserves shared base styling for tables, tabs, lists, and pickers (aligned with `origin/module5`).
* Defines cinema-seat styles where **available seats are darker** and **unavailable seats are lighter**:
  * First Class available: deep burgundy/gold rim (`#4C1A24` / `#D4AF37`)
  * Business available: deep teal-navy (`#0F3B4C` / `#4A8DA6`)
  * Economy available: deep navy (`#152B4A` / `#3E5C82`)
  * Unavailable / occupied: pale soft gray (`#DCE3EC` / `#EEF2F6` / `#CBD5E1`)
  * Selected: gold highlight (`#D4AF37` / `#B89320` with `#0F2347` border)

### `airline.ui.BookingPanel`
* **Constructors:** `BookingPanel(BookingManager)` and `BookingPanel(BookingManager, PricingService)`.
* **Key Methods:**
  * `setBookingContext(Flight flight, Passenger passenger)` — Loads flight/passenger and rebuilds the cinema cabin map.
  * `refreshSeatMap()` — Refreshes seats and live availability count via `UiErrors.run(...)`.
  * `getSelectedSeat()` — Returns the selected available `Seat` (or `null`).
  * `setOnProceedToPayment(Consumer<Booking> handler)` — Invoked with the new `PENDING` booking after clicking **Reserve & Proceed to Payment**.
  * `setOnBack(Runnable handler)` — Shows and wires the header `← Back` button.
  * `public static StackPane createCinemaSeatNode(Seat seat, boolean selected)` — Reusable cinema armchair node (curved backrest, base cushion, armrests) with hover lift and select pop animations.

### `airline.ui.TicketView`
* Official `airline.ui` animated navy-and-gold boarding pass (slide-in, gold header shimmer, confirmed ink seal pop, perforated stub tear-off, deterministic barcode, flip-to-back, `Esc`/backdrop/`✕` close).
* **Overloads:**
  * `show(Ticket ticket)` / `show(Ticket ticket, PricingService pricingService)`
  * `show(String ticketId, String bookingId, String passengerName, String flightId, String route, String departureText, String seatNumber, String seatClass, double price)` (compatible with `origin/module5`'s `MainFrame`).

---

## 6. Integration Notes for Other Modules
* **Module 2 (`FileStorage` / `DataSeeder`):** Load bookings in step 3 of `loadAll` by resolving the seat via `bookingManager.getSeatMap(flightId).getSeat(seatNumber)`, converting leftover `PENDING` rows to `CANCELLED`, calling `bookingManager.restoreBooking(b)`, and calling `IdGenerator.observe(b.getBookingId())`. `/data` and `/storage` were intentionally left empty in this branch.
* **Module 4 (`PricingService`, `PaymentManager`, `PaymentPanel`):** All calls to `Seat.getPriceMultiplier()`, `Seat.getSeatNumber()`, `Seat.getSeatClass()`, and `Booking` getters match Module 4's existing tests with zero modifications.
* **Module 5 (`ReservationSystem`, `MainFrame`, `Navigator`):** Compatible with `BookingManager(FlightManager)`, `BookingServiceAdapter`, `BookingStampSource`, `TicketView.show(...)`, and `style.css`.

---

## 7. Verification Status
* **Unit Tests:** 163 / 163 JUnit 5 tests passing across `test/airline/booking/`, `test/airline/exceptions/`, `test/airline/flights/`, `test/airline/payment/`, `test/airline/ui/`, `test/airline/users/`, and `test/airline/util/` (including 13 new Module 3 tests in `SeatHierarchyTest`, `SeatMapTest`, `BookingAndTicketTest`, and `BookingManagerTest`).
* **Local Stubs:** Compile-only M5 stubs (`IdGenerator`, `UiErrors`) live in `stubs/` (gitignored) so only Module 3 files are added to this branch.
