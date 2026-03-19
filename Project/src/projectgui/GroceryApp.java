package projectgui;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.time.LocalDate;

public class GroceryApp extends Application {

    private GroceryManager manager = new GroceryManager();
    private TextArea outputArea = new TextArea();

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Grocery Management System");

        // Input fields
        TextField nameField = new TextField();
        nameField.setPromptText("Product Name");

        TextField qtyField = new TextField();
        qtyField.setPromptText("Quantity Purchased");

        TextField dailyField = new TextField();
        dailyField.setPromptText("Daily Consumption");

        ComboBox<String> unitBox = new ComboBox<>();
        unitBox.getItems().addAll("Solid (g)", "Liquid (ml)");
        unitBox.setPromptText("Select Type/Unit");

        DatePicker datePicker = new DatePicker();
        datePicker.setPromptText("Purchase Date");

        // Header
        Label header = new Label("Grocery Management System");
        header.getStyleClass().add("title");

        // Buttons
        Button addBtn = new Button("Add Grocery Item");
        addBtn.getStyleClass().add("primary-button");

        // Selection list and delete
        ListView<String> itemsList = new ListView<>();
        itemsList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        itemsList.setPrefHeight(150);
        Runnable refreshList = () -> {
            itemsList.getItems().setAll(manager.getItemNames());
        };
        refreshList.run();

        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.getStyleClass().add("danger-button");
        deleteBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-background-radius: 8;");
        deleteBtn.setOnAction(ev -> {
            java.util.List<String> selected = new java.util.ArrayList<>(itemsList.getSelectionModel().getSelectedItems());
            if (selected.isEmpty()) {
                outputArea.setText("no selection to delete.\n");
                return;
            }
            int deleted = 0;
            for (String name : selected) {
                if (manager.deleteByName(name)) deleted++;
            }
            refreshList.run();
            outputArea.setText(String.format(java.util.Locale.ROOT, "deleted %d item(s).\n", deleted));
        });
        addBtn.setOnAction(e -> {
            try {
                String name = nameField.getText().trim();
                int qty = Integer.parseInt(qtyField.getText().trim());
                int daily = Integer.parseInt(dailyField.getText().trim());
                LocalDate date = datePicker.getValue();
                String unitChoice = unitBox.getValue();

                if (name.isEmpty()) {
                    outputArea.setText("❌ Error: Product name cannot be empty.");
                    return;
                }

                if (date == null) {
                    outputArea.setText("❌ Error: Please select a valid purchase date.");
                    return;
                }
                if (unitChoice == null) {
                    outputArea.setText("❌ Error: Please select Solid (g) or Liquid (ml).");
                    return;
                }

                GroceryItem.Unit unit = unitChoice.startsWith("Solid") ? GroceryItem.Unit.GRAM : GroceryItem.Unit.ML;
                GroceryItem item = new RegularGroceryItem(name, qty, daily, date, unit);
                GroceryItem saved = manager.addOrUpdate(item);
                refreshList.run();

                outputArea.setText("✅ item added/updated successfully!\n");
                outputArea.appendText("estimated depletion: " + saved.getEstimatedDepletionDate() + "\n");
                if (saved.shouldAlert()) {
                    outputArea.appendText(("🚨 alert: " + saved.getName() + " might run out soon!\n").toLowerCase(java.util.Locale.ROOT));
                }

                // Clear fields
                nameField.clear();
                qtyField.clear();
                dailyField.clear();
                datePicker.setValue(null);

            } catch (NumberFormatException ex) {
                outputArea.setText("❌ Error: Quantity and Daily Consumption must be numbers.");
            } catch (Exception ex) {
                outputArea.setText("❌ Error: " + ex.getMessage());
            }
        });

        Button showAllBtn = new Button("Show All Items");
        showAllBtn.getStyleClass().add("secondary-button");
        showAllBtn.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-background-radius: 8;");
        showAllBtn.setOnAction(e -> {
            outputArea.clear();
            outputArea.appendText(manager.showAllItems());
        });

        Button showAlertsBtn = new Button("Show Alerts Only");
        showAlertsBtn.getStyleClass().add("danger-button");
        showAlertsBtn.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-background-radius: 8;");
        showAlertsBtn.setOnAction(e -> {
            outputArea.clear();
            outputArea.appendText(manager.showAlerts());
        });

        // Monthly report controls
        DatePicker reportMonthPicker = new DatePicker();
        reportMonthPicker.setPromptText("Pick any date in month");
        Button monthlyReportBtn = new Button("Show Monthly Report");
        monthlyReportBtn.getStyleClass().add("secondary-button");
        monthlyReportBtn.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-background-radius: 8;");
        monthlyReportBtn.setOnAction(e -> {
            LocalDate d = reportMonthPicker.getValue();
            if (d == null) {
                outputArea.setText("please pick a date in the target month.\n");
                return;
            }
            outputArea.clear();
            outputArea.appendText(manager.getMonthlyReport(d.getYear(), d.getMonthValue()));
        });

        // Layout
        HBox form = new HBox(12, nameField, qtyField, dailyField, unitBox, datePicker, addBtn);
        form.setAlignment(Pos.CENTER_LEFT);

        VBox actions = new VBox(8, showAllBtn, showAlertsBtn, new HBox(8, reportMonthPicker, monthlyReportBtn), itemsList, deleteBtn);

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        top.getChildren().add(form);

        VBox root = new VBox(14, header, top, actions, outputArea);
        root.setPadding(new Insets(18));
        root.getStyleClass().add("app-root");

        outputArea.setEditable(false);
        outputArea.setWrapText(true);
        outputArea.getStyleClass().add("output-area");

        Scene scene = new Scene(root, 900, 520);
        String css = getClass().getResource("theme.css") != null ? getClass().getResource("theme.css").toExternalForm() : null;
        if (css != null) {
            scene.getStylesheets().add(css);
        }
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
