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
    private Passenger ziad;   // wallet 1250.50, VIP

    @BeforeEach
    void setUp() throws Exception {
        rs = new ReservationSystem();
        new DataSeeder().seed(rs);
        sara = rs.getUserManager().findById("PS-2001");
        ziad = rs.getUserManager().findById("PS-2003");
    }

    @Test
    void bookAndPay_confirmsBookingAndReservesSeat() throws Exception {
        Booking b = rs.bookAndPay(ziad, "FL-1003", "10A", new WalletPayment(ziad));
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertFalse(rs.getBookingManager().getSeatMap("FL-1003").getSeat("10A").isAvailable());
        assertTrue(ziad.getWalletBalance() < 1250.50);
        assertNotNull(rs.getBookingManager().getTicket(b.getBookingId()));
        assertTrue(ziad.getBookingIds().contains(b.getBookingId()));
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
        Booking b = rs.bookAndPay(ziad, "FL-1003", "10B", new WalletPayment(ziad));
        rs.cancelBooking(b.getBookingId());
        assertEquals(1250.50, ziad.getWalletBalance(), 0.011);
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertTrue(rs.getBookingManager().getSeatMap("FL-1003").getSeat("10B").isAvailable());
    }

    @Test
    void cancelBooking_twiceIsRejected() throws Exception {
        Booking b = rs.bookAndPay(ziad, "FL-1003", "10C", new CashPayment(ziad));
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
        rs.bookAndPay(ziad, "FL-1003", "14A", new CashPayment(ziad));
        assertThrows(airline.exceptions.SeatNotAvailableException.class,
                () -> rs.bookAndPay(sara, "FL-1003", "14A", new CashPayment(sara)));
    }

    @Test
    void payingTwiceForSameBooking_isRejected() throws Exception {
        Booking b = rs.bookAndPay(ziad, "FL-1003", "15A", new CashPayment(ziad));
        assertThrows(PaymentFailedException.class,
                () -> rs.getPaymentManager().pay(b, new CashPayment(ziad)));
    }
}
