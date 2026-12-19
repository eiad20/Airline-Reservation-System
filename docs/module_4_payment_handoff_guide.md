# Module 4 (Payments, Pricing, Exceptions & Checkout UI) — Team Handoff Guide

This document summarizes the completed classes, signatures, persistence hooks, exception behavior, and UI callbacks for **`airline.payment`**, **`airline.exceptions`**, and **`airline.ui.PaymentPanel`** so Modules 2, 3, and 5 can integrate directly against Shared Contract v2.1.

---

## 1. Payment Hierarchy & Interfaces (`airline.payment`)

### `Payable` (Interface)
```java
package airline.payment;

import airline.exceptions.PaymentFailedException;

public interface Payable {
    boolean processPayment(double amount) throws PaymentFailedException;
    void refund(double amount) throws PaymentFailedException;
}
```

### `PaymentStatus` (Enum)
`PENDING`, `COMPLETED`, `FAILED`, `REFUNDED`

### `CardNetwork` (Enum — Additive M4 Helper)
`VISA`, `MASTERCARD`, `AMEX`, `DISCOVER`, `UNKNOWN`
* `CardNetwork.detect(String cardNumber)` identifies the card network using standard IIN/BIN prefixes (`4...` Visa, `51–55` / `2221–2720` Mastercard, `34`/`37` Amex, `6011`/`65`/`644–649` Discover).
* `getDisplayName()` returns `"Visa"`, `"Mastercard"`, `"American Express"`, `"Discover"`, or `"Sky Card"`.

---

### `Payment` (Abstract, implements `Payable`)
* **Fields & Getters:** `paymentId` (`getPaymentId()`), `bookingId` (`getBookingId()`), `amount` (`getAmount()`), `status` (`getStatus()`), `payer` (`getPayer()`).
* **ID Generation:** New payments automatically generate IDs via `IdGenerator.next("PM", 5001)`.
* **Setters (used by `PaymentManager`):** `setBookingId(String)`, `setAmount(double)` (rounded via `PricingService.round2`).
* **Abstract Discriminator:** `public abstract String getPaymentType()` (`"CARD"`, `"CASH"`, `"WALLET"`).
* **Common Methods:** `displayInfo()`, `toString()`, `equals(Object)` & `hashCode()` (strictly by `paymentId`).

### Concrete Subclasses & Persistence Constructors

| Class | `getPaymentType()` | Creation Constructor | Full-Args Constructor (for `FileStorage.loadAll`) | Extra Getters & Behavior |
| :--- | :--- | :--- | :--- | :--- |
| `CreditCardPayment` | `"CARD"` | `(Passenger payer, String cardNumber, String expiry)` | `(String paymentId, String bookingId, double amount, PaymentStatus status, Passenger payer, String cardNumber, String expiry)` | `getCardNumber()`, `getExpiry()`, `getMaskedCardNumber()`, `getCardNetwork()`. Calls M2's `Validator.validateCard(cardNumber, expiry)` inside `processPayment(...)`, catches `InvalidInputException`, marks `FAILED`, and rethrows `PaymentFailedException` with the same message and cause. Full-args constructor skips live expiry checks so historical payments restore cleanly. |
| `CashPayment` | `"CASH"` | `(Passenger payer)` | `(String paymentId, String bookingId, double amount, PaymentStatus status, Passenger payer)` | No balance field. Marks `COMPLETED` on pay and `REFUNDED` on refund. |
| `WalletPayment` | `"WALLET"` | `(Passenger payer)` | `(String paymentId, String bookingId, double amount, PaymentStatus status, Passenger payer)` | No balance field of its own. `processPayment(amount)` calls `payer.withdraw(amount)` (propagating `InsufficientFundsException` on low balance with status `FAILED`). `refund(amount)` calls `payer.deposit(amount)` and marks `REFUNDED`. |

---

## 2. Pricing & Invoicing (`PricingService`, `Invoice`)

