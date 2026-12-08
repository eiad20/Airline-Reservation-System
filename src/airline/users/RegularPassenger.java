package airline.users;

public class RegularPassenger extends Passenger{
    public RegularPassenger(String id, String name, String email, String phone, String pass, String passport, String nationality, double walletBalance) {
        super(id, name, email, phone, pass,passport,nationality,walletBalance);
    }
    public RegularPassenger(String id, String name, String email, String phone, String pass, String passport, String nationality) {
        this(id, name, email, phone, pass, passport, nationality, 0.0);
    }

    @Override
    public String getRole(){
        return "REGULAR";
    }
}
