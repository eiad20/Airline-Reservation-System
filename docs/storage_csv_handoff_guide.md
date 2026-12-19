# Storage & CSV Persistence (`airline.storage`) — Team Handoff Guide

This document summarizes the completed CSV storage module (**`CsvUtil`**, **`FileStorage`**, and **`DataSeeder`** in `airline.storage`) built to satisfy Shared Contract v2.1 and Airline Reservation Plan v3, including exact CSV schemas and how this module integrates with Modules 1, 2, 3, 4, and 5.

---

## 1. Classes Overview (`airline.storage`)

### `CsvUtil` (Utility Class)
Handles RFC 4180 CSV quoting, escaping, and parsing so commas, double quotes, or line breaks inside user/airline names never corrupt saved files.
* `public static String quote(String field)` — Returns `""` for `null`; wraps fields containing `,`, `"`, `\n`, or `\r` in double quotes and escapes inner `"` as `""`.
* `public static String writeLine(List<String> fields)` / `writeLine(String... fields)` — Joins quoted fields with `,`.
* `public static List<String> parseLine(String line)` — Stateful parser handling quoted commas, escaped `""`, empty/trailing columns, and `\r` line endings; throws `InvalidInputException` on malformed quotes or `null`.

### `FileStorage`
Persists and restores the full application state across four UTF-8 CSV files (`flights.csv`, `users.csv`, `bookings.csv`, `payments.csv`) routed strictly through `CsvUtil`.
* **Constructors:**
  * `FileStorage()` — Defaults to `Path.of("data")` (used by `Main.java`).
  * `FileStorage(Path dataDir)` / `FileStorage(String dataDir)` — Custom directory support (used by unit tests and `PersistenceRoundTripTest`).
  * `Path getDataDir()` — Returns the configured storage directory.
* **`saveAll(ReservationSystem rs)`** — Creates `dataDir` if needed and writes all four CSV files with header rows.
* **`loadAll(ReservationSystem rs)`** — Restores state in strict dependency order:
  1. **Flights** (`flights.csv`)
  2. **Users** (`users.csv`)
  3. **Bookings** (`bookings.csv`)
  4. **Payments** (`payments.csv`)
* **Missing / Corrupt File Handling:**
  * If `dataDir` or any individual CSV file does not exist, `loadAll` returns cleanly without crashing and without creating missing directories.
  * Corrupt rows (wrong column count, malformed CSV quotes, invalid numbers/dates/enums, or broken foreign-key IDs) raise a clear `InvalidInputException` naming the file and line number so `Main` or `UiErrors` can recover cleanly.

### `DataSeeder`
* `public void seed(ReservationSystem rs)` — Populates a fresh `ReservationSystem` with realistic sample data using fixed IDs and registers every ID with `IdGenerator.observe(...)`:
  * **Airlines & Aircraft:** EgyptAir (`MS`), Emirates (`EK`), British Airways (`BA`), Nile Executive Charter (`NX`); Airbus A320 (`180` seats, `6`/row), Boeing 787-9 (`240` seats, `9`/row), Boeing 777-300ER (`300` seats, `10`/row), Gulfstream G650 (`18` seats, `2`/row).
  * **Flights (`FL-1001`–`FL-1006`):** Covers all three concrete flight types (`DomesticFlight`, `InternationalFlight`, `CharterFlight`).
  * **Users (`PS-2001`–`PS-2003`, `AD-3001`):** Covers all three passenger tiers + an Admin account with SHA-256 password hashes:
    * `PS-2001` — Sara Hassan (`RegularPassenger`, `sara@airline.com`, `pass1234`, wallet `$250.00`)
    * `PS-2002` — Omar Khaled (`FrequentFlyer`, `omar@airline.com`, `pass1234`, wallet `$600.00`, `12,000` miles)
    * `PS-2003` — Ziad Salama (`VIPPassenger`, `ziad@airline.com`, `pass1234`, wallet `$1250.50`, `30` kg extra baggage)
    * `AD-3001` — System Admin (`Admin`, `admin@airline.com`, `admin123`)

---

## 2. CSV File Schemas

| File | Discriminator | Columns (Header Order) |
| :--- | :--- | :--- |
| `flights.csv` | `type` (`DOMESTIC`, `INTERNATIONAL`, `CHARTER`) | `type,flightId,origin,destination,departureTime,arrivalTime,basePrice,aircraftModel,seatCapacity,seatsPerRow,airlineName,airlineCode,visaRequired,taxes,fixedPrice,minPassengers` |
| `users.csv` | `role` (`REGULAR`, `FREQUENT`, `VIP`, `ADMIN`) | `role,id,name,email,phone,passwordHash,passport,nationality,walletBalance,miles,extraBaggageKg` |
| `bookings.csv` | `status` (`CONFIRMED`, `CANCELLED`; `PENDING` loads as `CANCELLED`) | `bookingId,passengerId,flightId,seatNumber,status,createdAt` |
| `payments.csv` | `type` (`CARD`, `CASH`, `WALLET`) | `type,paymentId,bookingId,amount,status,payerId,cardNumber,expiry` |

---

## 3. Integration Between `airline.storage` (`CsvUtil`, `FileStorage`, `DataSeeder`) and Other Modules

Every cross-module interaction uses only public Shared Contract v2.1 constructors, getters, and manager APIs (never calling `register`, `createBooking`, or `pay` during `loadAll`):

