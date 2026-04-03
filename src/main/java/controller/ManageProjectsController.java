package controller;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import util.DBConnection;

import java.sql.*;
import java.time.LocalDate;

public class ManageProjectsController {

    @FXML
    private VBox projectsContainer;

    @FXML
    public void initialize() {
        loadProjectsFromDB();
    }

    private void loadProjectsFromDB() {
        projectsContainer.getChildren().clear();
        // Removed employee_id filter so Admin sees all projects
        String sql = "SELECT * FROM projects ORDER BY created_at DESC";

        try (Connection c = DBConnection.getConnection();
             Statement stmt = c.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                createProjectCard(
                        rs.getInt("id"),
                        rs.getString("project_name"),
                        rs.getString("description"),
                        rs.getString("status"),
                        rs.getDate("start_date") != null ? rs.getDate("start_date").toLocalDate() : null,
                        rs.getDate("end_date") != null ? rs.getDate("end_date").toLocalDate() : null
                );
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void createProjectCard(int id, String name, String desc,
                                   String status, LocalDate start, LocalDate end) {

        VBox card = new VBox(15);
        card.getStyleClass().add("project-card");

        // Header row (Title and Status)
        HBox topRow = new HBox();
        Label title = new Label(name);
        title.getStyleClass().add("project-title");
        Pane spacer = new Pane();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label statusLabel = new Label(status);
        statusLabel.getStyleClass().add("status-badge");
        topRow.getChildren().addAll(title, spacer, statusLabel);

        // Description
        Label description = new Label(desc);
        description.setWrapText(true);
        description.getStyleClass().add("project-description");

        // Dates
        HBox dates = new HBox(20);
        Label startLabel = new Label("Start: " + (start != null ? start : "-"));
        Label endLabel = new Label("End: " + (end != null ? end : "-"));
        startLabel.getStyleClass().add("project-date");
        endLabel.getStyleClass().add("project-date");
        dates.getChildren().addAll(startLabel, endLabel);

        // Action button
        HBox actions = new HBox(15);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button detailsBtn = new Button("View Details");
        // Reuse the style class from your edit button to keep the same look
        detailsBtn.getStyleClass().add("edit-btn");
        detailsBtn.setOnAction(e -> showProjectDetails(id, name, desc, status, end));

        actions.getChildren().add(detailsBtn);

        card.getChildren().addAll(topRow, description, dates, actions);
        projectsContainer.getChildren().add(card);
    }

    private void showProjectDetails(int projectId, String name, String desc, String status, LocalDate end) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Project Details");

        // Styling the Dialog Pane to match your app theme
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-padding: 0; -fx-border-color: #61345E; -fx-border-width: 1;");
        //dialogPane.setStyle("-fx-background-color: #f9f9f9; -fx-padding: 10; -fx-border-color: #61345E; -fx-border-width: 5;");

        VBox content = new VBox(20);
        content.setPadding(new Insets(25));
        content.setPrefWidth(450);

        // Header styling
        Label titleLbl = new Label("Project: " + name);
        titleLbl.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #61345E;");

        Label descLbl = new Label("Description: " + desc);
        descLbl.setWrapText(true);
        descLbl.setStyle(" -fx-font-size: 16px;");

        Label statusLbl = new Label("Status: " + status);
        statusLbl.setStyle(" -fx-font-size: 16px;");

        // Adding the Deadline
        Label deadlineLbl = new Label("Deadline: " + (end != null ? end.toString() : "Not set"));
        deadlineLbl.setStyle(" -fx-font-size: 16px;");

        Label empHeader = new Label("Employees Assigned:");
        empHeader.setStyle(" -fx-text-fill: #000000; -fx-font-size: 16px;");

        ListView<String> empList = new ListView<>();
        empList.setPrefHeight(120);
        empList.setStyle("-fx-background-color: white; -fx-border-color: #61345E; -fx-border-radius: 5;");

        // Fetch Employees
        // Inside showProjectDetails method

        try (Connection c = util.DBConnection.getConnection();
             // Use the correct join based on your bridge table structure
             PreparedStatement ps = c.prepareStatement(
                     "SELECT u.full_name " +
                             "FROM users u " +
                             "JOIN user_projects up ON u.id = up.user_id " +
                             "WHERE up.project_id = ?")) {

            ps.setInt(1, projectId);
            ResultSet rs = ps.executeQuery();

            // Clear list before adding
            empList.getItems().clear();

            while (rs.next()) {
                empList.getItems().add(rs.getString("full_name"));
            }
            if (empList.getItems().isEmpty()) {
                System.out.println("DEBUG: No employees found for project ID: " + projectId);
                empList.getItems().add("No employees assigned");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            // It's helpful to show an alert if the DB fails
            showAlert("Could not load employee details: " + e.getMessage());
        }

        content.getChildren().addAll(titleLbl, new Separator(), descLbl, statusLbl, deadlineLbl, empHeader, empList);

        dialogPane.setContent(content);
        dialogPane.getButtonTypes().add(ButtonType.CLOSE);

        // Style the Close button to match your primary purple color
        Button closeBtn = (Button) dialogPane.lookupButton(ButtonType.CLOSE);
        closeBtn.setStyle("-fx-background-color: #61345E; -fx-text-fill: white; -fx-padding: 5 15 5 15;");

        dialog.showAndWait();
    }
    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        alert.showAndWait();
    }
}