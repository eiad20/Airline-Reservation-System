package airline.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class PersonTest {

    private Person person;

    @BeforeEach
    void setUp() {
        person = new Admin(
                "AD-1001",
                "Sara Ahmed",
                "sara@airline.com",
                "+201112223334",
                Person.hashPassword("adminPass")
        );
    }

    @Test
    void hashPassword_producesDeterministicSha256Hex() {
        String hash1 = Person.hashPassword("secret123");
        String hash2 = Person.hashPassword("secret123");
        String differentHash = Person.hashPassword("otherPass");

        assertEquals(64, hash1.length());
        assertTrue(hash1.matches("^[0-9a-f]{64}$"));
        assertEquals(hash1, hash2);
        assertNotEquals(hash1, differentHash);
        assertNotEquals("secret123", hash1);
    }

    @Test
    void checkPassword_matchesCorrectPasswordAndRejectsWrongOrNull() {
        assertTrue(person.checkPassword("adminPass"));
        assertFalse(person.checkPassword("wrongPass"));
        assertFalse(person.checkPassword(null));
    }

    @Test
    void gettersAndSetters_updateFieldsCorrectly() {
        person.setId("AD-1002");
        person.setName("Mona Ali");
        person.setEmail("mona@airline.com");
        person.setPhone("+201099887766");
        person.setPasswordHash("newHash");

        assertEquals("AD-1002", person.getId());
        assertEquals("Mona Ali", person.getName());
        assertEquals("mona@airline.com", person.getEmail());
        assertEquals("+201099887766", person.getPhone());
        assertEquals("newHash", person.getPasswordHash());
    }

    @Test
    void toString_formatsNameIdRoleAndEmail() {
        assertEquals("Sara Ahmed [AD-1001] - ADMIN (sara@airline.com)", person.toString());
    }

    @Test
    void displayInfo_printsPersonDetails() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out));
        try {
            person.displayInfo();
        } finally {
            System.setOut(originalOut);
        }

        String printed = out.toString();
        assertTrue(printed.contains("ID: AD-1001"));
        assertTrue(printed.contains("Name: Sara Ahmed"));
        assertTrue(printed.contains("Email: sara@airline.com"));
        assertTrue(printed.contains("Phone Number: +201112223334"));
    }

    @Test
    void equalsAndHashCode_compareByIdOnly() {
        Person sameId = new RegularPassenger(
                "AD-1001", "Different Name", "diff@example.com", "+201000000000", "hash", "P123456", "Egyptian"
        );
        Person differentId = new Admin(
                "AD-9999", "Sara Ahmed", "sara@airline.com", "+201112223334", "hash"
        );

        assertEquals(person, person);
        assertEquals(person, sameId);
        assertEquals(person.hashCode(), sameId.hashCode());
        assertNotEquals(person, differentId);
        assertNotEquals(null, person);
        assertNotEquals("AD-1001", person);
    }
}
