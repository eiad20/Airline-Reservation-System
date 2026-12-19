package airline.payment;

import airline.booking.Seat;
import airline.exceptions.InvalidInputException;
import airline.flights.Flight;
import airline.users.Discountable;
import airline.users.Passenger;

public class PricingService {
    public static final double SERVICE_FEE = 25.0;

    private final double serviceFee;

    public PricingService() {
        this.serviceFee = SERVICE_FEE;
    }

    // optional constructor in case tests or future screens want a different fee
    public PricingService(double serviceFee) {
        if (Double.isNaN(serviceFee) || Double.isInfinite(serviceFee) || serviceFee < 0.0) {
            throw new InvalidInputException("Service fee cannot be negative.");
        }
        this.serviceFee = round2(serviceFee);
    }

    public double getServiceFee() {
        return serviceFee;
    }

    // shared rounding method used across payment and pricing before storing or comparing money
    public static double round2(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new InvalidInputException("Monetary value must be a valid number.");
        }
        double rounded = Math.round(value * 100.0) / 100.0;
        return rounded == 0.0 ? 0.0 : rounded;
    }

    // checks if the passenger implements Discountable otherwise returns 0
    public double getDiscountRate(Passenger passenger) {
        if (passenger == null) {
            throw new InvalidInputException("Passenger cannot be null.");
        }
        return (passenger instanceof Discountable d) ? d.getDiscountRate() : 0.0;
    }

    // flight price times seat class multiplier before taking off any passenger discount
    public double calculateSeatAdjustedFare(Flight flight, Seat seat) {
        if (flight == null) {
            throw new InvalidInputException("Flight cannot be null.");
        }
        if (seat == null) {
            throw new InvalidInputException("Seat cannot be null.");
        }
        return round2(flight.calculatePrice() * seat.getPriceMultiplier());
    }

    // calculates how much money the passenger saves so Invoice and PaymentPanel can display it
    public double calculateDiscountAmount(Flight flight, Seat seat, Passenger passenger) {
        if (flight == null) {
            throw new InvalidInputException("Flight cannot be null.");
        }
        if (seat == null) {
            throw new InvalidInputException("Seat cannot be null.");
        }
        double rate = getDiscountRate(passenger);
        return round2(flight.calculatePrice() * seat.getPriceMultiplier() * rate);
    }

    // follows the contract formula: flight price * seat multiplier * (1 - discount) + service fee
    public double calculateFinalPrice(Flight flight, Seat seat, Passenger passenger) {
        if (flight == null) {
            throw new InvalidInputException("Flight cannot be null.");
        }
        if (seat == null) {
            throw new InvalidInputException("Seat cannot be null.");
        }
        double discount = getDiscountRate(passenger);
        double total = flight.calculatePrice() * seat.getPriceMultiplier() * (1.0 - discount) + serviceFee;
        return round2(total);
    }
}