### Integration with Module 1 (`airline.flights`)
* **Saving:** Calls `rs.getFlightManager().getAllFlights()` and serializes `getFlightType()` (normalized uppercase `DOMESTIC` / `INTERNATIONAL` / `CHARTER`), schedule (`LocalDateTime` ISO-8601), `Aircraft` (`model`, `seatCapacity`, `seatsPerRow`), `Airline` (`name`, `code`), and subclass fields (`InternationalFlight`: `isVisaRequired()`, `getTaxes()`; `CharterFlight`: `getFixedPrice()`, `getMinPassengers()`). All text fields pass through `CsvUtil.writeLine(...)` so commas/quotes in airline or model names are preserved.
* **Loading:** Rebuilds each concrete `Flight` subclass via its full-args constructor, replaces any matching ID cleanly if reloading, inserts via `flightManager.addFlight(flight)`, and calls `IdGenerator.observe(flight.getFlightId())`.
* **Seeding:** `DataSeeder` constructs sample `DomesticFlight`, `InternationalFlight`, and `CharterFlight` instances and registers them via `flightManager.addFlight(...)`.

### Integration with Module 2 (`airline.users`)
* **Saving:** Calls `rs.getUserManager().getAllUsers()` so **both `Passenger` subclasses and `Admin` accounts** are saved, including `passwordHash` (never plain text), `walletBalance` (rounded via `PricingService.round2`), `FrequentFlyer.getMiles()`, and `VIPPassenger.getExtraBaggage()`. User names with commas or quotes (e.g., `Ali, "Sara" Hassan`) are safely escaped by `CsvUtil`.
* **Loading:** Rebuilds `RegularPassenger`, `FrequentFlyer`, `VIPPassenger`, and `Admin` via their full-args constructors, restores them via `userManager.restoreUser(user)` (bypassing registration validation and duplicate errors), and calls `IdGenerator.observe(user.getId())`. During booking load, links bookings back via `passenger.addBookingId(bookingId)` (deduplicated).
* **Seeding:** `DataSeeder` hashes passwords with `Person.hashPassword(...)` and registers all sample users via `userManager.register(...)` so seeded accounts satisfy all `Validator` rules.

### Integration with Module 3 (`airline.booking`)
* **Saving:** Calls `rs.getBookingManager().getAllBookings()` and saves booking IDs, references (`passengerId`, `flightId`, `seatNumber`), `BookingStatus`, and `createdAt`. Seat availability and `Ticket` objects are intentionally **not** persisted.
* **Loading:**
  * Fetches the exact `Seat` object from `bookingManager.getSeatMap(flightId).getSeat(seatNumber)` so the restored `Booking` and the flight's `SeatMap` share the **same `Seat` instance**.
  * Converts any booking saved as `PENDING` into `CANCELLED` (enforcing the Contract v2.1 rule that pending checkouts never survive a restart).
  * Calls `bookingManager.restoreBooking(booking)` so only `CONFIRMED` bookings reserve their seat on the `SeatMap`, and `bookingManager.getTicket(bookingId)` rebuilds tickets deterministically on demand.
  * Calls `IdGenerator.observe(bookingId)`.

### Integration with Module 4 (`airline.payment` & `airline.exceptions`)
* **Saving:** Calls `rs.getPaymentManager().getAllPayments()`, saves `getPaymentType()` (`CARD`, `CASH`, `WALLET`), rounds amounts through `PricingService.round2(...)`, and persists `cardNumber` and `expiry` for `CreditCardPayment`.
* **Loading:** Looks up the paying `Passenger` via `userManager.findById(payerId)`, rebuilds `CreditCardPayment`, `CashPayment`, or `WalletPayment` using their full-args constructors (which skip live card expiry validation), calls `paymentManager.restorePayment(payment)` (without processing or altering wallet balances), and calls `IdGenerator.observe(paymentId)`.
* **Exceptions:** All malformed CSV or I/O failures throw `InvalidInputException` from `airline.exceptions` so `Main` and `UiErrors.run(...)` catch them cleanly.

### Integration with Module 5 (`ReservationSystem`, `Main`, `IdGenerator`)
* **Facade wiring:** `FileStorage.saveAll(rs)`, `FileStorage.loadAll(rs)`, and `DataSeeder.seed(rs)` operate solely through `ReservationSystem`'s four manager getters (`getFlightManager`, `getUserManager`, `getBookingManager`, `getPaymentManager`).
* **Startup / Shutdown lifecycle (`Main.java`):** `FileStorage()` defaults to `data/`, matching `Main`'s check for `data/flights.csv`, loading on startup or falling back to `new DataSeeder().seed(rs)` on first launch / corrupt files, and saving on exit.
* **ID Continuity:** Every loaded and seeded entity ID is passed to `IdGenerator.observe(id)` so newly generated `FL-`, `PS-`, `AD-`, `BK-`, and `PM-` IDs continue cleanly above the highest loaded ID after restart.
* **Alignment with M5 tests:** `FileStorage(Path)` and `DataSeeder`'s fixed IDs/credentials/wallets match the expectations of `origin/module5`'s `ReservationSystemTest` and `PersistenceRoundTripTest`.

---

## 4. Verification Status

* **Unit Tests:** 161/161 JUnit 5 tests passing across `test/airline/storage/` (`CsvUtilTest`, `FileStorageTest`, `DataSeederTest`), `test/airline/payment/`, `test/airline/exceptions/`, `test/airline/ui/`, `test/airline/flights/`, and `test/airline/users/`.
* **Note:** Full cross-module `PersistenceRoundTripTest` is left to Module 5's integration branch once Modules 3 and 5 merge; local compile-only M3/M5 stubs stay in gitignored `stubs/`.
