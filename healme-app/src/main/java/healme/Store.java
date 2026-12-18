package healme;

import java.sql.*;
import java.util.*;
import org.mindrot.jbcrypt.BCrypt;

public class Store implements AutoCloseable {
    public record Account(String name, String role) {
    }

    public record Visit(int id, String patient, String doctor, String date, String status) {
    }

    private final Connection db;
    private Account session;

    public Store(String url) throws SQLException {
        db = DriverManager.getConnection(url);
        try (var s = db.createStatement()) {
            s.execute(
                    "CREATE TABLE IF NOT EXISTS accounts(name TEXT PRIMARY KEY, hash TEXT NOT NULL, role TEXT NOT NULL)");
            s.execute(
                    "CREATE TABLE IF NOT EXISTS visits(id INTEGER PRIMARY KEY, patient TEXT, doctor TEXT, date TEXT, status TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS audit(id INTEGER PRIMARY KEY, event TEXT)");
        }
    }

    public static boolean validName(String n) {
        return n != null && n.matches("[A-Za-z0-9_]{3,30}");
    }

    public static boolean validPassword(String p) {
        return p != null && p.length() >= 12 && p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }

    public static boolean validId(String s) {
        return s != null && s.matches("[0-9]{1,9}") && Integer.parseInt(s) > 0;
    }

    private void add(String n, String p, String r) throws SQLException {
        try (var q = db.prepareStatement("INSERT OR IGNORE INTO accounts VALUES(?,?,?)")) {
            q.setString(1, n);
            q.setString(2, BCrypt.hashpw(p, BCrypt.gensalt(12)));
            q.setString(3, r);
            q.executeUpdate();
        }
    }

    public void seed() throws SQLException {
        add("admin", "DemoAdmin2026!", "ADMIN");
        add("doctor", "DemoDoctor2026!", "DOCTOR");
        add("patient", "DemoPatient2026!", "PATIENT");
    }

    public boolean register(String n, String p) throws SQLException {
        if (!validName(n) || !validPassword(p)) {
            log("Registration rejected");
            return false;
        }
        try (var q = db.prepareStatement("SELECT name FROM accounts WHERE name=?")) {
            q.setString(1, n);
            try (var r = q.executeQuery()) {
                if (r.next())
                    return false;
            }
        }
        add(n, p, "PATIENT");
        log("Patient registration accepted");
        return true;
    }

    public boolean login(String n, String p) throws SQLException {
        session = null;
        if (validName(n) && validPassword(p)) {
            try (var q = db.prepareStatement("SELECT hash,role FROM accounts WHERE name=?")) {
                q.setString(1, n);
                try (var r = q.executeQuery()) {
                    if (r.next() && BCrypt.checkpw(p, r.getString(1)))
                        session = new Account(n, r.getString(2));
                }
            }
        }
        log(session == null ? "Login rejected" : "Login accepted: " + session.role());
        return session != null;
    }

    void restore(Account a) {
        session = a;
    }

    public Account session() {
        return session;
    }

    public void logout() throws SQLException {
        session = null;
        log("Session ended");
    }

    public boolean admin() {
        return session != null && session.role().equals("ADMIN");
    }

    public void require(String role) {
        if (session == null || !session.role().equals(role))
            throw new SecurityException("Access denied: " + role + " required");
    }

    public void log(String event) throws SQLException {
        try (var q = db.prepareStatement("INSERT INTO audit(event) VALUES(?)")) {
            q.setString(1, java.time.Instant.now() + " | " + event);
            q.executeUpdate();
        }
    }

    public List<String> audit() throws SQLException {
        require("ADMIN");
        var out = new ArrayList<String>();
        try (var q = db.createStatement();
                var r = q.executeQuery("SELECT event FROM audit ORDER BY id DESC LIMIT 30")) {
            while (r.next())
                out.add(r.getString(1));
        }
        return out;
    }

    public List<String> accounts() throws SQLException {
        require("ADMIN");
        var out = new ArrayList<String>();
        try (var q = db.createStatement(); var r = q.executeQuery("SELECT name,role FROM accounts ORDER BY name")) {
            while (r.next())
                out.add(r.getString(1) + "   |   " + r.getString(2));
        }
        return out;
    }

    public List<Visit> visits() throws SQLException {
        if (session == null)
            throw new SecurityException("Login required");
        var out = new ArrayList<Visit>();
        try (var q = db.prepareStatement(admin() ? "SELECT * FROM visits ORDER BY date"
                : "SELECT * FROM visits WHERE " + (session.role().equals("DOCTOR") ? "doctor" : "patient")
                        + "=? ORDER BY date")) {
            if (!admin())
                q.setString(1, session.name());
            try (var r = q.executeQuery()) {
                while (r.next())
                    out.add(new Visit(r.getInt(1), r.getString(2), r.getString(3), r.getString(4), r.getString(5)));
            }
        }
        return out;
    }

    public void book(java.time.LocalDate date) throws SQLException {
        book(date, "14:00");
    }

    public void book(java.time.LocalDate date, String time) throws SQLException {
        require("PATIENT");
        if (date == null || date.isBefore(java.time.LocalDate.now()))
            throw new IllegalArgumentException("Choose today or a future date");

        if (time == null)
            throw new IllegalArgumentException("Invalid slot");

        if (!Set.of("10:00", "14:00", "15:30").contains(time))
            throw new IllegalArgumentException("Invalid slot");

        String slot = date + " " + time;
        try (var q = db
                .prepareStatement("SELECT id FROM visits WHERE doctor='doctor' AND date=? AND status<>'Cancelled'")) {
            q.setString(1, slot);
            try (var r = q.executeQuery()) {
                if (r.next())
                    throw new IllegalArgumentException("The appointment is no longer available");
            }
        }
        try (var q = db.prepareStatement("INSERT INTO visits(patient,doctor,date,status) VALUES(?,?,?,'Confirmed')")) {
            q.setString(1, session.name());
            q.setString(2, "doctor");
            q.setString(3, slot);
            q.executeUpdate();
        }
        log("Appointment created");
    }

    public void change(int id, String status) throws SQLException {
        if (session == null)
            throw new SecurityException("Access denied");
        boolean doctor = session.role().equals("DOCTOR");
        if (!(status.equals("Cancelled") || (doctor && status.equals("Confirmed"))))
            throw new SecurityException("Action denied");
        try (var q = db.prepareStatement("UPDATE visits SET status=? WHERE id=? AND "
                + (admin() ? "1=1" : (doctor ? "doctor" : "patient") + "=?")
                + " AND status IN ('Pending','Confirmed')")) {
            q.setString(1, status);
            q.setInt(2, id);
            if (!admin())
                q.setString(3, session.name());
            if (q.executeUpdate() != 1)
                throw new SecurityException("Appointment unavailable");
        }
        log("Appointment status updated");
    }

    public void close() throws SQLException {
        db.close();
    }
}
