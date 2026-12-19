package airline.booking;

import java.util.List;

/**
 * First Class cabin seat with a 3.5x price multiplier and luxury amenities.
 */
public class FirstClassSeat extends Seat {
    public static final String SEAT_CLASS = "FIRST";
    public static final double PRICE_MULTIPLIER = 3.5;

    private static final List<String> EXTRA_SERVICES = List.of(
            "Private suite & flat-bed seat",
            "Chauffeur airport transfer",
            "Priority check-in & boarding",
            "First Class lounge access",
            "Gourmet multi-course dining"
    );

    /**
     * Creates an available first class seat.
     */
    public FirstClassSeat(String seatNumber) {
        super(seatNumber, PRICE_MULTIPLIER);
    }

    /**
     * Full-args constructor for loading a first class seat with an explicit availability flag.
     */
    public FirstClassSeat(String seatNumber, boolean available) {
        super(seatNumber, available, PRICE_MULTIPLIER);
    }

    @Override
    public String getSeatClass() {
        return SEAT_CLASS;
    }

    @Override
    public List<String> getExtraServices() {
        return EXTRA_SERVICES;
    }
}
