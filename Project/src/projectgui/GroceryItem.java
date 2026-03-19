package projectgui;

import java.time.LocalDate;
import java.util.Locale;

public abstract class GroceryItem {
    public enum Unit { GRAM, ML }

    protected String name;
    protected int quantity; // in grams or milliliters, depending on unit
    protected int dailyConsumption; // in grams or milliliters
    protected LocalDate purchaseDate;
    protected Unit unit;

    public GroceryItem(String name, int quantity, int dailyConsumption, LocalDate purchaseDate, Unit unit) {
        this.name = (name == null ? "" : name.trim().toLowerCase(Locale.ROOT));
        this.quantity = quantity;
        this.dailyConsumption = dailyConsumption;
        this.purchaseDate = purchaseDate;
        this.unit = unit;
    }

    public String getName() {
        return name;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getDailyConsumption() {
        return dailyConsumption;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public Unit getUnit() { return unit; }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setDailyConsumption(int dailyConsumption) {
        this.dailyConsumption = dailyConsumption;
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public void setUnit(Unit unit) { this.unit = unit; }

    public abstract boolean shouldAlert();

    public abstract LocalDate getEstimatedDepletionDate();

    protected String unitSuffix() {
        return unit == Unit.ML ? "ml" : "g";
    }

    @Override
    public String toString() {
        String lname = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        return "name: " + lname +
               ", quantity: " + quantity + " " + unitSuffix() +
               ", daily use: " + dailyConsumption + " " + unitSuffix() +
               ", purchased: " + purchaseDate +
               ", depletes: " + getEstimatedDepletionDate();
    }
}
