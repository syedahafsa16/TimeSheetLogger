package controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import util.DBConnection;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class AdminReportsController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> timePeriodCombo;
    @FXML private Label lblTotalHours, lblProductivity, lblActiveProjects, lblWelcome, lblDate;
    @FXML private BarChart<String, Number> barChart;
    @FXML private PieChart projectsPieChart;
    @FXML private VBox reportContentArea;

    private String adminName;

    public void setAdminInfo(String name) {
        this.adminName = name;
        this.lblWelcome.setText("Welcome back, " + name + "! 👋");
    }

    @FXML
    public void initialize() {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));
        timePeriodCombo.getItems().addAll("Last 7 Days", "Last 30 Days", "All Time");
        timePeriodCombo.setValue("Last 7 Days");
        reportContentArea.setVisible(false);
        reportContentArea.setManaged(false);
    }

    @FXML
    private void handleSearch() {
        String input = searchField.getText().trim();
        if (input.isEmpty()) return;
        loadAdminReportData(input);
    }

    private void loadAdminReportData(String searchInput) {
        Map<String, Double> dailyMap = new LinkedHashMap<>();
        Map<String, Double> projectMap = new LinkedHashMap<>();
        HashSet<String> activeProjectSet = new HashSet<>();

        String filter = timePeriodCombo.getValue();
        String dateCond = "";
        if (!"All Time".equals(filter)) {
            int days = filter.contains("7") ? 7 : 30;
            // Use >= to include the start date fully
            dateCond = "AND t.log_date >= DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) ";
        }

        // UNIFIED QUERY: Matches Dashboard logic but adds Admin Search
        String sql = "SELECT t.log_date, t.duration, p.project_name, p.status, u.full_name " +
                "FROM time_logs t " +
                "JOIN projects p ON t.project_id = p.id " +
                "JOIN user_projects up ON p.id = up.project_id " +
                "JOIN users u ON up.user_id = u.id " +
                "WHERE (u.employee_id = ? OR u.full_name LIKE ?) " +
                dateCond + " ORDER BY t.log_date ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, searchInput);
            ps.setString(2, "%" + searchInput + "%");
            ResultSet rs = ps.executeQuery();

            String foundEmployeeName = "";
            while (rs.next()) {
                foundEmployeeName = rs.getString("full_name");
                double hrs = parseDuration(rs.getString("duration"));
                String date = rs.getString("log_date");
                String projName = rs.getString("project_name");
                String status = rs.getString("status");

                if (date != null) {
                    dailyMap.put(date, dailyMap.getOrDefault(date, 0.0) + hrs);
                    projectMap.put(projName, projectMap.getOrDefault(projName, 0.0) + hrs);

                    if (status != null && status.equalsIgnoreCase("In Progress")) {
                        activeProjectSet.add(projName);
                    }
                }
                if ("Last 7 Days".equals(filter) && dailyMap.size() > 7) {
                    List<Map.Entry<String, Double>> entries = new ArrayList<>(dailyMap.entrySet());
                    entries.sort(Map.Entry.comparingByKey());
                    Map<String, Double> limitedMap = new LinkedHashMap<>();
                    for (int i = entries.size() - 7; i < entries.size(); i++) {
                        limitedMap.put(entries.get(i).getKey(), entries.get(i).getValue());
                    }
                    dailyMap = limitedMap;
                }
            }

            if (!foundEmployeeName.isEmpty()) {
                reportContentArea.setVisible(true);
                reportContentArea.setManaged(true);
                lblWelcome.setText("Report for: " + foundEmployeeName);
                // activeProjectSet.size() now correctly reflects the 2 active projects seen in your dashboard
                updateCharts(dailyMap, projectMap, activeProjectSet.size());
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void updateCharts(Map<String, Double> dailyMap, Map<String, Double> projectMap, int activeCount) {
        barChart.getData().clear();
        projectsPieChart.getData().clear();

        // 1. Bar Chart
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Hours Worked");
        double total = 0;
        dailyMap.forEach((date, hrs) -> series.getData().add(new XYChart.Data<>(date, hrs)));
        for (Double hrs : dailyMap.values()) total += hrs;
        barChart.getData().add(series);

        // 2. Pie Chart - Add Data
        projectMap.forEach((name, hrs) -> projectsPieChart.getData().add(new PieChart.Data(name, hrs)));

        // 3. THE RECOVERY FIX: Restore Legend and Apply Unique Colors
        Platform.runLater(() -> {
            // High-contrast palette to ensure you can see the difference
            String[] colors = {"#4B244A", "#8E44AD", "#C39BD3", "#D2B4DE", "#EBDEF0"};

            int i = 0;
            for (PieChart.Data data : projectsPieChart.getData()) {
                javafx.scene.Node node = data.getNode();
                if (node != null) {
                    // IMPORTANT: Don't clear(), just add the base class back to fix the legend
                    if (!node.getStyleClass().contains("chart-pie")) {
                        node.getStyleClass().add("chart-pie");
                    }

                    String hex = colors[i % colors.length];
                    // Force color and border to show the split between Security Audit and Data Migration
                    node.setStyle("-fx-pie-color: " + hex + "; -fx-border-color: white; -fx-border-width: 2;");
                }
                i++;
            }

            // Fix for the Legend (The "Missing" symbols)
            int j = 0;
            for (javafx.scene.Node legendNode : projectsPieChart.lookupAll(".chart-legend-item-symbol")) {
                // Restore the basic legend shape class
                if (!legendNode.getStyleClass().contains("chart-legend-item-symbol")) {
                    legendNode.getStyleClass().add("chart-legend-item-symbol");
                }
                String hex = colors[j % colors.length];
                legendNode.setStyle("-fx-background-color: " + hex + "; -fx-background-radius: 5;");
                j++;
            }
        });

        // 4. Update Labels
        lblTotalHours.setText(String.format("%.1f hrs", total));
        lblActiveProjects.setText(String.valueOf(activeCount));
        double avg = dailyMap.isEmpty() ? 0 : total / dailyMap.size();
        lblProductivity.setText(String.format("%.0f%%", Math.min((avg / 8.0) * 100, 100)));
    }

    private double parseDuration(String duration) {
        try {
            String[] p = duration.split(" ");
            return Double.parseDouble(p[0]) + (Double.parseDouble(p[2]) / 60.0);
        } catch (Exception e) { return 0.0; }
    }
}