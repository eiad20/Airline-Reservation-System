package airline;

import static org.junit.jupiter.api.Assertions.*;

import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.exceptions.InsufficientFundsException;
import airline.exceptions.PaymentFailedException;
import airline.payment.CashPayment;
import airline.payment.WalletPayment;
import airline.storage.DataSeeder;
import airline.users.Passenger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReservationSystemTest {

    private ReservationSystem rs;
    private Passenger sara;   // wallet 250
    private Passenger eiad;   // wallet 1250.50, VIP

    @BeforeEach
    void setUp() throws Exception {
        rs = new ReservationSystem();
        new DataSeeder().seed(rs);
        sara = rs.getUserManager().findById("PS-2001");
        eiad = rs.getUserManager().findById("PS-2003");
    }

    @Test
    void bookAndPay_confirmsBookingAndReservesSeat() throws Exception {
        Booking b = rs.bookAndPay(eiad, "FL-1003", "10A", new WalletPayment(eiad));
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertFalse(rs.getBookingManager().getSeatMap("FL-1003").getSeat("10A").isAvailable());
        assertTrue(eiad.getWalletBalance() < 1250.50);
        assertNotNull(rs.getBookingManager().getTicket(b.getBookingId()));
        assertTrue(eiad.getBookingIds().contains(b.getBookingId()));
    }

    @Test
    void bookAndPay_failedPaymentRollsBackAndFreesSeat() throws Exception {
        assertThrows(InsufficientFundsException.class,
                () -> rs.bookAndPay(sara, "FL-1003", "1A", new WalletPayment(sara)));   // First class > $250
        assertTrue(rs.getBookingManager().getSeatMap("FL-1003").getSeat("1A").isAvailable());
        assertEquals(250.0, sara.getWalletBalance(), 0.001);
        Booking only = rs.getBookingManager().getBookingsByPassenger("PS-2001").get(0);
        assertEquals(BookingStatus.CANCELLED, only.getStatus());
    }

    @Test
    void cancelBooking_refundsConfirmedWalletPayment() throws Exception {
        Booking b = rs.bookAndPay(eiad, "FL-1003", "10B", new WalletPayment(eiad));
        rs.cancelBooking(b.getBookingId());
        assertEquals(1250.50, eiad.getWalletBalance(), 0.011);
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertTrue(rs.getBookingManager().getSeatMap("FL-1003").getSeat("10B").isAvailable());
    }

    @Test
    void cancelBooking_twiceIsRejected() throws Exception {
        Booking b = rs.bookAndPay(eiad, "FL-1003", "10C", new CashPayment(eiad));
        rs.cancelBooking(b.getBookingId());
        assertThrows(Exception.class, () -> rs.cancelBooking(b.getBookingId()));
    }

    @Test
    void holdSeat_thenAbandon_releasesSeat() throws Exception {
        Booking b = rs.holdSeat(sara, "FL-1003", "12D");
        assertFalse(rs.getBookingManager().getSeatMap("FL-1003").getSeat("12D").isAvailable());
        rs.abandonCheckout(b);
        assertTrue(rs.getBookingManager().getSeatMap("FL-1003").getSeat("12D").isAvailable());
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
    }

    @Test
    void doubleBookingSameSeat_isRejected() throws Exception {
        rs.bookAndPay(eiad, "FL-1003", "14A", new CashPayment(eiad));
        assertThrows(airline.exceptions.SeatNotAvailableException.class,
                () -> rs.bookAndPay(sara, "FL-1003", "14A", new CashPayment(sara)));
    }

    @Test
    void payingTwiceForSameBooking_isRejected() throws Exception {
        Booking b = rs.bookAndPay(eiad, "FL-1003", "15A", new CashPayment(eiad));
        assertThrows(PaymentFailedException.class,
                () -> rs.getPaymentManager().pay(b, new CashPayment(eiad)));
    }

    @Test
    void cancelBooking_refundsCashPaymentToWallet_andReversesFrequentFlyerMiles() throws Exception {
        double before = sara.getWalletBalance();
        Booking b = rs.bookAndPay(sara, "FL-1003", "16A", new CashPayment(sara));
        double paidAmount = rs.getPaymentManager().findByBookingId(b.getBookingId()).getAmount();
        rs.cancelBooking(b.getBookingId());
        assertEquals(before + paidAmount, sara.getWalletBalance(), 0.01);

        airline.users.FrequentFlyer omar = (airline.users.FrequentFlyer) rs.getUserManager().findById("PS-2002");
        int milesBefore = omar.getMiles();
        Booking omarBooking = rs.bookAndPay(omar, "FL-1003", "16B", new CashPayment(omar));
        assertTrue(omar.getMiles() > milesBefore);
        rs.cancelBooking(omarBooking.getBookingId());
        assertEquals(milesBefore, omar.getMiles());
    }

    @Test
    void removeFlightAndPassenger_blocksWhenAnyBookingExistsIncludingCancelled() throws Exception {
        Booking b = rs.holdSeat(sara, "FL-1003", "17A");
        rs.cancelBooking(b.getBookingId());

        assertThrows(airline.exceptions.InvalidInputException.class, () -> rs.removeFlight("FL-1003"));
        assertThrows(airline.exceptions.InvalidInputException.class, () -> rs.removePassenger(sara.getId()));

        // Unbooked flight and unbooked passenger can still be removed cleanly
        assertDoesNotThrow(() -> rs.removeFlight("FL-1005"));
        assertDoesNotThrow(() -> rs.removePassenger("PS-2002"));
    }
}
