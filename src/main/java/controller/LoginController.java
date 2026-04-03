package controller;

import app.MainApp;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.util.Duration;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginController {

    @FXML private AnchorPane rootPane;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;

    @FXML
    public void initialize() {
        if (rootPane != null) {
            FadeTransition fadeIn = new FadeTransition(Duration.seconds(1.2), rootPane);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();

            rootPane.setFocusTraversable(true);
            rootPane.requestFocus();
        }
    }

    @FXML
    private void handleBack() {
        try {
            MainApp.loadWelcome();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSignIn() {
        String email = emailField.getText().trim();
        String password = passwordField.getText().trim();

        if (email.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Input Error", "Please enter email and password.");
            return;
        }

        // Using try-with-resources to automatically close connection and handle SQLExceptions
        try (Connection con = DBConnection.getConnection()) {

            // Querying all necessary fields including 'role' to decide which dashboard to load
            String sql = "SELECT id, employee_id, full_name, email, join_date, role, department, gender, profile_photo " +
                    "FROM users WHERE email=? AND password=? AND role=?";

            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, email);
            ps.setString(2, password);
            ps.setString(3, MainApp.selectedRole.toUpperCase());

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                // Fetching data from ResultSet
                String id = rs.getString("id");
                String fullName = rs.getString("full_name");
                String userEmail = rs.getString("email");
                String empId = rs.getString("employee_id");
                // Handling potentially null dates safely
                String joinDate = (rs.getDate("join_date") != null) ? rs.getDate("join_date").toString() : "N/A";
                String dept = rs.getString("department");
                String gen = rs.getString("gender");
                String photo = rs.getString("profile_photo");
                String role = rs.getString("role");

                // ✅ Store session data in MainApp
                MainApp.setLoggedInUser(id, fullName, userEmail, empId, joinDate, dept, gen, photo);

                // ✅ Navigate based on role fetched from DB
                if ("ADMIN".equals(role)) {
                    MainApp.loadAdminDashboard();
                } else {
                    MainApp.loadUserDashboard();
                }

            } else {
                showAlert(Alert.AlertType.ERROR, "Login Failed", "Invalid credentials or wrong role selected.");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Could not connect to database. Please try again.");
        }
    }

    @FXML
    private void goToSignUp() {
        MainApp.loadSignUp();
    }

    // Helper method to handle various alert types and titles
    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}