### `PricingService`
* **Constant:** `public static final double SERVICE_FEE = 25.0;`
* **Constructors:** `PricingService()` (defaults to `SERVICE_FEE`) and `PricingService(double serviceFee)`.
* **Key Methods:**
  * `public static double round2(double value)` — Shared 2-decimal rounding utility (rejects `NaN`/`Infinity`, normalizes `-0.0` to `0.0`).
  * `public double calculateFinalPrice(Flight flight, Seat seat, Passenger passenger)` — Exact Shared Contract v2.1 formula:
    ```
    round2(flight.calculatePrice() * seat.getPriceMultiplier() * (1 - discount) + serviceFee)
    ```
    where `discount = (passenger instanceof Discountable d) ? d.getDiscountRate() : 0.0`.
  * Breakdown helpers for invoices and UI: `getServiceFee()`, `getDiscountRate(Passenger)`, `calculateSeatAdjustedFare(Flight, Seat)`, `calculateDiscountAmount(Flight, Seat, Passenger)`.

### `Invoice`
* **Constructors:**
  * `Invoice(Booking booking, Payment payment)`
  * `Invoice(Booking booking, Payment payment, PricingService pricingService)`
  * `Invoice(Booking booking, Payment payment, PricingService pricingService, LocalDateTime issuedAt)`
* **Fields & Getters:** `getBooking()`, `getPayment()`, `getIssuedAt()`, `getBaseFlightPrice()`, `getSeatMultiplier()`, `getSubtotalBeforeDiscount()`, `getDiscountRate()`, `getDiscountAmount()`, `getServiceFee()`, `getTotalAmount()`.
* **Formatting:** `formatReceipt()` returns a multi-line receipt with masked card number and detected card network; `displayInfo()` prints it; `toString()` returns a one-line summary.

---

## 3. Payment Management (`airline.payment.PaymentManager`)

Backed by `HashMap<String, Payment>` keyed by normalized uppercase `paymentId`, paired with a `PricingService` instance (`new PaymentManager()` or `new PaymentManager(PricingService)`). Never returns `null`.

| Method | Behavior & Exceptions |
| :--- | :--- |
| `Payment pay(Booking b, Payment method) throws PaymentFailedException` | Validates inputs, blocks paying an already-`COMPLETED` booking twice, computes amount via `PricingService`, sets `bookingId` and `amount`, calls `method.processPayment(amount)`, stores in the map only on success (so failed attempts allow retries), and returns the `Payment`. |
| `void refund(String bookingId) throws PaymentFailedException` | Locates the `COMPLETED` payment for `bookingId` and calls `payment.refund(payment.getAmount())`. Throws `PaymentFailedException` if no payment exists or if it was already refunded. |
| `List<Payment> getHistory(String passengerId)` | Returns a defensive `List<Payment>` for that passenger (case-insensitive; returns an empty list if none/blank). |
| `List<Payment> getAllPayments()` | Returns a defensive `List<Payment>` copy for `FileStorage.saveAll`. |
| `Payment findByBookingId(String bookingId) throws PaymentFailedException` | Returns the payment associated with `bookingId` or throws `PaymentFailedException`. |
| `Invoice generateInvoice(Booking b, Payment p)` | Validates `b` and `p` match and returns a full `Invoice`. |
| `void restorePayment(Payment p)` | Inserts directly into storage without processing or modifying wallet balances (for `FileStorage.loadAll`). |

---

## 4. Exceptions Package (`airline.exceptions`)

All 8 exception classes match Shared Contract v2.1:
* Added backwards-compatible `(String message, Throwable cause)` overloads to `AirlineException` and `PaymentFailedException` so `CreditCardPayment` preserves `InvalidInputException` as `getCause()` while keeping the exact same `getMessage()`.
* Added cross-module exception test suite in `test/airline/exceptions/ExceptionHierarchyAndContractTest.java` verifying the checked/unchecked split and exception contracts across Modules 1–4.

---

