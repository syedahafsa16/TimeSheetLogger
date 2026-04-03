package controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import model.TimeLog;
import util.DBConnection;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ReportsController {

    @FXML private Label lblTotalHours, lblProductivity, lblActiveProjects, lblWelcome, lblDate, lblSummary;
    @FXML private BarChart<String, Number> barChart;
    @FXML private PieChart projectsPieChart;
    @FXML private ComboBox<String> timePeriodCombo;

    private String employeeId;

    @FXML
    public void initialize() {
        timePeriodCombo.getItems().addAll("Last 7 Days", "Last 30 Days", "All Time");
        timePeriodCombo.setValue("Last 7 Days");
        timePeriodCombo.setOnAction(e -> loadReportData());
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));
    }

    public void setEmployeeInfo(String id, String name) {
        this.employeeId = id;
        this.lblWelcome.setText("Welcome back, " + name + "! 👋");
        loadReportData();
    }

    @FXML
    private void handleHoverIn(MouseEvent event) {
        VBox card = (VBox) event.getSource();
        card.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-padding: 20 25; -fx-effect: dropshadow(three-pass-box, rgba(97,52,94,0.15), 15, 0, 0, 5); -fx-translate-y: -2;");
    }

    @FXML
    private void handleHoverOut(MouseEvent event) {
        VBox card = (VBox) event.getSource();
        card.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-padding: 20 25; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.05), 10, 0, 0, 5); -fx-translate-y: 0;");
    }

    private void loadReportData() {
        if (employeeId == null) return;

        Map<String, Double> dailyMap = new LinkedHashMap<>();
        Map<String, Double> projectMap = new HashMap<>();
        HashSet<String> activeProjectSet = new HashSet<>();

        String filter = timePeriodCombo.getValue();
        String dateCond = "";
        if (!"All Time".equals(filter)) {
            int days = filter.contains("7") ? 7 : 30;
            dateCond = "AND t.log_date >= DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) ";
        }

        // FIXED: Joined with user_projects to ensure the report ONLY reflects official assignments
        String sql = "SELECT t.log_date, t.duration, p.project_name, p.status " +
                "FROM time_logs t " +
                "JOIN projects p ON t.project_id = p.id " +
                "JOIN user_projects up ON p.id = up.project_id " +
                "JOIN users u ON up.user_id = u.id " +
                "WHERE u.employee_id = ? " + dateCond + " ORDER BY t.log_date ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, employeeId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                double hrs = parseDuration(rs.getString("duration"));
                String date = rs.getString("log_date");
                String projName = rs.getString("project_name");
                String status = rs.getString("status");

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

            updateCharts(dailyMap, projectMap, activeProjectSet.size());

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private double parseDuration(String duration) {
        try {
            String[] p = duration.split(" ");
            return Double.parseDouble(p[0]) + (Double.parseDouble(p[2]) / 60.0);
        } catch (Exception e) { return 0.0; }
    }

    private void updateCharts(Map<String, Double> dailyMap, Map<String, Double> projectMap, int activeCount) {
        barChart.getData().clear();
        projectsPieChart.getData().clear();

        if (barChart.getXAxis() instanceof CategoryAxis) {
            CategoryAxis xAxis = (CategoryAxis) barChart.getXAxis();
            xAxis.setCategories(javafx.collections.FXCollections.observableArrayList());
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Hours Worked");
        double total = 0;

        dailyMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue())));

        for (Double hrs : dailyMap.values()) { total += hrs; }
        barChart.getData().add(series);

        projectMap.forEach((name, hrs) -> projectsPieChart.getData().add(new PieChart.Data(name, hrs)));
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

        lblTotalHours.setText(String.format("%.1f hrs", total));
        lblActiveProjects.setText(String.valueOf(activeCount));

        double avg = dailyMap.isEmpty() ? 0 : total / dailyMap.size();
        lblProductivity.setText(String.format("%.0f%%", Math.min((avg / 8.0) * 100, 100)));

        generateDeepSummary(total, projectMap, avg, dailyMap.size());
    }

    private void generateDeepSummary(double total, Map<String, Double> projects, double avg, int days) {
        if (total == 0) {
            lblSummary.setText("No activity recorded for this period. Please log your shift to see analysis.");
            return;
        }

        String topProj = "General Work";
        double maxHrs = 0;
        for (Map.Entry<String, Double> e : projects.entrySet()) {
            if (e.getValue() > maxHrs) {
                maxHrs = e.getValue();
                topProj = e.getKey();
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Over the last period, you successfully completed %d work days, totaling %.1f hours. ", days, total));
        sb.append(String.format("Your work distribution indicates that '%s' is your highest priority, consuming %.1f%% of your total bandwidth. ", topProj, (total > 0 ? (maxHrs / total) * 100 : 0)));

        sb.append(String.format("With an average daily output of %.1f hours, ", avg));
        if (avg >= 8) {
            sb.append("you are exceeding standard productivity benchmarks. Great job!");
        } else if (avg >= 6) {
            sb.append("your engagement levels are steady and healthy.");
        } else {
            sb.append("your logged hours are currently below the standard threshold.");
        }

        lblSummary.setText(sb.toString());
    }
}