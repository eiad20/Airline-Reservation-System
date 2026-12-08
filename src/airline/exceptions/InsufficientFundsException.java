package airline.exceptions;

public class InsufficientFundsException extends PaymentFailedException {
    private final double balance;
    private final double amount;

    public InsufficientFundsException(String message) {
        super(message);
        this.balance = 0.0;
        this.amount = 0.0;
    }

    public InsufficientFundsException(double balance, double amount) {
        super(String.format("Insufficient wallet balance (Available: $%.2f, Required: $%.2f)", balance, amount));
        this.balance = balance;
        this.amount = amount;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalance() {
        return balance;
    }
}