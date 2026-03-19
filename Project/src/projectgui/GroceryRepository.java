package projectgui;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GroceryRepository {
    private final String dbPath;
    private final String url;

    public GroceryRepository() {
        // Store DB under user home directory for persistence across runs
        String base = System.getProperty("user.home");
        Path dir = Paths.get(base, "GroceryApp");
        this.dbPath = dir.resolve("groceries.db").toString();
        this.url = "jdbc:sqlite:" + dbPath;
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize data directory: " + e.getMessage(), e);
        }
    }

    public void init() {
        String sql = "CREATE TABLE IF NOT EXISTS items (" +
                     "name TEXT PRIMARY KEY, " +
                     "quantity INTEGER NOT NULL, " +
                     "daily_consumption INTEGER NOT NULL, " +
                     "purchase_date TEXT NOT NULL, " +
                     "unit TEXT NOT NULL" +
                     ")";
        String tx = "CREATE TABLE IF NOT EXISTS transactions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "name TEXT NOT NULL, " +
                    "quantity INTEGER NOT NULL, " +
                    "daily_consumption INTEGER NOT NULL, " +
                    "unit TEXT NOT NULL, " +
                    "purchase_date TEXT NOT NULL, " +
                    "logged_at TEXT NOT NULL" +
                    ")";
        try (Connection conn = DriverManager.getConnection(url);
             Statement st = conn.createStatement()) {
            st.execute(sql);
            st.execute(tx);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database schema: " + e.getMessage(), e);
        }
        // Ensure migrations for older DBs (add missing columns, etc.)
        ensureMigrations();
    }

    private void ensureMigrations() {
        // Add 'unit' column if it does not exist (older DBs created before units feature)
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement("PRAGMA table_info(items)");
             ResultSet rs = ps.executeQuery()) {
            boolean hasUnit = false;
            while (rs.next()) {
                String col = rs.getString("name");
                if ("unit".equalsIgnoreCase(col)) {
                    hasUnit = true;
                    break;
                }
            }
            if (!hasUnit) {
                try (Statement st = conn.createStatement()) {
                    st.execute("ALTER TABLE items ADD COLUMN unit TEXT NOT NULL DEFAULT 'GRAM'");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to migrate database schema: " + e.getMessage(), e);
        }
    }

    public List<GroceryItem> loadAll() {
        List<GroceryItem> list = new ArrayList<>();
        String sql = "SELECT name, quantity, daily_consumption, purchase_date, unit FROM items ORDER BY name";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String name = rs.getString(1);
                int qty = rs.getInt(2);
                int daily = rs.getInt(3);
                LocalDate date = LocalDate.parse(rs.getString(4));
                GroceryItem.Unit unit = GroceryItem.Unit.valueOf(rs.getString(5));
                list.add(new RegularGroceryItem(name, qty, daily, date, unit));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load items: " + e.getMessage(), e);
        }
        return list;
    }

    public void upsert(GroceryItem item) {
        String sql = "INSERT INTO items(name, quantity, daily_consumption, purchase_date, unit) VALUES (?,?,?,?,?) " +
                     "ON CONFLICT(name) DO UPDATE SET quantity=excluded.quantity, daily_consumption=excluded.daily_consumption, purchase_date=excluded.purchase_date, unit=excluded.unit";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getName());
            ps.setInt(2, item.getQuantity());
            ps.setInt(3, item.getDailyConsumption());
            ps.setString(4, item.getPurchaseDate().toString());
            ps.setString(5, item.getUnit().name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save item: " + e.getMessage(), e);
        }
    }

    public void logTransaction(GroceryItem item, int purchasedQty) {
        String sql = "INSERT INTO transactions(name, quantity, daily_consumption, unit, purchase_date, logged_at) " +
                     "VALUES (?,?,?,?,?,?)";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getName());
            ps.setInt(2, purchasedQty);
            ps.setInt(3, item.getDailyConsumption());
            ps.setString(4, item.getUnit().name());
            ps.setString(5, item.getPurchaseDate().toString());
            ps.setString(6, java.time.LocalDateTime.now().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to log transaction: " + e.getMessage(), e);
        }
    }

    public String getMonthlyReport(int year, int month) {
        java.time.LocalDate from = java.time.LocalDate.of(year, month, 1);
        java.time.LocalDate to = from.withDayOfMonth(from.lengthOfMonth());
        String sql = "SELECT name, unit, SUM(quantity) as total_qty " +
                     "FROM transactions WHERE purchase_date >= ? AND purchase_date <= ? " +
                     "GROUP BY name, unit ORDER BY name";
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(java.util.Locale.ROOT, "monthly report %d-%02d\n", year, month));
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            try (ResultSet rs = ps.executeQuery()) {
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    String name = rs.getString(1);
                    String unit = rs.getString(2);
                    int total = rs.getInt(3);
                    sb.append(String.format(java.util.Locale.ROOT, "- %s: %d %s\n", name, total, unit.equals("ML") ? "ml" : "g"));
                }
                if (!any) sb.append("(no purchases this month)\n");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to build monthly report: " + e.getMessage(), e);
        }
        return sb.toString();
    }

    public void deleteByName(String nameLower) {
        String sql = "DELETE FROM items WHERE name = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nameLower);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete item: " + e.getMessage(), e);
        }
    }
}