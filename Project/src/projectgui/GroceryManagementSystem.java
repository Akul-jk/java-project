package projectgui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class GroceryManagementSystem {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        GroceryManager manager = new GroceryManager();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        System.out.println("=== Welcome to Grocery Management System ===");

        // Show notifications at startup
        manager.showNotifications();

        while (true) {
            System.out.println("\n==== Grocery Management Menu ====");
            System.out.println("1. Add Grocery Item");
            System.out.println("2. Show All Items with Alerts");
            System.out.println("3. Show Alerts Only");
            System.out.println("4. Exit");
            System.out.print("Enter choice: ");
            int choice = scanner.nextInt();
            scanner.nextLine(); // consume newline

            switch (choice) {
                case 1:
                    System.out.print("Enter product name: ");
                    String name = scanner.nextLine();

                    System.out.print("Enter quantity purchased: ");
                    int qty = scanner.nextInt();

                    System.out.print("Enter daily consumption: ");
                    int daily = scanner.nextInt();
                    scanner.nextLine();

                    System.out.print("Enter purchase date (dd-MM-yyyy): ");
                    String dateStr = scanner.nextLine();
                    LocalDate date = LocalDate.parse(dateStr, formatter);

                    // Create and add a new grocery item
                    GroceryItem item = new RegularGroceryItem(name, qty, daily, date, GroceryItem.Unit.GRAM);
                    manager.addItem(item);

                    System.out.println("✅ Item added successfully!");

                    // Show instant notification after adding new item
                    manager.showNotifications();
                    break;

                case 2:
                    System.out.print(manager.showAllItems());
                    break;

                case 3:
                    System.out.print(manager.showAlerts());
                    break;

                case 4:
                    System.out.println("Exiting Grocery Management System. Goodbye!");
                    scanner.close();
                    return;

                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }
    }
}
