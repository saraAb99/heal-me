package healme;

import com.sun.net.httpserver.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.time.*;

public class Server implements AutoCloseable {
    private final Store store;
    private final HttpServer server;

    private record Session(Store.Account account, Instant expiry) {
    }

    private final Map<String, Session> sessions = new HashMap<>();

    public Server(int port, String db) throws Exception {
        store = new Store(db);
        store.seed();
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/api", this::handle);
        server.start();
    }

    public int port() {
        return server.getAddress().getPort();
    }

    private synchronized void handle(HttpExchange x) throws IOException {
        int code = 200;
        String result = "";
        try {
            if (!x.getRequestMethod().equals("POST"))
                throw new IllegalArgumentException("POST required");
            byte[] raw = x.getRequestBody().readNBytes(8193);
            if (raw.length > 8192)
                throw new IllegalArgumentException("Request too large");
            Map<String, String> p = new HashMap<>();
            for (String pair : new String(raw, java.nio.charset.StandardCharsets.UTF_8).split("&")) {
                String[] a = pair.split("=", 2);
                if (a.length == 2)
                    p.put(URLDecoder.decode(a[0], "UTF-8"), URLDecoder.decode(a[1], "UTF-8"));
            }
            String token = x.getRequestHeaders().getFirst("Authorization");
            Session session = sessions.get(token);
            store.restore(session != null && session.expiry().isAfter(Instant.now()) ? session.account() : null);
            sessions.values().removeIf(v -> v.expiry().isBefore(Instant.now()));
            String op = p.getOrDefault("op", "");
            if (!Set.of("login", "register").contains(op) && store.session() == null)
                throw new SecurityException("Login required");
            switch (op) {
                case "login" -> {
                    if (!store.login(p.get("name"), p.get("password")))
                        throw new SecurityException("Invalid credentials");
                    String t = UUID.randomUUID().toString();
                    sessions.put(t, new Session(store.session(), Instant.now().plusSeconds(1800)));
                    result = t + "\t" + store.session().name() + "\t" + store.session().role();
                }
                case "register" -> {
                    if (!"true".equals(p.get("consent")))
                        throw new IllegalArgumentException("Privacy acknowledgement required");
                    result = String.valueOf(store.register(p.get("name"), p.get("password")));
                }
                case "logout" -> {
                    sessions.remove(token);
                    store.logout();
                }
                case "accounts" -> result = String.join("\n", store.accounts());
                case "audit" -> result = String.join("\n", store.audit());
                case "visits" -> {
                    var rows = new ArrayList<String>();
                    for (var v : store.visits())
                        rows.add(v.id() + "\t" + v.patient() + "\t" + v.doctor() + "\t" + v.date() + "\t" + v.status());
                    result = String.join("\n", rows);
                }
                case "book" -> store.book(LocalDate.parse(p.get("date")), p.get("time"));
                case "change" -> {
                    if (!Store.validId(p.get("id")))
                        throw new IllegalArgumentException("Invalid booking ID");
                    store.change(Integer.parseInt(p.get("id")), p.get("status"));
                }
                case "validate" -> {
                    boolean ok = Store.validId(p.get("id"));
                    store.log(ok ? "Identifier accepted" : "Identifier rejected");
                    result = String.valueOf(ok);
                }
                default -> throw new IllegalArgumentException("Unknown operation");
            }
        } catch (SecurityException e) {
            code = 403;
            result = e.getMessage();
            try {
                store.log("Access rejected");
            } catch (Exception ignored) {
            }
        } catch (IllegalArgumentException | java.time.DateTimeException e) {
            code = 400;
            result = "Invalid input: " + e.getMessage();
        } catch (Exception e) {
            code = 500;
            result = "Server operation failed";
        } finally {
            store.restore(null);
        }
        byte[] bytes = result.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        x.sendResponseHeaders(code, bytes.length);
        try (var out = x.getResponseBody()) {
            out.write(bytes);
        }
    }

    public void close() throws Exception {
        server.stop(0);
        store.close();
    }

    public static void main(String[] args) throws Exception {
        var s = new Server(8087, "jdbc:sqlite:healme-v2.db");
        System.out.println("Heal Me server listening on 127.0.0.1:8087");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                s.close();
            } catch (Exception ignored) {
            }
        }));
    }
}
