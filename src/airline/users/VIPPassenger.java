package airline.users;

public class VIPPassenger extends Passenger implements Discountable{
    private int extraBaggagekg;
    public VIPPassenger(String id, String name, String email, String phone, String pass, String passport, String nationality, double walletBalance, int kg) {
        super(id, name, email, phone, pass,passport,nationality,walletBalance);
        this.extraBaggagekg = kg;
    }
    public VIPPassenger(String id, String name, String email, String phone, String pass, String passport, String nationality) {
        this(id, name, email, phone, pass, passport, nationality, 0.0, 20);
    }

    @Override
    public String getRole(){
        return "VIP";
    }

    @Override
    public double getDiscountRate() {
        return 0.2;
    }

    public int getExtraBaggage() {
        return extraBaggagekg;
    }

    public void setExtraBaggage(int extraBaggagekg) {
        this.extraBaggagekg = extraBaggagekg;
    }
}
