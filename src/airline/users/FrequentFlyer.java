package airline.users;

import airline.exceptions.InvalidInputException;

public class FrequentFlyer extends Passenger implements Discountable{
    private int miles;
    public FrequentFlyer(String id, String name, String email, String phone, String pass, String passport, String nationality, double walletBalance, int miles) {
        super(id, name, email, phone, pass,passport,nationality,walletBalance);
        this.miles = miles;
    }
    public FrequentFlyer(String id, String name, String email, String phone, String pass, String passport, String nationality) {
        this(id, name, email, phone, pass, passport, nationality, 0.0,0);
    }
    public void addMiles(int amount){
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be positive");
        }
        miles += amount;
    }

    public void deductMiles(int amount) {
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be positive");
        }
        miles = Math.max(0, miles - amount);
    }

    public int getMiles() {
        return miles;
    }

    @Override
    public String getRole(){
        return "FREQUENT";
    }

    @Override
    public double getDiscountRate() {
        return 0.1;
    }
}
