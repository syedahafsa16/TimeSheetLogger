package controller;

import javafx.collections.*;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import model.AdminTimeLog;
import util.DBConnection;
import java.io.File;
import java.io.PrintWriter;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;

public class AdminTimeTrackerController {

    @FXML private TableView<AdminTimeLog> timeTable;
    @FXML private TableColumn<AdminTimeLog,String> colEmpId, colName, colDate, colCheckIn, colCheckOut, colDuration;
    @FXML private TextField searchField;
    @FXML private DatePicker dateFilter;
    @FXML private Label totalUsersLabel, activeTodayLabel, totalHoursLabel;

    private ObservableList<AdminTimeLog> list = FXCollections.observableArrayList();
    private static final PseudoClass HIGHLIGHTED = PseudoClass.getPseudoClass("highlighted-row");

    @FXML
    public void initialize(){
        // Column mapping
        colEmpId.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getEmployeeId()));
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getEmployeeName()));
        colDate.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getDate()));
        colCheckIn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getCheckIn()));
        colCheckOut.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getCheckOut()));
        colDuration.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getDuration()));

        // Row highlighting logic based on search
        timeTable.setRowFactory(tv -> new TableRow<AdminTimeLog>() {
            @Override
            protected void updateItem(AdminTimeLog item, boolean empty) {
                super.updateItem(item, empty);
                if(item == null || empty){
                    pseudoClassStateChanged(HIGHLIGHTED, false);
                    return;
                }
                String searchText = searchField.getText() == null ? "" : searchField.getText().toLowerCase();
                LocalDate filterDate = dateFilter.getValue();

                boolean matchesText = searchText.isEmpty() ||
                        item.getEmployeeName().toLowerCase().contains(searchText) ||
                        item.getEmployeeId().toLowerCase().contains(searchText);

                boolean matchesDate = (filterDate == null) ||
                        item.getDate().equals(filterDate.toString());

                pseudoClassStateChanged(HIGHLIGHTED, matchesText && matchesDate);
            }
        });

        loadData();
        loadStats();
    }

    @FXML
    private void applyFilter(){
        list.clear();
        String search = searchField.getText();
        LocalDate selectedDate = dateFilter.getValue();

        try(Connection conn = DBConnection.getConnection()){
            // SQL query now conditionally includes date filtering
            String sql = "SELECT t.employee_id, u.full_name, t.log_date, t.check_in, t.check_out, t.duration " +
                    "FROM time_logs t JOIN users u ON t.employee_id=u.employee_id " +
                    "WHERE (t.employee_id LIKE ? OR u.full_name LIKE ?)";

            if (selectedDate != null) {
                sql += " AND t.log_date = ?";
            }

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, "%" + search + "%");
            ps.setString(2, "%" + search + "%");

            if (selectedDate != null) {
                ps.setString(3, selectedDate.toString());
            }

            ResultSet rs = ps.executeQuery();
            while(rs.next()){
                list.add(new AdminTimeLog(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)));
            }
            timeTable.setItems(list); // Ensure the list is set
            timeTable.refresh();
        } catch(Exception e) { e.printStackTrace(); }
    }
    private void loadData(){
        list.clear();
        try(Connection conn = DBConnection.getConnection()){
            String sql = "SELECT t.employee_id, u.full_name, t.log_date, t.check_in, t.check_out, t.duration " +
                    "FROM time_logs t JOIN users u ON t.employee_id = u.employee_id ORDER BY t.log_date DESC";
            ResultSet rs = conn.createStatement().executeQuery(sql);
            while(rs.next()){
                list.add(new AdminTimeLog(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)));
            }
            timeTable.setItems(list);
        } catch(Exception e) { e.printStackTrace(); }
    }

    private void loadStats(){
        try(Connection conn = DBConnection.getConnection()){
            Statement st = conn.createStatement();
            ResultSet rs1 = st.executeQuery("SELECT COUNT(*) FROM users");
            if(rs1.next()) totalUsersLabel.setText(rs1.getString(1));

            ResultSet rs2 = st.executeQuery("SELECT COUNT(DISTINCT employee_id) FROM time_logs WHERE log_date = CURDATE()");
            if(rs2.next()) activeTodayLabel.setText(rs2.getString(1));

            ResultSet rs3 = st.executeQuery("SELECT SEC_TO_TIME(SUM(TIME_TO_SEC(duration))) FROM time_logs");
            if(rs3.next()) totalHoursLabel.setText(rs3.getString(1) == null ? "00:00:00" : rs3.getString(1));
        } catch(Exception e) { e.printStackTrace(); }
    }

    @FXML private void refreshData(){
        loadData();
        loadStats();
        searchField.clear();
        timeTable.refresh();
    }



    @FXML
    private void exportToCSV() {
        try {
            // Let user pick folder and filename
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save CSV File");
            fileChooser.setInitialFileName("Admin_Time_Logs.csv");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv")
            );

            File file = fileChooser.showSaveDialog(timeTable.getScene().getWindow());
            if (file == null) return; // user canceled

            // Ensure filename ends with .csv
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }

            // Write CSV
            try (PrintWriter writer = new PrintWriter(file)) {
                // Header
                writer.println("\"Employee ID\",\"Employee Name\",\"Date\",\"Check In\",\"Check Out\",\"Duration\"");

                // TableView data
                for (AdminTimeLog log : timeTable.getItems()) {
                    // Wrap each value in quotes to prevent Excel issues (like ###)
                    writer.printf("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"%n",
                            log.getEmployeeId(),
                            log.getEmployeeName(),
                            log.getDate(),
                            log.getCheckIn(),
                            log.getCheckOut(),
                            log.getDuration());
                }
            }

            // Open file automatically if possible
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(file);
            }

            new Alert(Alert.AlertType.INFORMATION, "CSV file saved at:\n" + file.getAbsolutePath()).showAndWait();

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to save CSV file. Make sure the file is not open in Excel.").showAndWait();
        }
    }
}