## 5. Checkout UI (`airline.ui.PaymentPanel`)

JavaFX `StackPane` matching the navy (`#0B1626`/`#0F2347`), ivory (`#FDFBF7`), and gold (`#D4AF37`) styling from `LoginPanel`, `MyBookingsPanel`, and `TicketView`.

* **Constructors:** `PaymentPanel(PaymentManager paymentManager)` and `PaymentPanel(PaymentManager paymentManager, Booking booking)`.
* **Integration Methods & Callbacks:**
  * `setBooking(Booking booking)` — Loads booking details, recalculates fare breakdown, updates wallet coverage, and moves the flight-stage tracker plane.
  * `selectMethod(String methodType)` — Switches between `PaymentPanel.METHOD_CARD`, `METHOD_WALLET`, and `PaymentPanel.METHOD_CASH`.
  * `setOnPaymentSuccess(Consumer<Invoice> handler)` — Invoked after payment succeeds and invoice is generated (wire here to confirm booking / navigate to ticket view).
  * `setOnWalletChanged(Runnable handler)` — Invoked after a `WalletPayment` deducts funds so other panels (e.g., Passport/MyBookings) can refresh wallet displays.
  * `setOnBack(Runnable handler)` — Shows and wires the header `← Back` button.
* **Error Handling:** All manager calls run inside `UiErrors.run(...)` per Shared Contract v2.1.
* **UI Features & Animations:**
  * 4-stage flight progress tracker (`Boarding` → `Method` → `Clearing` → `Cleared`) with a gliding radar plane puck and turbulence abort on declined payment.
  * Pure auto-detection of Visa, Mastercard, American Express, and Discover from typed card numbers with distinct full-card themes, 3D card flip, animated NFC waves, and tap-to-pay ripple.
  * Wallet Vault card with animated coverage bar, rotating gold safe dial, chip transfer stream, and live balance roll-down.
  * Cash Cashier Voucher with 3D-spinning Mario-style gold coin, clickable `?` coin block, and coin fountain celebration.
  * Full-screen aerobatic victory airplane loop with smoke contrails leading into the animated Invoice receipt modal (`PAID` ink stamp + deterministic barcode + `Esc` to close).
  * Demo shortcut: `Ctrl+Shift+T` cycles through 4 Luhn-valid demo cards (Visa, Mastercard, Amex, Discover).

---

## 6. Integration Notes for Other Modules

* **Module 2 (`FileStorage` / `DataSeeder`):**
  * Save via `paymentManager.getAllPayments()`; persist `getPaymentType()` (`CARD`, `CASH`, `WALLET`) plus `cardNumber` and `expiry` for `CARD` rows.
  * Load in step 4 of `loadAll` using each concrete class's full-args constructor, call `paymentManager.restorePayment(p)`, and call `IdGenerator.observe(p.getPaymentId())`.
* **Module 3 (`airline.booking`):**
  * Module 4 calls `Seat.getPriceMultiplier()`, `Seat.getSeatNumber()`, `Seat.getSeatClass()`, and `Booking.getBookingId()`, `Booking.getPassenger()`, `Booking.getFlight()`, `Booking.getSeat()`.
* **Module 5 (`ReservationSystem`, `MainFrame`, `Navigator`):**
  * `ReservationSystem.bookAndPay(...)` calls `paymentManager.pay(booking, method)`; on `PaymentFailedException` (including `InsufficientFundsException`), roll back with `bookingManager.cancelBooking(...)` and rethrow.
  * `IdGenerator` and `UiErrors` signatures match `origin/module5` directly.

---

## 7. Verification Status

* **Unit Tests:** 150/150 JUnit 5 tests passing across `test/airline/exceptions/`, `test/airline/payment/`, `test/airline/ui/`, `test/airline/flights/`, and `test/airline/users/`.
* **Local Stubs:** Compile-only M3/M5 stubs live in `stubs/` (listed in `.gitignore` and excluded from Git) so only Module 4 files are committed to this branch.
