package healme;

import java.net.*;
import java.net.http.*;
import java.util.*;
import java.time.*;

public class Client {
    private final HttpClient http = HttpClient.newHttpClient();
    private final URI uri;
    private String token = "";
    private Store.Account account;

    public Client(int port) {
        uri = URI.create("http://127.0.0.1:" + port + "/api");
    }

    String call(String op, String... args) throws Exception {
        StringBuilder body = new StringBuilder("op=" + op);
        for (int i = 0; i < args.length; i += 2)
            body.append('&').append(args[i]).append('=')
                    .append(URLEncoder.encode(args[i + 1], java.nio.charset.StandardCharsets.UTF_8));
        var response = http.send(
                HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).header("Authorization", token)
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(),
                HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 403)
            throw new SecurityException(response.body());
        if (response.statusCode() != 200)
            throw new IllegalArgumentException(response.body());
        return response.body();
    }

    public boolean login(String n, String p) throws Exception {
        try {
            String[] a = call("login", "name", n, "password", p).split("\t");
            token = a[0];
            account = new Store.Account(a[1], a[2]);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    public boolean register(String n, String p, boolean consent) throws Exception {
        return Boolean.parseBoolean(call("register", "name", n, "password", p, "consent", String.valueOf(consent)));
    }

    public Store.Account session() {
        return account;
    }

    public boolean admin() {
        return account != null && account.role().equals("ADMIN");
    }

    public void logout() throws Exception {
        try {
            call("logout");
        } finally {
            token = "";
            account = null;
        }
    }

    public List<String> accounts() throws Exception {
        return call("accounts").lines().toList();
    }

    public List<String> audit() throws Exception {
        return call("audit").lines().toList();
    }

    public List<Store.Visit> visits() throws Exception {
        var out = new ArrayList<Store.Visit>();
        for (String row : call("visits").lines().toList()) {
            String[] a = row.split("\t");
            out.add(new Store.Visit(Integer.parseInt(a[0]), a[1], a[2], a[3], a[4]));
        }
        return out;
    }

    public void book(LocalDate d, String time) throws Exception {
        if (d == null)
            throw new IllegalArgumentException("Choose a date");
        call("book", "date", d.toString(), "time", time);
    }

    public void change(int id, String status) throws Exception {
        call("change", "id", String.valueOf(id), "status", status);
    }

    public boolean validate(String id) throws Exception {
        return Boolean.parseBoolean(call("validate", "id", id));
    }
}
