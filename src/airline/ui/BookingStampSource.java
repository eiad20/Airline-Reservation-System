package airline.ui;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.flights.Flight;
import airline.preview.Airport;
import airline.preview.AirportTable;
import airline.preview.StampRecord;
import airline.preview.StampSource;
import airline.users.Passenger;
import java.util.ArrayList;
import java.util.List;

// Passport stamps come from the passenger's confirmed bookings.
public class BookingStampSource implements StampSource {

    private final ReservationSystem rs;

    public BookingStampSource(ReservationSystem rs) { this.rs = rs; }

    @Override
    public List<StampRecord> stampsFor(Passenger passenger) {
        List<StampRecord> out = new ArrayList<>();
        if (passenger == null) return out;
        for (Booking b : rs.getBookingManager().getBookingsByPassenger(passenger.getId())) {
            if (b.getStatus() != BookingStatus.CONFIRMED) continue;
            Flight f = b.getFlight();
            Airport dest = AirportTable.resolve(f.getDestination());
            out.add(new StampRecord(
                    b.getBookingId(), f.getFlightId(), f.getOrigin(), f.getDestination(),
                    dest != null ? dest.getCountry() : f.getDestination(),
                    dest != null ? dest.getCountryCode() : "",
                    f.getDepartureTime()));
        }
        return out;
    }
}
