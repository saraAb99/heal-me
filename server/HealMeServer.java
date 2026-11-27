import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

public class HealMeServer {

    static class User {
        String email;
        String passwordHash;
        String role;

        User(String email, String passwordHash, String role) {
            this.email = email;
            this.passwordHash = passwordHash;
            this.role = role;
        }
    }

    static Map<String, User> users = new HashMap<>();

    public static void main(String[] args) throws Exception {

        // Test Accounts
        users.put("student@healme.ac.uk",
                new User("student@healme.ac.uk",
                        hashPassword("Student123"),
                        "Student"));

        users.put("therapist@healme.ac.uk",
                new User("therapist@healme.ac.uk",
                        hashPassword("Therapist123"),
                        "Therapist"));

        users.put("admin@healme.ac.uk",
                new User("admin@healme.ac.uk",
                        hashPassword("Admin123"),
                        "Admin"));

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);

        // Home Page
        server.createContext("/", exchange -> {
            sendResponse(exchange,
                    "Heal Me Server Running\n\n" +
                    "Try:\n" +
                    "/login?email=student@healme.ac.uk&password=Student123\n" +
                    "/admin?role=Admin\n" +
                    "/validate?email=test@test.com&id=12345");
        });

        // LOGIN
        server.createContext("/login", exchange -> {

            String query = exchange.getRequestURI().getQuery();

            if (query == null) {
                sendResponse(exchange,
                        "Please provide email and password.");
                return;
            }

            Map<String,String> params = parseQuery(query);

            String email = params.get("email");
            String password = params.get("password");

            User user = users.get(email);

            if (user != null &&
                    user.passwordHash.equals(hashPassword(password))) {

                sendResponse(exchange,
                        "Login Successful\nRole: " + user.role);

            } else {

                sendResponse(exchange,
                        "Login Failed");
            }
        });

        // AUTHORIZATION
        server.createContext("/admin", exchange -> {

            String query = exchange.getRequestURI().getQuery();

            if (query == null) {
                sendResponse(exchange,
                        "Access Denied");
                return;
            }

            Map<String,String> params = parseQuery(query);

            String role = params.get("role");

            if ("Admin".equals(role)) {
                sendResponse(exchange,
                        "Access Granted - Admin Booking Cancellation Allowed");
            } else {
                sendResponse(exchange,
                        "Access Denied");
            }
        });

        // VALIDATION
        server.createContext("/validate", exchange -> {

            String query = exchange.getRequestURI().getQuery();

            if (query == null) {
                sendResponse(exchange,
                        "Validation Failed");
                return;
            }

            Map<String,String> params = parseQuery(query);

            String email = params.get("email");
            String id = params.get("id");

            boolean validEmail =
                    email != null &&
                    email.matches("^[A-Za-z0-9+_.-]+@(.+)$");

            boolean validId =
                    id != null &&
                    id.matches("\\d+");

            if (validEmail && validId) {
                sendResponse(exchange,
                        "Validation Passed");
            } else {
                sendResponse(exchange,
                        "Validation Failed");
            }
        });

        server.start();

        System.out.println("Heal Me server started on port 8080");

        System.out.println("\nPassword Hash Evidence:");

        for (User user : users.values()) {
            System.out.println(user.email +
                    " -> " +
                    user.passwordHash);
        }
    }

    private static void sendResponse(
            HttpExchange exchange,
            String responseText) throws Exception {

        byte[] response =
                responseText.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(200, response.length);

        try (var os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    private static Map<String,String> parseQuery(
            String query) {

        Map<String,String> map =
                new HashMap<>();

        String[] pairs = query.split("&");

        for (String pair : pairs) {
            String[] keyValue = pair.split("=");

            if (keyValue.length == 2) {
                map.put(keyValue[0], keyValue[1]);
            }
        }

        return map;
    }

    private static String hashPassword(String password)
            throws Exception {

        MessageDigest md =
                MessageDigest.getInstance("SHA-256");

        byte[] hash =
                md.digest(password.getBytes(StandardCharsets.UTF_8));

        StringBuilder sb =
                new StringBuilder();

        for (byte b : hash) {
            sb.append(String.format("%02x", b));
        }

        return sb.toString();
    }
}
