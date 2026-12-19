package airline.booking;

import java.util.List;

/**
 * Standard Economy cabin seat with a 1.0x price multiplier.
 */
public class EconomySeat extends Seat {
    public static final String SEAT_CLASS = "ECONOMY";
    public static final double PRICE_MULTIPLIER = 1.0;

    private static final List<String> EXTRA_SERVICES = List.of(
            "Standard legroom",
            "Under-seat carry-on bag",
            "Complimentary water"
    );

    /**
     * Creates an available economy seat.
     */
    public EconomySeat(String seatNumber) {
        super(seatNumber, PRICE_MULTIPLIER);
    }

    /**
     * Full-args constructor for loading an economy seat with an explicit availability flag.
     */
    public EconomySeat(String seatNumber, boolean available) {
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
