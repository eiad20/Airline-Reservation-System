# Module 2 & Exceptions — Team Handoff Documentation

This document summarizes the completed classes, managers, and contracts for **`airline.exceptions`** (shared across all modules) and **`airline.users`** (Module 2 models, validation, and user management) so Modules 1, 3, 4, and 5 can compile and integrate immediately.

---

## 1. Exceptions Package (`airline.exceptions`)

All 8 exception files are implemented. Managers throw these exceptions directly, and UI panels catch them centrally via `UiErrors.run(...)`.

| Exception Class | Superclass | Checked / Unchecked | Available Constructors | Extra Getters |
| :--- | :--- | :--- | :--- | :--- |
| `AirlineException` | `Exception` | Checked | `(String message)` | — |
| `FlightNotFoundException` | `AirlineException` | Checked | `(String flightId)`<br>`(String flightId, String message)` | `getFlightId()` |
| `SeatNotAvailableException` | `AirlineException` | Checked | `(String seatNumber)`<br>`(String seatNumber, String message)` | `getSeatNumber()` |
| `BookingNotFoundException` | `AirlineException` | Checked | `(String bookingId)`<br>`(String bookingId, String message)` | `getBookingId()` |
| `InvalidPassengerException` | `AirlineException` | Checked | `(String passengerId)`<br>`(String passengerId, String message)` | `getPassengerId()` |
| `PaymentFailedException` | `AirlineException` | Checked | `(String message)` | — |
| `InsufficientFundsException` | `PaymentFailedException` | Checked | `(String message)`<br>`(double balance, double amount)` | `getBalance()`, `getAmount()` |
| `InvalidInputException` | `RuntimeException` | Unchecked | `(String message)` | — |

### Integration Notes for Other Modules
* **Module 3 (`BookingManager` / `SeatMap`):** Use `new SeatNotAvailableException(seatNumber)` for both reserved seats and unknown seat numbers, and `new BookingNotFoundException(bookingId)` for missing bookings or non-`CONFIRMED` ticket lookups.
* **Module 4 (`CreditCardPayment`):** Catch `InvalidInputException` from `Validator.validateCard(...)` and rethrow `new PaymentFailedException(e.getMessage())`.

---

## 2. User Models & Interfaces (`airline.users`)

### `Discountable` (Interface)
```java
package airline.users;

public interface Discountable {
    double getDiscountRate(); // Returns a rate between 0.0 and 1.0
}
```
* **Discount Rates (for Module 4 `PricingService`):**
  * `RegularPassenger`: Does **not** implement `Discountable` (`0.0` discount).
  * `FrequentFlyer`: Implements `Discountable` $\rightarrow$ **`0.10`** (10% discount).
  * `VIPPassenger`: Implements `Discountable` $\rightarrow$ **`0.20`** (20% discount).

---

### `Person` (Abstract Base Class)
* **Fields & Getters:** `id`, `name`, `email`, `phone`, `passwordHash` (stored as a 64-character SHA-256 hex string).
* **Key Methods:**
  * `public abstract String getRole()`
  * `public static String hashPassword(String plainPassword)` — Hashes plain-text passwords using SHA-256 before passing into constructors.
  * `public boolean checkPassword(String plainPassword)` — Hashes `plainPassword` and compares it against `passwordHash`.
  * `public void displayInfo()` — Prints formatted user details to the console.
  * `equals(Object)` & `hashCode()` — Based strictly on `id`.

---

### `Passenger` (Abstract, extends `Person`)
* **Additional Fields & Getters:** `passport` (`String`), `nationality` (`String`), `bookingIds` (`List<String>`), `walletBalance` (`double`).
* **Constructors:**
  * `Passenger(String id, String name, String email, String phone, String passHash, String passport, String nationality)` (defaults `walletBalance` to `0.0`).
  * `Passenger(String id, String name, String email, String phone, String passHash, String passport, String nationality, double walletBalance)` (for `DataSeeder` and `FileStorage`).
