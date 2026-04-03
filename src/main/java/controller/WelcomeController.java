package controller;

import app.MainApp;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.layout.VBox;

public class WelcomeController {

    @FXML private VBox adminBox;
    @FXML private VBox userBox;

    @FXML
    public void initialize() {
        if (adminBox != null) adminBox.setCursor(Cursor.HAND);
        if (userBox != null) userBox.setCursor(Cursor.HAND);
    }

    @FXML
    private void onAdminClick() {
        MainApp.selectedRole = "ADMIN";   // ⭐ store role
        MainApp.loadLogin();
    }

    @FXML
    private void onUserClick() {
        MainApp.selectedRole = "USER";    // ⭐ store role
        MainApp.loadLogin();
    }
}