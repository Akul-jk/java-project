package projectgui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GroceryManager {
    private List<GroceryItem> items = new ArrayList<>();
    private final GroceryRepository repository = new GroceryRepository();

    public GroceryManager() {
        // Initialize DB and load any persisted items
        repository.init();
        items.clear();
        items.addAll(repository.loadAll());
    }

    private int computeRemainingAsOf(GroceryItem existing, java.time.LocalDate asOfDate) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(existing.getPurchaseDate(), asOfDate);
        int used = (int) Math.max(0, days) * existing.getDailyConsumption();
        return Math.max(0, existing.getQuantity() - used);
    }

    public GroceryItem addOrUpdate(GroceryItem newItem) {
        for (GroceryItem item : items) {
            if (item.getName().equalsIgnoreCase(newItem.getName())) {
                // Replenishment semantics: compute remaining as of the new purchase date
                int remaining = computeRemainingAsOf(item, newItem.getPurchaseDate());
                int updatedQty = remaining + newItem.getQuantity();

                item.setQuantity(updatedQty);
                item.setDailyConsumption(newItem.getDailyConsumption());
                item.setPurchaseDate(newItem.getPurchaseDate());
                item.setUnit(newItem.getUnit());
                repository.upsert(item);
                repository.logTransaction(item, newItem.getQuantity());
                System.out.println("⚠️  item existed. updated by adding purchased quantity to remaining as of new purchase date.");
                return item;
            }
        }

        // Item doesn't exist; add new
        items.add(newItem);
        repository.upsert(newItem);
        repository.logTransaction(newItem, newItem.getQuantity());
        return newItem;
    }

    // Convenience method returning a breakdown summary string
    public String addOrUpdateWithBreakdown(GroceryItem newItem) {
        for (GroceryItem item : items) {
            if (item.getName().equalsIgnoreCase(newItem.getName())) {
                int remaining = computeRemainingAsOf(item, newItem.getPurchaseDate());
                int purchased = newItem.getQuantity();
                int updatedQty = remaining + purchased;

                item.setQuantity(updatedQty);
                item.setDailyConsumption(newItem.getDailyConsumption());
                item.setPurchaseDate(newItem.getPurchaseDate());
                item.setUnit(newItem.getUnit());
                repository.upsert(item);
                return String.format(java.util.Locale.ROOT,
                        "carried over: %d, purchased: %d, new total: %d", remaining, purchased, updatedQty);
            }
        }
        items.add(newItem);
        repository.upsert(newItem);
        return String.format(java.util.Locale.ROOT,
                "carried over: %d, purchased: %d, new total: %d", 0, newItem.getQuantity(), newItem.getQuantity());
    }

    public boolean deleteByName(String name) {
        if (name == null) return false;
        String key = name.trim().toLowerCase(java.util.Locale.ROOT);
        GroceryItem toRemove = null;
        for (GroceryItem it : items) {
            if (it.getName().equalsIgnoreCase(key)) { toRemove = it; break; }
        }
        if (toRemove != null) {
            items.remove(toRemove);
            repository.deleteByName(key);
            return true;
        }
        return false;
    }

    public java.util.List<String> getItemNames() {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (GroceryItem it : items) names.add(it.getName());
        names.sort(String::compareTo);
        return names;
    }

    public String getMonthlyReport(int year, int month) {
        return repository.getMonthlyReport(year, month);
    }

    // Backward-compatible method used by console mode and older callers
    public void addItem(GroceryItem newItem) {
        addOrUpdate(newItem);
    }

    public String showAllItems() {
        if (items.isEmpty()) {
            return "no grocery items found.\n";
        }
        StringBuilder sb = new StringBuilder();
        for (GroceryItem item : items) {
            sb.append(item.toString().toLowerCase(Locale.ROOT)).append("\n");
        }
        return sb.toString();
    }
    
    

    public String showAlerts() {
        StringBuilder sb = new StringBuilder();
        for (GroceryItem item : items) {
            if (item.shouldAlert()) {
                sb.append(("🚨 alert: " + item.getName() + " might run out soon!\n").toLowerCase(Locale.ROOT));
            }
        }
        if (sb.length() == 0) {
            return "no alerts.\n";
        }
        return sb.toString();
    }

    public void showNotifications() {
        System.out.print(showAlerts());
    }
}
