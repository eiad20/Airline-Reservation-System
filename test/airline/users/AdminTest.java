package airline.users;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdminTest {

    @Test
    void constructorAndRole_setAdminProperties() {
        String hash = Person.hashPassword("adminSecret");
        Admin admin = new Admin("AD-001", "Ziad Admin", "admin@airline.com", "+201000000000", hash);

        assertEquals("AD-001", admin.getId());
        assertEquals("Ziad Admin", admin.getName());
        assertEquals("admin@airline.com", admin.getEmail());
        assertEquals("+201000000000", admin.getPhone());
        assertEquals(hash, admin.getPasswordHash());
        assertEquals("ADMIN", admin.getRole());
        assertFalse(admin instanceof Discountable);
    }
}
