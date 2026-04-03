package controller;

import app.MainApp;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;
import model.TimeLog;
import util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class TimeTrackerController {

    @FXML private Label bigTimerLabel, statusLabel, lastPunchLabel, totalHoursToday, dateLabel;
    @FXML private Button btnPunch;
    @FXML private TableView<TimeLog> timeTable;
    @FXML private TableColumn<TimeLog, String> colDate, colCheckIn, colCheckOut, colDuration;

    @FXML private ComboBox<String> projectComboBox;

    private Timeline timeline;
    private LocalDateTime startTime;
    private boolean isWorking = false;
    private int secondsElapsed = 0;

    private Map<String, Integer> projectMap = new HashMap<>();

    @FXML
    public void initialize() {
        dateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy")));

        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colCheckIn.setCellValueFactory(new PropertyValueFactory<>("checkIn"));
        colCheckOut.setCellValueFactory(new PropertyValueFactory<>("checkOut"));
        colDuration.setCellValueFactory(new PropertyValueFactory<>("duration"));

        setupPremiumTableStyling();
        loadTableData();
        loadUserProjects();
        setupTimerLogic();
    }

    private void loadUserProjects() {
        projectComboBox.getItems().clear();
        projectMap.clear();

        // FIXED: Only fetch projects assigned to THIS user in the user_projects bridge table
        String sql = "SELECT p.id, p.project_name FROM projects p " +
                "JOIN user_projects up ON p.id = up.project_id " +
                "WHERE up.user_id = ? AND p.status = 'In Progress'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, Integer.parseInt(MainApp.getLoggedInUserId()));
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                String name = rs.getString("project_name");
                int id = rs.getInt("id");
                projectComboBox.getItems().add(name);
                projectMap.put(name, id);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void setupPremiumTableStyling() {
        colDuration.setCellFactory(column -> new TableCell<TimeLog, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #61345E; -fx-font-weight: bold;");
                }
            }
        });
    }

    private void setupTimerLogic() {
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondsElapsed++;
            updateTimerLabel();
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    private void updateTimerLabel() {
        int h = secondsElapsed / 3600;
        int m = (secondsElapsed % 3600) / 60;
        int s = secondsElapsed % 60;
        bigTimerLabel.setText(String.format("%02d:%02d:%02d", h, m, s));
    }

    @FXML
    private void handlePunch() {
        if (!isWorking) {
            if (projectComboBox.getValue() == null) {
                Alert alert = new Alert(Alert.AlertType.WARNING, "Please select a project before Punching In.");
                alert.showAndWait();
                return;
            }
            startTime = LocalDateTime.now();
            isWorking = true;
            secondsElapsed = 0;
            timeline.play();

            btnPunch.setText("Punch Out");
            btnPunch.setStyle("-fx-background-color: #61345E; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 10;");
            statusLabel.setText("Currently Working...");
            lastPunchLabel.setText(startTime.format(DateTimeFormatter.ofPattern("hh:mm a")));
            projectComboBox.setDisable(true);
        } else {
            timeline.stop();
            isWorking = false;
            LocalDateTime endTime = LocalDateTime.now();
            triggerBlinkEffect();
            secondsElapsed = 0;
            updateTimerLabel();
            saveToDatabase(startTime, endTime);

            btnPunch.setText("Punch In");
            btnPunch.setStyle("-fx-background-color: #61345E; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 10;");
            statusLabel.setText("Shift Ended");
            projectComboBox.setDisable(false);
            loadTableData();
        }
    }

    private void triggerBlinkEffect() {
        FadeTransition fade = new FadeTransition(Duration.millis(250), bigTimerLabel);
        fade.setFromValue(1.0);
        fade.setToValue(0.1);
        fade.setCycleCount(4);
        fade.setAutoReverse(true);
        fade.play();
    }

    private void saveToDatabase(LocalDateTime start, LocalDateTime end) {
        java.time.Duration diff = java.time.Duration.between(start, end);
        String durationStr = String.format("%d hrs %d mins", diff.toHours(), diff.toMinutesPart());

        String selectedProject = projectComboBox.getValue();
        Integer projectId = projectMap.get(selectedProject);

        String sql = "INSERT INTO time_logs (employee_id, log_date, check_in, check_out, duration, project_id) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, MainApp.getLoggedInUserEmployeeId());
            ps.setDate(2, Date.valueOf(start.toLocalDate()));
            ps.setTimestamp(3, Timestamp.valueOf(start));
            ps.setTimestamp(4, Timestamp.valueOf(end));
            ps.setString(5, durationStr);

            if (projectId != null) {
                ps.setInt(6, projectId);
            } else {
                ps.setNull(6, Types.INTEGER);
            }

            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadTableData() {
        ObservableList<TimeLog> logs = FXCollections.observableArrayList();
        String sql = "SELECT t.*, p.project_name FROM time_logs t " +
                "LEFT JOIN projects p ON t.project_id = p.id " +
                "WHERE t.employee_id = ? ORDER BY t.id DESC";
        long totalMinsToday = 0;
        String todayDate = LocalDate.now().toString();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, MainApp.getLoggedInUserEmployeeId());
            ResultSet rs = ps.executeQuery();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("hh:mm a");

            while (rs.next()) {
                String date = rs.getDate("log_date").toString();
                String dur = rs.getString("duration");
                String pName = rs.getString("project_name") != null ? rs.getString("project_name") : "General Shift";

                logs.add(new TimeLog(
                        date,
                        rs.getTimestamp("check_in").toLocalDateTime().format(fmt),
                        rs.getTimestamp("check_out") != null ? rs.getTimestamp("check_out").toLocalDateTime().format(fmt) : "--",
                        dur,
                        pName
                ));

                if (date.equals(todayDate) && dur != null) totalMinsToday += parseMinutes(dur);
            }
            timeTable.setItems(logs);
            totalHoursToday.setText((totalMinsToday/60) + " hrs " + (totalMinsToday%60) + " mins");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private long parseMinutes(String duration) {
        try {
            String[] parts = duration.split(" ");
            return (Long.parseLong(parts[0]) * 60) + Long.parseLong(parts[2]);
        } catch (Exception e) { return 0; }
    }
}