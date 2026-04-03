package controller;

import app.MainApp;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.util.Duration;
import util.DBConnection;

import java.sql.*;
import java.time.LocalDate;

public class SignUpController {

    @FXML private AnchorPane rootPane;
    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML
    public void initialize() {
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(1.2), rootPane);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();
    }

    @FXML
    private void handleSignUp() {
        if (MainApp.selectedRole == null) {
            showAlert(Alert.AlertType.ERROR, "Role Error", "Please select a role first.");
            return;
        }

        String fullName = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirm = confirmPasswordField.getText();

        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "All fields are required.");
            return;
        }

        if (!password.equals(confirm)) {
            showAlert(Alert.AlertType.ERROR, "Password Error", "Passwords do not match.");
            return;
        }
        String department = "Development";
        String gender = "Other";
        String profilePhoto = "image.png";
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;

            // 1. Get the next consecutive ID (TSL-1003, etc.)
            String nextEmpId = generateNextEmployeeId(con);

            // 2. Insert the user
            String sql = "INSERT INTO users (full_name, email, password, role, employee_id, join_date,department,gender,profile_Photo) VALUES (?, ?, ?, ?, ?, ?,?,?,?)";

            // Use RETURN_GENERATED_KEYS to get the auto-increment 'id' for the session
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, fullName);
                ps.setString(2, email);
                ps.setString(3, password);
                ps.setString(4, MainApp.selectedRole.toUpperCase());
                ps.setString(5, nextEmpId);
                ps.setDate(6, Date.valueOf(LocalDate.now()));
                ps.setString(7, department);
                ps.setString(8, gender);
                ps.setString(9, profilePhoto);

                int rowsInserted = ps.executeUpdate();

                if (rowsInserted > 0) {
                    // Get the DB auto-increment ID
                    ResultSet rs = ps.getGeneratedKeys();
                    String generatedId = "";
                    if (rs.next()) {
                        generatedId = String.valueOf(rs.getInt(1));
                    }

                    // 3. AUTO-LOGIN: Set the session data in MainApp
                    MainApp.setLoggedInUser(
                            generatedId,
                            fullName,
                            email,
                            nextEmpId,
                            LocalDate.now().toString(),
                            department,
                            gender,
                            profilePhoto
                    );

                    showAlert(Alert.AlertType.INFORMATION, "Success", "Account created! Your ID is: " + nextEmpId);

                    // ✅ ROLE-BASED REDIRECT
                    if ("ADMIN".equals(MainApp.selectedRole)) {
                        MainApp.loadAdminDashboard(); // Ensure this method exists in MainApp
                    } else {
                        MainApp.loadUserDashboard();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    /**
     * Logic to find the highest ID and increment the numeric part.
     */
    private String generateNextEmployeeId(Connection con) throws SQLException {
        // Find the latest TSL ID sorted descending
        String query = "SELECT employee_id FROM users WHERE employee_id LIKE 'TSL-%' ORDER BY employee_id DESC LIMIT 1";

        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(query)) {
            if (rs.next()) {
                String lastId = rs.getString("employee_id"); // e.g., "TSL-1002"
                // Split by "-" and get the number
                String[] parts = lastId.split("-");
                int lastNumber = Integer.parseInt(parts[1]);
                return "TSL-" + (lastNumber + 1); // Returns "TSL-1003"
            } else {
                return "TSL-1001"; // Default if table is empty
            }
        }
    }

    @FXML private void goToLogin() { MainApp.loadLogin(); }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}