* **Contract Methods for M3 & M4:**
  * `void addBookingId(String bookingId)` — Adds ID if non-null and not already present (called by `BookingManager.createBooking` and `FileStorage.loadAll`).
  * `List<String> getBookingIds()` — Returns a defensive copy (`new ArrayList<>(bookingIds)`).
  * `double getWalletBalance()`
  * `void deposit(double amount)` — Throws `InvalidInputException` if `amount <= 0`. Used by `WalletPayment.refund(...)`.
  * `void withdraw(double amount) throws InsufficientFundsException` — Rounds both balance and amount to 2 decimal places before comparing. Throws `InvalidInputException` if `amount <= 0` and `InsufficientFundsException` if funds are too low. Used by `WalletPayment.processPayment(...)`.

---

### Concrete Subclasses & Role Discriminators

| Class | Superclass / Interfaces | `getRole()` Return Value | Extra Fields & Methods |
| :--- | :--- | :--- | :--- |
| `RegularPassenger` | `Passenger` | `"REGULAR"` | Standard passenger (no extra fields). |
| `FrequentFlyer` | `Passenger`, `Discountable` | `"FREQUENT"` | `int miles` (`getMiles()`, `addMiles(int)`), `getDiscountRate()` $\rightarrow$ `0.10`. |
| `VIPPassenger` | `Passenger`, `Discountable` | `"VIP"` | `int extraBaggagekg` (`getExtraBaggage()`, `setExtraBaggage(int)`), `getDiscountRate()` $\rightarrow$ `0.20`. |
| `Admin` | `Person` | `"ADMIN"` | System administrator (no passenger wallet/passport fields). |

---

## 3. Validation Utility (`airline.users.Validator`)

All validation methods are `public static void` and throw `InvalidInputException` with user-facing messages on failure:

* `Validator.validateNonBlank(String value, String fieldName)`
* `Validator.validateEmail(String email)` — Validates standard `user@domain.tld` format.
* `Validator.validatePassport(String passport)` — Validates 6–9 alphanumeric characters.
* `Validator.validatePhone(String phone)` — Validates 10–15 digits (optional leading `+`).
* `Validator.validatePassword(String rawPassword)` — Enforces minimum 6 characters (call **before** `Person.hashPassword(...)`).
* `Validator.validateCard(String number, String expiry)` — Strips spaces/dashes, enforces 13–19 digits, verifies **Luhn checksum**, and checks `MM/yy` expiry against `YearMonth.now()`.
  * *Testing Note for M4 & M5:* Because Luhn checksum validation is active, use Luhn-valid test card numbers (such as `4242424242424242` or `5555555555554444`) when testing `CreditCardPayment`.

---

## 4. User Management (`airline.users.UserManager`)

`UserManager` is implemented and unit-tested, backed by a `Map<String, Person>` keyed by normalized uppercase user IDs (`id.trim().toUpperCase()`).

| Method | Behavior & Exceptions |
| :--- | :--- |
| `void register(Person person)` | Validates non-null user, unique ID, unique case-insensitive email, and all `Validator` rules (`email`, `phone`, `name`, plus `passport` and `nationality` for `Passenger` subtypes). Throws `InvalidInputException` on failure. |
| `Person login(String email, String rawPassword)` | Validates non-blank inputs, matches email case-insensitively (`trim()`), and verifies password via `p.checkPassword(rawPassword)`. Throws `InvalidInputException("Invalid email or password")` if not found or invalid. |
| `Person findById(String id)` | Validates non-blank ID and returns the matching `Person`. **Throws `InvalidInputException("User not found")` if no match exists** (does not return `null`). |
| `void restoreUser(Person person)` | Inserts `person` directly into storage without running `Validator` (for `FileStorage.loadAll`). Throws `InvalidInputException` if `person == null`. |
| `void removeUser(String id)` | Validates non-blank ID and removes the user. Throws `InvalidInputException("User not found")` if the ID does not exist. |
| `List<Person> getAllUsers()` | Returns a defensive `List<Person>` copy of all registered users. |
| `List<Passenger> getAllPassengers()` | Returns a `List<Passenger>` filtered to `Passenger` subtypes only (excludes `Admin`). |

---

## 5. Next Steps for Module 2
1. Coordinate with **Module 1** on `Flight` subclass constructors (`DomesticFlight`, `InternationalFlight`, `CharterFlight`) and implement `DataSeeder` so all modules have seeded test data.
2. Implement `CsvUtil` and `FileStorage` (`saveAll` / `loadAll`), wiring `UserManager.restoreUser(...)` for user persistence.