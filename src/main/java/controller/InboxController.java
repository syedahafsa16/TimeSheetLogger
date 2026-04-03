package controller;

import app.MainApp;
import util.DBConnection;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.shape.Circle;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class InboxController {

    @FXML private VBox mailContainer;
    @FXML private TextField searchField;

    private String role;
    private String currentUserId;
    private String currentUserName;
    private String currentUserDept;

    @FXML
    public void initialize() {

        role = MainApp.selectedRole;
        currentUserId = MainApp.getLoggedInUserEmployeeId();
        currentUserName = MainApp.getLoggedInUserName();
        currentUserDept = MainApp.getLoggedInUserDepartment();

        loadInbox();
    }

    // =========================
    // LOAD INBOX
    // =========================

    @FXML
    public void loadInbox() {

        mailContainer.getChildren().clear();

        try (Connection conn = DBConnection.getConnection()) {

            String sql = "SELECT * FROM messages WHERE receiver_id=? ORDER BY created_at DESC";

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, currentUserId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {

                addMailCard(
                        rs.getString("sender_id"),
                        rs.getString("subject"),
                        rs.getString("message"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                );

            }

        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    // =========================
    // SEARCH
    // =========================

    @FXML
    private void handleSearchEnter(KeyEvent event) {

        if (event.getCode() == KeyCode.ENTER) {
            executeSearch();
        }

    }

    @FXML
    public void executeSearch() {

        String query = searchField.getText().toLowerCase().trim();

        if (query.isEmpty()) {
            loadInbox();
            return;
        }

        mailContainer.getChildren().clear();

        try (Connection conn = DBConnection.getConnection()) {

            String sql =
                    "SELECT * FROM messages " +
                            "WHERE receiver_id=? AND " +
                            "(LOWER(subject) LIKE ? OR LOWER(sender_id) LIKE ?) " +
                            "ORDER BY created_at DESC";

            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, currentUserId);
            ps.setString(2, "%" + query + "%");
            ps.setString(3, "%" + query + "%");

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {

                addMailCard(
                        rs.getString("sender_id"),
                        rs.getString("subject"),
                        rs.getString("message"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                );

            }

        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    // =========================
    // MAIL CARD UI
    // =========================

    private void addMailCard(String sender, String subject, String body, LocalDateTime time) {
        HBox card = new HBox(15);
        card.getStyleClass().add("mail-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(15));
        card.setMinWidth(Region.USE_PREF_SIZE);

        VBox textContainer = new VBox(5);
        HBox.setHgrow(textContainer, Priority.ALWAYS);
        textContainer.setMinWidth(0); // CRITICAL: Allows VBox to shrink if needed

        Label fromLabel = new Label("From: " + (sender != null ? sender : "Unknown"));
        fromLabel.setStyle("-fx-font-weight:bold; -fx-text-fill:#61345E; -fx-font-size:12px;");

        Label subjectLabel = new Label(subject != null ? subject : "No Subject");
        subjectLabel.setStyle("-fx-font-weight:bold; -fx-font-size:14px; -fx-text-fill:#2D1A2C;");

        Label bodyLabel = new Label(body != null ? body : "");
        bodyLabel.setWrapText(true);
        bodyLabel.setStyle("-fx-text-fill:#7D6F7C; -fx-font-size:12px;");

        textContainer.getChildren().addAll(fromLabel, subjectLabel, bodyLabel);

        Label timeLabel = new Label(time.format(DateTimeFormatter.ofPattern("hh:mm a")));
        timeLabel.setStyle("-fx-text-fill:#B0AAB0; -fx-font-size:11px;");

        card.getChildren().addAll(textContainer, timeLabel);

        // This forces the card to respond to clicks
        card.setOnMouseClicked(e -> {
            System.out.println("Clicked on message from: " + sender); // Check console
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Message Content");
            alert.setHeaderText("From: " + sender);
            alert.setContentText(body);
            alert.showAndWait();
        });

        mailContainer.getChildren().add(card);
    }
    // =========================
    // COMPOSE MAIL
    // =========================

    @FXML
    public void openCompose() {

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Compose Mail");
        dialog.getDialogPane().getStylesheets().add(
                getClass().getResource("/css/inbox.css").toExternalForm()
        );
        ButtonType sendBtnType = new ButtonType("Send", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtnType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);

        dialog.getDialogPane().getButtonTypes().addAll(sendBtnType, cancelBtnType);
        dialog.getDialogPane().getStyleClass().add("dialog-pane");

        VBox box = new VBox(12);
        box.setPadding(new Insets(20));
        box.setPrefWidth(450);

        ComboBox<String> employeeBox = new ComboBox<>();
        employeeBox.setPromptText("Select Recipient");
        employeeBox.setMaxWidth(Double.MAX_VALUE);
        employeeBox.getStyleClass().add("premium-field");

        ComboBox<String> templateBox = new ComboBox<>();
        templateBox.setPromptText("Select Template");
        templateBox.setMaxWidth(Double.MAX_VALUE);
        templateBox.getStyleClass().add("premium-field");

        ComboBox<String> projectBox = new ComboBox<>();
        projectBox.setPromptText("Select Project");
        projectBox.setMaxWidth(Double.MAX_VALUE);
        projectBox.getStyleClass().add("premium-field");

        TextArea messageArea = new TextArea();
        messageArea.setPromptText("Write your message here...");
        messageArea.setPrefHeight(180);
        messageArea.setWrapText(true);
        messageArea.getStyleClass().add("premium-field");

        box.getChildren().addAll(
                new Label("Recipient:"), employeeBox,
                new Label("Template:"), templateBox,
                new Label("Related Project:"), projectBox,
                new Label("Message:"), messageArea
        );

        dialog.getDialogPane().setContent(box);

        Button sendBtn = (Button) dialog.getDialogPane().lookupButton(sendBtnType);
        sendBtn.setStyle("-fx-background-color: #61345E;-fx-text-fill: white;-fx-font-weight: bold");

        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(cancelBtnType);
        cancelBtn.setStyle("-fx-background-color:white; -fx-text-fill:#FF4D4D;-fx-border-color:#FF4D4D;-fx-border-radius: 12;-fx-text-weight: bold");

        if ("ADMIN".equals(role)) {
            templateBox.getItems().addAll("Project Reminder", "Working Hours Review", "Manual");
            loadEmployees(employeeBox);
        } else {
            templateBox.getItems().addAll("Project Update", "Working Hours Clarification", "Manual");
            loadAdmins(employeeBox);
        }

        loadProjects(projectBox);

        templateBox.setOnAction(e -> {

            String template = templateBox.getValue();
            if (template == null) return;

            String pName = projectBox.getValue() != null
                    ? projectBox.getValue()
                    : "{PROJECT_NAME}";

            switch (template) {

                case "Project Reminder" ->
                        messageArea.setText(
                                "Subject: Follow-up: Project Progress - " + pName + "\n\n" +
                                        "Dear {EMPLOYEE_NAME},\n\n" +
                                        "I hope this email finds you well. This is a brief follow-up regarding the status of project \"" + pName + "\".\n\n" +
                                        "As we are approaching the deadline, could you please provide a brief update on your current progress and any potential challenges you are facing?\n\n" +
                                        "Thank you for your continued commitment to this project.\n\n" +
                                        "Best regards,\nAdmin"
                        );

                case "Working Hours Review" ->
                        messageArea.setText(
                                "Subject: Notice: Discrepancy in Working Hours Log\n\n" +
                                        "Dear {EMPLOYEE_NAME},\n\n" +
                                        "Upon reviewing our time-tracking records, it appears there is an inconsistency regarding your logged working hours.\n\n" +
                                        "Could you please review your logs and ensure all entries are accurate? If you believe this is an error, please provide the necessary clarifications so we can update our records.\n\n" +
                                        "Regards,\nAdmin"
                        );

                case "Project Update" ->
                        messageArea.setText(
                                "Subject: Status Update: " + pName + "\n\n" +
                                        "Dear Admin,\n\n" +
                                        "I am writing to provide a status update on project \"" + pName + "\".\n\n" +
                                        "Current progress is on track with the established milestones. Please let me know if you require any further details or additional documentation at this time.\n\n" +
                                        "Best regards,\n" + currentUserName
                        );

                case "Working Hours Clarification" ->
                        messageArea.setText(
                                "Subject: Clarification: Timesheet Entry\n\n" +
                                        "Dear Admin,\n\n" +
                                        "I would like to provide clarification regarding my recent timesheet entry. The discrepancy was due to: {REASON}.\n\n" +
                                        "Thank you for your understanding and assistance in resolving this matter.\n\n" +
                                        "Best regards,\n" + currentUserName
                        );

                default -> messageArea.clear();
            }

        });

        dialog.showAndWait().ifPresent(response -> {

            if (response == sendBtnType) {

                sendMail(
                        employeeBox.getValue(),
                        templateBox.getValue(),
                        projectBox.getValue(),
                        messageArea.getText()
                );

                loadInbox();
            }

        });

    }

    // =========================
    // SEND MAIL
    // =========================

    private void sendMail(String receiver, String template, String project, String message) {

        if (receiver == null || template == null) return;

        try (Connection conn = DBConnection.getConnection()) {

            message = message
                    .replace("{EMPLOYEE_NAME}", "Recipient")
                    .replace("{PROJECT_NAME}", project != null ? project : "");

            String sql =
                    "INSERT INTO messages(sender_id, receiver_id, subject, message, template_type, project_name) " +
                            "VALUES(?,?,?,?,?,?)";

            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, currentUserId);
            ps.setString(2, receiver);
            ps.setString(3, template);
            ps.setString(4, message);
            ps.setString(5, template.equals("Manual") ? "MANUAL" : "PROJECT");
            ps.setString(6, project);

            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    // =========================
    // DATABASE HELPERS
    // =========================

    private void loadEmployees(ComboBox<String> box) {
        fetchUsers("USER", box);
    }

    private void loadAdmins(ComboBox<String> box) {
        fetchUsers("ADMIN", box);
    }

    private void fetchUsers(String roleType, ComboBox<String> box) {

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT employee_id FROM users WHERE role=?"
             )) {

            ps.setString(1, roleType);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                box.getItems().add(rs.getString("employee_id"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    private void loadProjects(ComboBox<String> box) {

        try (Connection conn = DBConnection.getConnection();
             ResultSet rs = conn.createStatement()
                     .executeQuery("SELECT project_name FROM projects")) {

            while (rs.next()) {
                box.getItems().add(rs.getString("project_name"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

    }

}