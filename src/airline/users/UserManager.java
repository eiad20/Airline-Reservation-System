package airline.users;

import airline.exceptions.InvalidInputException;
import airline.exceptions.InvalidPassengerException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserManager {
    private final Map<String, Person> users;

    public UserManager() {
        this.users = new HashMap<>();
    }

    public void register(Person person) {
        if (person == null) {
            throw new InvalidInputException("User can't be null");
        }
        Validator.validateNonBlank(person.getId(), "User ID");
        String key = person.getId().trim().toUpperCase();
        if (users.containsKey(key)) {
            throw new InvalidInputException("User already exists");
        }

        Validator.validateEmail(person.getEmail());
        for (Person existing : users.values()) {
            if (existing.getEmail().equalsIgnoreCase(person.getEmail().trim())) {
                throw new InvalidInputException("Email is already registered.");
            }
        }
        Validator.validatePhone(person.getPhone());
        Validator.validateNonBlank(person.getName(), "Name");

        if (person instanceof Passenger passenger) {
            Validator.validatePassport(passenger.getPassport());
            Validator.validateNonBlank(passenger.getNationality(), "Nationality");
        }
        users.put(key, person);
    }

    public Person login(String email, String rawPassword) throws InvalidInputException {
        Validator.validateNonBlank(email, "Email");
        Validator.validateNonBlank(rawPassword, "Password");

        String trimmedEmail = email.trim();
        for (Person p : users.values()) {
            if (p.getEmail().equalsIgnoreCase(trimmedEmail)) {
                if (p.checkPassword(rawPassword)) {
                    return p;
                }
                throw new InvalidInputException("Invalid email or password");
            }
        }
        throw new InvalidInputException("Invalid email or password");
    }

    public Passenger findById(String id) throws InvalidPassengerException {
        if (id == null || id.isBlank()) {
            throw new InvalidInputException("User ID cannot be blank.");
        }
        String key = id.trim().toUpperCase();
        Person p = users.get(key);
        if (p == null) {
            throw new InvalidPassengerException(key);
        }
        if (!(p instanceof Passenger passenger)) {
            throw new InvalidPassengerException(key, "User is not a passenger: " + key);
        }
        return passenger;
    }

    public void restoreUser(Person person) {
        if (person == null) {
            throw new InvalidInputException("User can't be null");
        }
        Validator.validateNonBlank(person.getId(), "User ID");
        users.put(person.getId().trim().toUpperCase(), person);
    }

    public void removeUser(String id) throws InvalidPassengerException {
        if (id == null || id.isBlank()) {
            throw new InvalidInputException("User ID cannot be blank.");
        }
        String key = id.trim().toUpperCase();
        if (users.remove(key) == null) {
            throw new InvalidPassengerException(key);
        }
    }

    public List<Person> getAllUsers() {
        return new ArrayList<>(users.values());
    }

    public List<Passenger> getAllPassengers() {
        List<Passenger> passengers = new ArrayList<>();
        for (Person person : users.values()) {
            if (person instanceof Passenger passenger) {
                passengers.add(passenger);
            }
        }
        return passengers;
    }
}