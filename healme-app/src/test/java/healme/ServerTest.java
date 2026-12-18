package healme;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;

class ServerTest {
    @Test
    void securityOverHttp() throws Exception {
        try (var server = new Server(0, "jdbc:sqlite::memory:")) {
            var student = new Client(server.port());
            var admin = new Client(server.port());
            assertThrows(SecurityException.class, student::accounts);
            assertFalse(student.login("patient", "WrongPassword123!"));
            assertTrue(student.login("patient", "DemoPatient2026!"));
            assertThrows(SecurityException.class, student::accounts);
            assertFalse(student.validate("-5"));
            assertTrue(student.validate("101"));
            assertThrows(IllegalArgumentException.class,
                    () -> student.register("newstudent", "DemoStudent2026!", false));
            student.book(LocalDate.now().plusDays(1), "14:00");
            assertThrows(IllegalArgumentException.class, () -> student.book(LocalDate.now().plusDays(1), "14:00"));
            assertTrue(admin.login("admin", "DemoAdmin2026!"));
            assertEquals(1, admin.visits().size());
            admin.change(admin.visits().get(0).id(), "Cancelled");
            assertEquals("Cancelled", student.visits().get(0).status());
            student.logout();
            assertThrows(SecurityException.class, student::visits);
        }
    }
}
