package airline;

import airline.booking.Booking;
import airline.booking.BookingManager;
import airline.booking.BookingStatus;
import airline.booking.Seat;
import airline.exceptions.AirlineException;
import airline.exceptions.BookingNotFoundException;
import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.flights.Flight;
import airline.flights.FlightManager;
import airline.payment.Payment;
import airline.payment.PaymentManager;
import airline.payment.PaymentStatus;
import airline.payment.WalletPayment;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.UserManager;

// The UI talks to this class only. The four managers are created here once.
public class ReservationSystem {

    private final FlightManager flightManager;
    private final UserManager userManager;
    private final BookingManager bookingManager;
    private final PaymentManager paymentManager;

    public ReservationSystem() {
        this.flightManager = new FlightManager();
        this.userManager = new UserManager();
        this.bookingManager = new BookingManager(flightManager);
        this.paymentManager = new PaymentManager();
    }

    public FlightManager getFlightManager() { return flightManager; }
    public UserManager getUserManager() { return userManager; }
    public BookingManager getBookingManager() { return bookingManager; }
    public PaymentManager getPaymentManager() { return paymentManager; }

    // Book, pay, confirm. If payment or confirmation fails the booking is cancelled
    // (and refunded if it was already paid) and the exception is rethrown.
    public Booking bookAndPay(Passenger p, String flightId, String seatNumber, Payment method)
            throws AirlineException {
        Booking booking = holdSeat(p, flightId, seatNumber);
        Payment paid = null;
        try {
            paid = paymentManager.pay(booking, method);
            bookingManager.confirmBooking(booking.getBookingId(), paid.getPaymentId());
            awardMilesIfEligible(booking);
            return booking;
        } catch (AirlineException | RuntimeException e) {
            rollback(booking, paid, e);
            throw e;
        }
    }

    // First half of checkout: creates a PENDING booking and holds the seat.
    public Booking holdSeat(Passenger p, String flightId, String seatNumber) throws AirlineException {
        Flight flight = flightManager.findById(flightId);
        Seat seat = bookingManager.getSeatMap(flightId).getSeat(seatNumber);
        return bookingManager.createBooking(p, flight, seat);
    }

    // Second half: PaymentPanel already paid, so just confirm the booking.
    public void confirmPaid(Booking booking, Payment payment) throws AirlineException {
        try {
            bookingManager.confirmBooking(booking.getBookingId(), payment.getPaymentId());
            awardMilesIfEligible(booking);
        } catch (AirlineException | RuntimeException e) {
            rollback(booking, payment, e);
            throw e;
        }
    }

    private void awardMilesIfEligible(Booking booking) {
        if (booking != null && booking.getPassenger() instanceof FrequentFlyer ff && booking.getFlight() != null) {
            ff.addMiles(earnedMilesFor(booking.getFlight()));
        }
    }

    private void reverseMilesIfEligible(Booking booking) {
        if (booking != null && booking.getPassenger() instanceof FrequentFlyer ff && booking.getFlight() != null) {
            ff.deductMiles(earnedMilesFor(booking.getFlight()));
        }
    }

    private static int earnedMilesFor(Flight flight) {
        return Math.max(100, (int) Math.round(flight.calculatePrice()));
    }

    // The user left the payment screen without paying, so free the seat.
    public void abandonCheckout(Booking booking) {
        if (booking == null) return;
        try {
            if (booking.getStatus() == BookingStatus.PENDING) {
                bookingManager.cancelBooking(booking.getBookingId());
            }
        } catch (BookingNotFoundException ignored) {
            // already gone, nothing to free
        }
    }

    // Cancels a booking. A confirmed, paid booking is refunded only after verifying
    // the flight has not departed and is outside the pre-departure modification cutoff.
    public void cancelBooking(String bookingId) throws AirlineException {
        Booking b = bookingManager.findBookingById(bookingId);
        if (b.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingNotFoundException(bookingId, "Booking " + bookingId + " is already cancelled.");
        }
        boolean wasConfirmed = b.getStatus() == BookingStatus.CONFIRMED;
        if (wasConfirmed) {
            String restriction = bookingManager.getModificationRestriction(b, "cancel");
            if (restriction != null) {
                throw new InvalidInputException(restriction);
            }
            try {
                Payment p = paymentManager.findByBookingId(bookingId);
                if (p.getStatus() == PaymentStatus.COMPLETED) {
                    paymentManager.refund(bookingId);
                    // WalletPayment.refund already credits the wallet; credit Card/Cash refunds to wallet too
                    if (!(p instanceof WalletPayment) && p.getAmount() > 0.0) {
                        b.getPassenger().deposit(p.getAmount());
                    }
                }
            } catch (PaymentFailedException noPayment) {
                // no payment found, nothing to refund
            }
        }
        bookingManager.cancelBooking(bookingId);
        if (wasConfirmed) {
            reverseMilesIfEligible(b);
        }
    }

    /**
     * Removes a flight only if it is not currently in the air and no bookings (including cancelled ones)
     * reference it, preventing broken foreign keys on CSV reload.
     */
    public void removeFlight(String flightId) throws AirlineException {
        Flight flight = flightManager.findById(flightId);
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        if (!now.isBefore(flight.getDepartureTime()) && now.isBefore(flight.getArrivalTime())) {
            throw new InvalidInputException(
                    "Cannot remove flight " + flight.getFlightId() + ": the flight is currently in the air.");
        }
        for (Booking b : bookingManager.getAllBookings()) {
            if (b.getFlight() != null && flight.getFlightId().equalsIgnoreCase(b.getFlight().getFlightId())) {
                throw new InvalidInputException(
                        "Cannot remove flight " + flight.getFlightId()
                                + ": bookings exist for this flight.");
            }
        }
        flightManager.removeFlight(flight.getFlightId());
    }

    /**
     * Removes a passenger only if no bookings (including cancelled ones) reference them,
     * preventing broken foreign keys on CSV reload.
     */
    public void removePassenger(String passengerId) throws AirlineException {
        Passenger passenger = userManager.findById(passengerId);
        for (Booking b : bookingManager.getAllBookings()) {
            if (b.getPassenger() != null && passenger.getId().equalsIgnoreCase(b.getPassenger().getId())) {
                throw new InvalidInputException(
                        "Cannot remove passenger " + passenger.getName()
                                + ": bookings exist for this passenger.");
            }
        }
        userManager.removeUser(passenger.getId());
    }

    private void rollback(Booking booking, Payment paid, Exception cause) {
        if (paid != null && paid.getStatus() == PaymentStatus.COMPLETED) {
            try {
                paymentManager.refund(booking.getBookingId());
            } catch (PaymentFailedException | RuntimeException refundFailure) {
                cause.addSuppressed(refundFailure);
            }
        }
        try {
            bookingManager.cancelBooking(booking.getBookingId());
        } catch (AirlineException | RuntimeException cancelFailure) {
            cause.addSuppressed(cancelFailure);
        }
    }
}
