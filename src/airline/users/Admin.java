package airline.users;

public class Admin extends Person{
    public Admin(String id, String name, String email, String phone, String pass){
      super(id, name, email, phone, pass);
    }

    @Override
    public String getRole(){
        return "ADMIN";
    }
}
