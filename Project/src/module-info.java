module Project {
    requires javafx.controls;  // Required for JavaFX controls (buttons, labels, etc.)
    requires javafx.fxml;     // Required if you are using FXML
    requires java.sql;       // Required for JDBC/SQLite

    opens projectgui to javafx.fxml;  // If you're using FXML in the 'projectgui' package
    exports projectgui;              // Exports the 'projectgui' package so other modules can use it
}
