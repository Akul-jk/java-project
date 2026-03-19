package projectgui;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class RegularGroceryItem extends GroceryItem {

    public RegularGroceryItem(String name, int quantity, int dailyConsumption, LocalDate purchaseDate, Unit unit) {
        super(name, quantity, dailyConsumption, purchaseDate, unit);
    }

    private int remainingToday() {
        long daysSincePurchase = ChronoUnit.DAYS.between(purchaseDate, LocalDate.now());
        int used = (int) Math.max(0, daysSincePurchase) * dailyConsumption;
        return Math.max(0, quantity - used);
    }

    @Override
    public boolean shouldAlert() {
        // Alert if remaining is small relative to daily consumption (<= 3 days left)
        if (dailyConsumption <= 0) return false;
        int remaining = remainingToday();
        return remaining <= dailyConsumption * 3;
    }

    @Override
    public LocalDate getEstimatedDepletionDate() {
        if (dailyConsumption <= 0) return LocalDate.MAX; // effectively never
        // Estimate from purchase date: days = ceil(quantity / dailyConsumption)
        int days = (int) Math.ceil((double) quantity / (double) dailyConsumption);
        return purchaseDate.plusDays(days);
    }
}
