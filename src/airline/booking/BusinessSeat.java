package airline.booking;

import java.util.List;

/**
 * Business cabin seat with a 2.0x price multiplier and premium perks.
 */
public class BusinessSeat extends Seat {
    public static final String SEAT_CLASS = "BUSINESS";
    public static final double PRICE_MULTIPLIER = 2.0;

    private static final List<String> EXTRA_SERVICES = List.of(
            "Extra legroom & wider seat",
            "Priority boarding",
            "Airport lounge access",
            "Complimentary hot meal"
    );

    /**
     * Creates an available business seat.
     */
    public BusinessSeat(String seatNumber) {
        super(seatNumber, PRICE_MULTIPLIER);
    }

    /**
     * Full-args constructor for loading a business seat with an explicit availability flag.
     */
    public BusinessSeat(String seatNumber, boolean available) {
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
