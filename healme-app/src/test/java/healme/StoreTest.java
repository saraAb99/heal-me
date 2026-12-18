package healme;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;

class StoreTest {
    @Test
    void validation() {
        assertTrue(Store.validName("patient_1"));
        assertFalse(Store.validName("a!"));
        assertTrue(Store.validId("101"));
        assertFalse(Store.validId("-1"));
    }

    @Test
    void accessAndOwnership() throws Exception {
        try (Store s = new Store("jdbc:sqlite::memory:")) {
            s.seed();
            assertTrue(s.login("patient", "DemoPatient2026!"));
            assertThrows(SecurityException.class, s::accounts);
            s.book(LocalDate.now().plusDays(1));
            assertEquals(1, s.visits().size());
            assertTrue(s.register("other_patient", "DemoOther2026!"));
            assertTrue(s.login("other_patient", "DemoOther2026!"));
            assertTrue(s.visits().isEmpty());
            assertThrows(SecurityException.class, () -> s.change(1, "Cancelled"));
            assertTrue(s.login("doctor", "DemoDoctor2026!"));
            s.change(1, "Confirmed");
            assertEquals("Confirmed", s.visits().get(0).status());
            assertTrue(s.login("admin", "DemoAdmin2026!"));
            assertEquals(4, s.accounts().size());
            s.logout();
            assertThrows(SecurityException.class, s::accounts);
        }
    }

    @Test
    void hash() {
        String p = "DemoPatient2026!";
        String h = org.mindrot.jbcrypt.BCrypt.hashpw(p, org.mindrot.jbcrypt.BCrypt.gensalt());
        assertNotEquals(p, h);
        assertTrue(org.mindrot.jbcrypt.BCrypt.checkpw(p, h));
        assertFalse(org.mindrot.jbcrypt.BCrypt.checkpw("wrong", h));
    }
    @Test
void missingAppointmentTime() throws Exception {
    try (Store s = new Store("jdbc:sqlite::memory:")) {
        s.seed();

        assertTrue(s.login("patient", "DemoPatient2026!"));

        assertThrows(IllegalArgumentException.class, () ->
            s.book(LocalDate.now().plusDays(1), null)
        );

        assertTrue(s.visits().isEmpty());
    }
 }
}