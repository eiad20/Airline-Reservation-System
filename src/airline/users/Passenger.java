package airline.users;

import airline.exceptions.InsufficientFundsException;
import airline.exceptions.InvalidInputException;
import java.util.ArrayList;
import java.util.List;

public abstract class Passenger extends Person {
    private final String passport;
    private final String nationality;
    private final List<String> bookingIds;
    private double walletBalance;

    public Passenger(String id, String name, String email, String phone, String pass, String passport, String nationality) {
        this(id, name, email, phone, pass, passport, nationality, 0.0);
    }

    public Passenger(String id, String name, String email, String phone, String pass, String passport, String nationality, double walletBalance) {
        super(id, name, email, phone, pass);
        this.passport = passport;
        this.nationality = nationality;
        this.bookingIds = new ArrayList<>();
        this.walletBalance = round2(walletBalance);
    }
    protected static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public void addBookingId(String bookingId) {
        if (bookingId != null && !bookingIds.contains(bookingId)) {
            bookingIds.add(bookingId);
        }
    }

    public List<String> getBookingIds() {
        return new ArrayList<>(bookingIds);
    }

    public String getPassport() {
        return passport;
    }

    public String getNationality() {
        return nationality;
    }

    public double getWalletBalance() {
        return walletBalance;
    }

    public void deposit(double amount) {
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be positive");
        }
        walletBalance = round2(walletBalance + amount);
    }

    public void withdraw(double amount) throws InsufficientFundsException {
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be positive");
        }
        double roundedBalance = round2(walletBalance);
        double roundedAmount = round2(amount);
        if (roundedAmount > roundedBalance) {
            throw new InsufficientFundsException(roundedBalance, roundedAmount);
        }
        walletBalance = round2(roundedBalance - roundedAmount);
    }
}