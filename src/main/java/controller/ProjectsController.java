package controller;

import app.MainApp;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import util.DBConnection;

import java.sql.*;
import java.time.LocalDate;

public class ProjectsController {

    @FXML private VBox projectsContainer;
    @FXML private Button addProjectBtn;

    @FXML
    public void initialize() {
        loadProjectsFromDB();
        addProjectBtn.setOnAction(e -> showAddProjectDialog());
    }

    // ================= LOAD PROJECTS (FIXED) =================

    private void loadProjectsFromDB() {
        projectsContainer.getChildren().clear();

        // FIX: Join with user_projects because employee_id in projects table is NULL
        String sql = "SELECT p.* FROM projects p " +
                "JOIN user_projects up ON p.id = up.project_id " +
                "WHERE up.user_id = ? ORDER BY p.created_at DESC";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            // Convert String ID from MainApp to Integer for the DB query
            int userId = Integer.parseInt(MainApp.getLoggedInUserId());
            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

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

    // ================= CREATE PROJECT CARD (NO UI CHANGES) =================

    private void createProjectCard(int id, String name, String desc,
                                   String status, LocalDate start, LocalDate end) {

        VBox card = new VBox(15);
        card.getStyleClass().add("project-card");

        HBox topRow = new HBox();
        Label title = new Label(name);
        title.getStyleClass().add("project-title");

        Pane spacer = new Pane();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statusLabel = new Label(status);
        statusLabel.getStyleClass().add("status-badge");

        topRow.getChildren().addAll(title, spacer, statusLabel);

        Label description = new Label(desc);
        description.setWrapText(true);
        description.getStyleClass().add("project-description");

        HBox dates = new HBox(20);
        Label startLabel = new Label("Start: " + (start != null ? start : "-"));
        Label endLabel = new Label("End: " + (end != null ? end : "-"));
        startLabel.getStyleClass().add("project-date");
        endLabel.getStyleClass().add("project-date");
        dates.getChildren().addAll(startLabel, endLabel);

        HBox actions = new HBox(15);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button editBtn = new Button("Edit");
        editBtn.getStyleClass().add("edit-btn");

        Button deleteBtn = new Button("Delete");
        deleteBtn.getStyleClass().add("delete-btn");

        deleteBtn.setOnAction(e -> confirmDelete(id));
        editBtn.setOnAction(e -> showEditProjectDialog(id, name, desc, status, start, end));

        actions.getChildren().addAll(editBtn, deleteBtn);

        card.getChildren().addAll(topRow, description, dates, actions);
        projectsContainer.getChildren().add(card);
    }

    // ================= ADD PROJECT =================

    private void showAddProjectDialog() {
        Dialog<ButtonType> dialog = createStyledDialog("Add New Project");

        VBox form = createProjectForm(null,null,null,null,null);
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                insertProject(form);
            }
            return null;
        });

        dialog.showAndWait();
    }

    // ================= EDIT PROJECT =================

    private void showEditProjectDialog(int id, String name, String desc,
                                       String status, LocalDate start, LocalDate end) {

        Dialog<ButtonType> dialog = createStyledDialog("Edit Project");

        VBox form = createProjectForm(name, desc, status, start, end);
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                updateProject(id, form);
            }
            return null;
        });

        dialog.showAndWait();
    }

    // ================= INSERT (FIXED TO LINK USER) =================

    private void insertProject(VBox form) {
        TextField nameField = (TextField) form.lookup("#name");
        if (nameField.getText().isBlank()) {
            showAlert("Project name cannot be empty.");
            return;
        }

        String insertProjectSql = "INSERT INTO projects (project_name, description, status, start_date, end_date) VALUES (?,?,?,?,?)";
        String linkUserSql = "INSERT INTO user_projects (user_id, project_id) VALUES (?, ?)";

        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false); // Transaction to ensure both tables update

            try (PreparedStatement ps1 = c.prepareStatement(insertProjectSql, Statement.RETURN_GENERATED_KEYS)) {
                ps1.setString(1, nameField.getText());
                ps1.setString(2, ((TextArea)form.lookup("#desc")).getText());
                ps1.setString(3, ((ComboBox<String>)form.lookup("#status")).getValue());

                DatePicker start = (DatePicker)form.lookup("#start");
                DatePicker end = (DatePicker)form.lookup("#end");

                ps1.setDate(4, start.getValue()!=null?Date.valueOf(start.getValue()):null);
                ps1.setDate(5, end.getValue()!=null?Date.valueOf(end.getValue()):null);

                ps1.executeUpdate();

                // Link the project to the current user
                ResultSet rs = ps1.getGeneratedKeys();
                if (rs.next()) {
                    int newProjectId = rs.getInt(1);
                    try (PreparedStatement ps2 = c.prepareStatement(linkUserSql)) {
                        ps2.setInt(1, Integer.parseInt(MainApp.getLoggedInUserId()));
                        ps2.setInt(2, newProjectId);
                        ps2.executeUpdate();
                    }
                }

                c.commit();
                loadProjectsFromDB();

            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ================= UPDATE =================

    private void updateProject(int id, VBox form) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE projects SET project_name=?, description=?, status=?, start_date=?, end_date=? WHERE id=?")) {

            ps.setString(1, ((TextField)form.lookup("#name")).getText());
            ps.setString(2, ((TextArea)form.lookup("#desc")).getText());
            ps.setString(3, ((ComboBox<String>)form.lookup("#status")).getValue());

            DatePicker start = (DatePicker)form.lookup("#start");
            DatePicker end = (DatePicker)form.lookup("#end");

            ps.setDate(4, start.getValue()!=null?Date.valueOf(start.getValue()):null);
            ps.setDate(5, end.getValue()!=null?Date.valueOf(end.getValue()):null);
            ps.setInt(6, id);

            ps.executeUpdate();
            loadProjectsFromDB();

        } catch (Exception e) { e.printStackTrace(); }
    }

    // ================= DELETE =================

    private void confirmDelete(int id) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Project");
        alert.setHeaderText("Are you sure?");
        alert.setContentText("This action cannot be undone.");

        Button ok = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        ok.setStyle("-fx-background-color:#61345E; -fx-text-fill:white;");

        alert.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) deleteProject(id);
        });
    }

    private void deleteProject(int id) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM projects WHERE id=?")) {
            ps.setInt(1,id);
            ps.executeUpdate();
            loadProjectsFromDB();
        } catch (Exception e){ e.printStackTrace(); }
    }

    // ================= FORM UI (NO CHANGES) =================

    private VBox createProjectForm(String nameVal, String descVal,
                                   String statusVal, LocalDate startVal, LocalDate endVal) {

        VBox container = new VBox(15);
        container.setPadding(new Insets(25));
        container.setStyle("-fx-background-color:white;");

        Label title = new Label("Project Details");
        title.setStyle("-fx-font-size:18px; -fx-font-weight:bold; -fx-text-fill:#61345E;");

        TextField name = styledTextField(nameVal);
        name.setId("name");

        TextArea desc = styledTextArea(descVal);
        desc.setId("desc");

        ComboBox<String> status = styledComboBox(statusVal);
        status.setId("status");

        DatePicker start = styledDatePicker(startVal);
        start.setId("start");

        DatePicker end = styledDatePicker(endVal);
        end.setId("end");

        container.getChildren().addAll(
                title,
                new Label("Project Name"), name,
                new Label("Description"), desc,
                new Label("Status"), status,
                new Label("Start Date"), start,
                new Label("End Date"), end
        );

        return container;
    }

    // ================= STYLED CONTROLS =================

    private TextField styledTextField(String value){
        TextField tf = new TextField(value);
        tf.setStyle("-fx-background-color:white; -fx-border-color:#61345E; -fx-border-radius:8; -fx-padding:8;");
        return tf;
    }

    private TextArea styledTextArea(String value){
        TextArea ta = new TextArea(value);
        ta.setPrefRowCount(3);
        ta.setStyle("-fx-background-color:white; -fx-border-color:#61345E; -fx-border-radius:8; -fx-padding:8;");
        return ta;
    }

    private ComboBox<String> styledComboBox(String value){
        ComboBox<String> cb = new ComboBox<>();
        cb.getItems().addAll("In Progress","Completed","On Hold");
        cb.setValue(value!=null?value:"In Progress");
        cb.setStyle("-fx-background-color:white; -fx-border-color:#61345E; -fx-border-radius:8;");
        return cb;
    }

    private DatePicker styledDatePicker(LocalDate value){
        DatePicker dp = new DatePicker(value);
        dp.setStyle("-fx-background-color:white; -fx-border-color:#61345E; -fx-border-radius:8;");
        return dp;
    }

    private Dialog<ButtonType> createStyledDialog(String titleText){
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(titleText);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setText("Save");
        okBtn.setStyle("-fx-background-color:#61345E; -fx-text-fill:white; -fx-font-weight:bold;");

        return dialog;
    }

    private void showAlert(String message){
        Alert alert = new Alert(Alert.AlertType.WARNING,message,ButtonType.OK);
        alert.showAndWait();
    }
}