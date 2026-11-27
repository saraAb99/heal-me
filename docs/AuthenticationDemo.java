import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class AuthenticationDemo {

    static class User {
        String email;
        String passwordHash;
        String role;

        User(String email, String password, String role) throws Exception {
            this.email = email;
            this.passwordHash = hash(password);
            this.role = role;
        }
    }

    static Map<String, User> users = new HashMap<>();

    public static void main(String[] args) throws Exception {

        users.put(
            "student@healme.ac.uk",
            new User(
                "student@healme.ac.uk",
                "Student123",
                "Student")
        );

        users.put(
            "therapist@healme.ac.uk",
            new User(
                "therapist@healme.ac.uk",
                "Therapist123",
                "Therapist")
        );

        users.put(
            "admin@healme.ac.uk",
            new User(
                "admin@healme.ac.uk",
                "Admin123",
                "Admin")
        );

        System.out.println("=== Stored Password Hashes ===");

        for (User user : users.values()) {
            System.out.println(
                user.email + " -> " + user.passwordHash
            );
        }

        System.out.println("\n=== Successful Login Test ===");

        login(
            "student@healme.ac.uk",
            "Student123"
        );

        System.out.println("\n=== Failed Login Test ===");

        login(
            "student@healme.ac.uk",
            "WrongPassword"
        );
    }

    static void login(
            String email,
            String password) throws Exception {

        User user = users.get(email);

        if (user == null) {
            System.out.println("Login Failed");
            return;
        }

        String enteredHash = hash(password);

        if (enteredHash.equals(user.passwordHash)) {

            System.out.println(
                "Login Successful"
            );

            System.out.println(
                "Role: " + user.role
            );

        } else {

            System.out.println(
                "Login Failed"
            );

        }
    }

    static String hash(
            String password)
            throws Exception {

        MessageDigest md =
                MessageDigest.getInstance(
                        "SHA-256"
                );

        byte[] hashBytes =
                md.digest(
                        password.getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        StringBuilder sb =
                new StringBuilder();

        for (byte b : hashBytes) {
            sb.append(
                    String.format(
                            "%02x",
                            b
                    )
            );
        }

        return sb.toString();
    }
}
