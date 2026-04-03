package controller;

import app.MainApp;
import controller.ReportsController;
import javafx.geometry.*;
import javafx.stage.FileChooser;
import java.io.File;
import java.io.IOException;
import javafx.scene.control.Alert;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import util.DBConnection;
import javafx.scene.shape.Circle;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.List;

public class UserDashboardController {

    @FXML private Label timerLabel;
    @FXML private Button timerButton;
    @FXML private VBox mainContent;
    @FXML private Label welcomeLabel;
    @FXML private StackPane rootPane;
    @FXML private Label inboxBadge;
    @FXML private Button btnProfile, btnTimeTracker, btnReports,btnInbox, aiAssistantBtn,
            btnProjects, btnSettings, btnAbout, btnLogout,btnMeetings;

    private Timeline timeline;
    private int secondsElapsed = 0;
    private boolean isRunning = false;
    private String currentEmployeeId;


    private void updateSidebarLanguage() {

        btnInbox.setText(t("Inbox"));
        btnProjects.setText(t("Projects"));
        btnTimeTracker.setText(t("Time Tracker"));
        btnReports.setText(t("Reports"));
        btnMeetings.setText(t("Meetings"));
        btnProfile.setText(t("Profile"));
        btnSettings.setText(t("Settings"));
    }

    // ================= SETTINGS VARIABLES =================

    private String currentTheme = "light";
    private String currentLanguage = "English";


// ================= SHOW SETTINGS PAGE =================

    @FXML
    private void showSettings() {

        mainContent.getChildren().clear();
        mainContent.setPadding(new Insets(30));
        applyGlobalTheme();

        VBox settingsBox = new VBox(20);
        settingsBox.setAlignment(Pos.TOP_CENTER);
        settingsBox.setMaxWidth(700);

        Label head = new Label(t("Settings"));
        head.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #61345E;");

        String cardBg = currentTheme.equals("dark") ? "#2d2d2d" : "white";
        String txtColor = currentTheme.equals("dark") ? "white" : "#333";

        // THEME
        VBox themeSection = createSettingsCard(t("Theme Settings"), cardBg, txtColor);

        ComboBox<String> themeCombo = new ComboBox<>();
        themeCombo.getItems().addAll("White Mode", "Dark Mode");

        themeCombo.setValue(currentTheme.equals("light") ? "White Mode" : "Dark Mode");

        themeCombo.setOnAction(e -> {
            currentTheme = themeCombo.getValue().equals("Dark Mode") ? "dark" : "light";
            showSettings();
        });

        themeSection.getChildren().add(themeCombo);


        // LANGUAGE
        VBox langSection = createSettingsCard(t("Language Settings"), cardBg, txtColor);

        ComboBox<String> langCombo = new ComboBox<>();
        langCombo.getItems().addAll("English", "हिंदी (Hindi)", "తెలుగు (Telugu)");

        langCombo.setValue(currentLanguage);

        langCombo.setOnAction(e -> {
            currentLanguage = langCombo.getValue();
            updateSidebarLanguage();
            showSettings();
        });

        langSection.getChildren().add(langCombo);


        // DATA & STORAGE
        VBox dataSection = createSettingsCard(t("Data & Storage"), cardBg, txtColor);

        Label storageInfo = new Label(
                "Your data is stored in a secure MySQL database and synced locally for performance.\n" +
                        "• Session Logs: Stored in 'time_logs' table.\n" +
                        "• Profile: Stored in 'users' table."
        );

        storageInfo.setStyle("-fx-text-fill: gray; -fx-font-size: 12px;");

        Button clearBtn = new Button("Clear Local Cache");

        dataSection.getChildren().addAll(storageInfo, clearBtn);


        // TERMS & CONDITIONS
        VBox termsSection = createSettingsCard(t("Terms & Conditions"), cardBg, txtColor);

        Hyperlink link = new Hyperlink("View Professional Agreement & Usage Policy");

        link.setOnAction(e -> showTermsPopup());

        termsSection.getChildren().add(link);


        // DELETE ACCOUNT
        VBox deleteSection = createSettingsCard(t("Delete Account"), cardBg, txtColor);

        Button delBtn = new Button(t("Delete Account"));

        delBtn.setStyle(
                "-fx-background-color: #e74c3c;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;"
        );

        delBtn.setOnAction(e -> handleDeleteAccount());

        deleteSection.getChildren().add(delBtn);


        settingsBox.getChildren().addAll(
                head,
                themeSection,
                langSection,
                dataSection,
                termsSection,
                deleteSection
        );

        StackPane centerWrapper = new StackPane(settingsBox);
        centerWrapper.setAlignment(Pos.TOP_CENTER);

        ScrollPane scroll = new ScrollPane(centerWrapper);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        mainContent.getChildren().add(scroll);

        setActivePage(btnSettings);
    }



// ================= SETTINGS CARD DESIGN =================

    private VBox createSettingsCard(String title, String bg, String textColor) {

        VBox card = new VBox(10);
        card.setPadding(new Insets(20));
        card.setMaxWidth(650);

        card.setStyle(
                "-fx-background-color: " + bg +
                        "; -fx-background-radius: 10;" +
                        " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 2);"
        );

        Label l = new Label(title);

        l.setStyle(
                "-fx-font-weight: bold;" +
                        "-fx-font-size: 16px;" +
                        "-fx-text-fill: " + textColor
        );

        card.getChildren().add(l);

        return card;
    }



// ================= APPLY THEME =================

    private void applyGlobalTheme() {

        if (currentTheme.equals("dark")) {

            rootPane.setStyle("-fx-background-color: #1a1a1a;");
            mainContent.setStyle("-fx-background-color: #1a1a1a;");

        } else {

            rootPane.setStyle("-fx-background-color: #f4f4f4;");
            mainContent.setStyle("-fx-background-color: #f4f4f4;");
        }
    }



// ================= LANGUAGE TRANSLATION =================

    private String t(String key) {

        if (currentLanguage.equals("हिंदी (Hindi)")) {

            switch(key) {

                case "Settings": return "सेटिंग्स";
                case "Theme Settings": return "थीम सेटिंग्स";
                case "Language Settings": return "भाषा सेटिंग्स";
                case "Data & Storage": return "डेटा और स्टोरेज";
                case "Delete Account": return "खाता हटाएं";
                case "Terms & Conditions": return "नियम और शर्तें";

                case "Inbox": return "इनबॉक्स";     // Hindi
                case "Projects": return "प्रोजेक्ट्स";
                case "Time Tracker": return "समय ट्रैकर";
                case "Reports": return "रिपोर्ट्स";
                case "Meetings": return "मीटिंग्स";
                case "Profile": return "प्रोफाइल";

            }

        }

        else if (currentLanguage.equals("తెలుగు (Telugu)")) {

            switch(key) {

                case "Settings": return "సెట్టింగులు";
                case "Theme Settings": return "థీమ్ సెట్టింగులు";
                case "Language Settings": return "భాష సెట్టింగులు";
                case "Data & Storage": return "డేటా & స్టోరేజ్";
                case "Delete Account": return "ఖాతాను తొలగించండి";
                case "Terms & Conditions": return "నిబంధనలు & షరతులు";

                case "Inbox": return "ఇన్బాక్స్";
                case "Projects": return "ప్రాజెక్టులు";
                case "Time Tracker": return "టైమ్ ట్రాకర్";
                case "Reports": return "రిపోర్ట్స్";
                case "Meetings": return "సమావేశాలు";
                case "Profile": return "ప్రొఫైల్";

            }

        }

        return key;
    }



// ================= TERMS POPUP =================

    private void showTermsPopup() {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("TSL Logger Terms");

        alert.setHeaderText("User Usage & Privacy Agreement");

        alert.setContentText(
                "1. PROFESSIONAL USE: TSL is strictly for work-related time tracking.\n" +
                        "2. DATA PRIVACY: We do not share your project logs with third parties.\n" +
                        "3. ACCURACY: Users must start and stop timers correctly.\n" +
                        "4. SECURITY: Passwords are encrypted.\n" +
                        "5. DELETION: Account deletion removes all history permanently."
        );

        alert.getDialogPane().setMinWidth(500);

        alert.showAndWait();
    }



// ================= DELETE ACCOUNT =================

    private void handleDeleteAccount() {

        Alert a1 = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Step 1: Are you sure you want to delete your account?",
                ButtonType.YES,
                ButtonType.NO
        );

        a1.showAndWait().ifPresent(r1 -> {

            if (r1 == ButtonType.YES) {

                Alert a2 = new Alert(
                        Alert.AlertType.WARNING,
                        "Step 2: FINAL WARNING. This is permanent. Delete now?",
                        ButtonType.OK,
                        ButtonType.CANCEL
                );

                a2.showAndWait().ifPresent(r2 -> {

                    if (r2 == ButtonType.OK) {

                        try (Connection c = DBConnection.getConnection();
                             PreparedStatement ps = c.prepareStatement(
                                     "DELETE FROM users WHERE id = ?"
                             )) {

                            ps.setString(1, MainApp.getLoggedInUserId());
                            ps.executeUpdate();

                            MainApp.loadLogin();

                        } catch (Exception e) {
                            e.printStackTrace();
                        }

                    }

                });

            }

        });
    }

    @FXML
    public void initialize() {
        setupTimerLogic();
        this.currentEmployeeId = MainApp.getLoggedInUserEmployeeId();

        // On startup, we now default to showing the Reports view
        Platform.runLater(this::showReports);
        updateInboxBadge();
    }

    private void setupTimerLogic() {
        timeline = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> {
                    secondsElapsed++;
                    updateTimerLabel();
                })
        );
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    // ================= REPORTS (NOW THE PRIMARY HOME) =================
    @FXML
    private void showReports() {
        mainContent.getChildren().clear();
        try {
            URL fxmlLocation = getClass().getResource("/fxml/Reports.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getResource("/view/Reports.fxml");

            if (fxmlLocation == null) {
                mainContent.getChildren().add(new Label("Error: Reports.fxml not found."));
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlLocation);
            Parent reportsView = loader.load();

            // Updated to call setEmployeeInfo which sets the Welcome Name and loads data
            ReportsController controller = loader.getController();
            String id = (currentEmployeeId != null) ? currentEmployeeId : MainApp.getLoggedInUserEmployeeId();
            String name = MainApp.getLoggedInUserName();

            controller.setEmployeeInfo(id, name);

            VBox.setVgrow(reportsView, Priority.ALWAYS);
            mainContent.getChildren().add(reportsView);

            // We highlight the "Dashboard" button if that's your main home button,
            // or highlight btnReports. Since you are keeping the sidebar:
            setActivePage(btnReports);

        } catch (IOException e) {
            e.printStackTrace();
            mainContent.getChildren().add(new Label("Failed to load Reports: " + e.getMessage()));
        }
    }


    // ================= PROFILE SECTION =================
    @FXML
    private void showProfile() {
        mainContent.getChildren().clear();

        VBox card = new VBox(25);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(40));
        card.setMaxWidth(500);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 30; " +
                "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 20, 0, 0, 10);");

        StackPane avatarHolder = createAvatarHolder();

        VBox identityBox = new VBox(5);
        identityBox.setAlignment(Pos.CENTER);
        Label nameLabel = new Label(MainApp.getLoggedInUserName());
        nameLabel.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #333;");
        Label emailLabel = new Label(MainApp.getLoggedInUserEmail());
        emailLabel.setStyle("-fx-font-size: 15px; -fx-text-fill: #888;");
        identityBox.getChildren().addAll(nameLabel, emailLabel);

        GridPane detailsGrid = new GridPane();
        detailsGrid.setHgap(15);
        detailsGrid.setVgap(12);
        detailsGrid.setAlignment(Pos.CENTER);

        addDetailToGrid(detailsGrid, 0, "Employee ID", MainApp.getLoggedInUserEmployeeId());
        addDetailToGrid(detailsGrid, 1, "Department", MainApp.getLoggedInUserDepartment());
        addDetailToGrid(detailsGrid, 2, "Join Date", MainApp.getLoggedInUserJoinDate());
        addDetailToGrid(detailsGrid, 3, "Gender", MainApp.getLoggedInUserGender());

        Button editBtn = new Button("Edit Profile");
        editBtn.setPrefWidth(150);
        editBtn.setStyle("-fx-background-color: #61345E; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 10; -fx-padding: 12; -fx-cursor: hand;");
        editBtn.setOnAction(e -> handleEditProfile());

        Button securityBtn = new Button("Security");
        securityBtn.setPrefWidth(150);
        securityBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #61345E; -fx-border-color: #61345E; -fx-border-radius: 10; -fx-border-width: 1.5; -fx-font-weight: bold; -fx-padding: 12; -fx-cursor: hand;");
        securityBtn.setOnAction(e -> handleSecuritySettings());

        HBox actions = new HBox(20, editBtn, securityBtn);
        actions.setAlignment(Pos.CENTER);

        card.getChildren().addAll(avatarHolder, identityBox, new Separator(), detailsGrid, actions);
        StackPane centeredWrapper = new StackPane(card);
        centeredWrapper.setPadding(new Insets(20));
        mainContent.getChildren().add(centeredWrapper);

        setActivePage(btnProfile);
    }

    private void addDetailToGrid(GridPane grid, int row, String key, String value) {
        Label k = new Label(key + ":");
        k.setStyle("-fx-font-weight: bold; -fx-text-fill: #61345E; -fx-font-size: 14px;");
        Label v = new Label(value == null || value.isBlank() ? "Not Set" : value);
        v.setStyle("-fx-text-fill: #333; -fx-font-size: 14px;");
        grid.add(k, 0, row);
        grid.add(v, 1, row);
    }

    private StackPane createAvatarHolder() {
        StackPane holder = new StackPane();
        holder.setPrefSize(140, 140);
        holder.setMaxSize(140, 140);
        holder.setCursor(javafx.scene.Cursor.HAND);

        Circle clip = new Circle(70, 70, 70);
        StackPane bgCircle = new StackPane();
        bgCircle.setStyle("-fx-background-color: #61345E; -fx-background-radius: 70;");

        Label placeholderIcon = new Label("👤");
        placeholderIcon.setStyle("-fx-font-size: 80px; -fx-text-fill: white;");

        String photoPath = MainApp.getLoggedInUserProfilePhoto();
        boolean hasPhoto = (photoPath != null && !photoPath.isBlank() && new File(photoPath).exists());

        if (hasPhoto) {
            ImageView profileView = new ImageView(new Image(new File(photoPath).toURI().toString()));
            profileView.setFitWidth(140);
            profileView.setFitHeight(140);
            profileView.setClip(clip);
            holder.getChildren().setAll(bgCircle, profileView);
        } else {
            Label addPhotoLabel = new Label("Add Photo");
            addPhotoLabel.setStyle("-fx-background-color: rgba(0,0,0,0.6); -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 5 0;");
            addPhotoLabel.setMaxWidth(140);
            addPhotoLabel.setAlignment(Pos.CENTER);
            VBox placeholderContent = new VBox(placeholderIcon, addPhotoLabel);
            placeholderContent.setAlignment(Pos.BOTTOM_CENTER);
            placeholderContent.setClip(new Circle(70, 70, 70));
            bgCircle.getChildren().add(placeholderContent);
            holder.getChildren().setAll(bgCircle);
        }

        ContextMenu menu = new ContextMenu();
        menu.setStyle("-fx-background-color: #61345E; -fx-border-color: #4a2748;");

        MenuItem viewItem = new MenuItem("👁 View photo");
        MenuItem uploadItem = new MenuItem("📂 Upload photo");
        MenuItem removeItem = new MenuItem("🗑 Remove photo");

        List<MenuItem> items = Arrays.asList(viewItem, uploadItem, removeItem);
        items.forEach(item -> item.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20;"));

        menu.setOnShown(event -> {
            for (MenuItem item : items) {
                var node = item.getStyleableNode();
                if (node != null) {
                    node.setOnMouseEntered(e -> node.setStyle("-fx-background-color: rgba(255, 255, 255, 0.15);"));
                    node.setOnMouseExited(e -> node.setStyle("-fx-background-color: transparent;"));
                }
            }
        });

        viewItem.setOnAction(e -> handleViewPhoto());
        uploadItem.setOnAction(e -> uploadProfilePhoto());
        removeItem.setOnAction(e -> removeProfilePhoto());

        menu.getItems().addAll(items);
        holder.setOnMouseClicked(e -> menu.show(holder, Side.BOTTOM, 0, 0));

        return holder;
    }

    @FXML
    private void handleEditProfile() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Profile Information");
        dialog.initModality(Modality.APPLICATION_MODAL);

        ButtonType saveBtnType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = createStyledTextField(MainApp.getLoggedInUserName());
        TextField deptField = createStyledTextField(MainApp.getLoggedInUserDepartment());

        ComboBox<String> genderBox = new ComboBox<>();
        genderBox.getItems().addAll("Male", "Female", "Other");
        genderBox.setValue(MainApp.getLoggedInUserGender());
        genderBox.setPrefWidth(200);
        genderBox.setStyle("-fx-background-color: white; -fx-border-color: #61345E; -fx-border-radius: 5; -fx-border-width: 1;");

        grid.add(createStyledLabel("Full Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(createStyledLabel("Department:"), 0, 1);
        grid.add(deptField, 1, 1);
        grid.add(createStyledLabel("Gender:"), 0, 2);
        grid.add(genderBox, 1, 2);

        dialog.getDialogPane().setContent(grid);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveBtnType);
        saveBtn.setStyle("-fx-background-color: #61345E; -fx-text-fill: white; -fx-font-weight: bold;");

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveBtnType) {
                updateProfileInDB(nameField.getText(), deptField.getText(), genderBox.getValue());
                showProfile();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private TextField createStyledTextField(String initialValue) {
        TextField tf = new TextField(initialValue);
        tf.setPrefWidth(200);
        tf.setStyle("-fx-background-color: white; -fx-border-color: #61345E; -fx-border-radius: 5; -fx-border-width: 1;");
        return tf;
    }

    @FXML
    private void handleSecuritySettings() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change Password");
        dialog.initModality(Modality.APPLICATION_MODAL);

        ButtonType updateBtnType = new ButtonType("Update Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(updateBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setPadding(new Insets(20, 150, 10, 10));

        PasswordField oldPw = createStyledPasswordField();
        PasswordField newPw = createStyledPasswordField();
        PasswordField confirmPw = createStyledPasswordField();

        grid.add(createStyledLabel("Current Password:"), 0, 0);
        grid.add(oldPw, 1, 0);
        grid.add(createStyledLabel("New Password:"), 0, 1);
        grid.add(newPw, 1, 1);
        grid.add(createStyledLabel("Confirm Password:"), 0, 2);
        grid.add(confirmPw, 1, 2);

        dialog.getDialogPane().setContent(grid);

        Button updateBtn = (Button) dialog.getDialogPane().lookupButton(updateBtnType);
        updateBtn.setStyle("-fx-background-color: #61345E; -fx-text-fill: white; -fx-font-weight: bold;");

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == updateBtnType) {
                String oldText = oldPw.getText();
                String newText = newPw.getText();
                String confirmText = confirmPw.getText();

                if (newText.isEmpty() || !newText.equals(confirmText)) {
                    showAlert(Alert.AlertType.ERROR, "Error", "New passwords do not match!");
                    return null;
                }
                updatePasswordInDB(oldText, newText);
            }
            return null;
        });

        dialog.showAndWait();
    }

    private Label createStyledLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #61345E; -fx-font-weight: bold; -fx-font-size: 14px;");
        return label;
    }

    private PasswordField createStyledPasswordField() {
        PasswordField pf = new PasswordField();
        pf.setPrefWidth(200);
        pf.setStyle("-fx-background-color: white; -fx-border-color: #61345E; -fx-border-radius: 5; -fx-border-width: 1;");
        return pf;
    }

    private void updatePasswordInDB(String currentPassword, String newPassword) {
        try (Connection c = DBConnection.getConnection()) {
            String checkSql = "SELECT password FROM users WHERE id = ?";
            PreparedStatement checkPs = c.prepareStatement(checkSql);
            checkPs.setString(1, MainApp.getLoggedInUserId());
            var rs = checkPs.executeQuery();

            if (rs.next() && rs.getString("password").equals(currentPassword)) {
                String updateSql = "UPDATE users SET password = ? WHERE id = ?";
                PreparedStatement updatePs = c.prepareStatement(updateSql);
                updatePs.setString(1, newPassword);
                updatePs.setString(2, MainApp.getLoggedInUserId());
                updatePs.executeUpdate();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Password updated successfully!");
            } else {
                showAlert(Alert.AlertType.ERROR, "Failed", "Current password is incorrect.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Could not update password.");
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void updateProfileInDB(String name, String dept, String gender) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET full_name=?, department=?, gender=? WHERE id=?")) {
            ps.setString(1, name);
            ps.setString(2, dept);
            ps.setString(3, gender);
            ps.setString(4, MainApp.getLoggedInUserId());
            ps.executeUpdate();

            MainApp.setLoggedInUser(MainApp.getLoggedInUserId(), name, MainApp.getLoggedInUserEmail(),
                    MainApp.getLoggedInUserEmployeeId(), MainApp.getLoggedInUserJoinDate(),
                    dept, gender, MainApp.getLoggedInUserProfilePhoto());
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void handleViewPhoto() {
        String path = MainApp.getLoggedInUserProfilePhoto();
        if (path == null || path.isBlank()) return;
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        ImageView iv = new ImageView(new Image(new File(path).toURI().toString()));
        iv.setPreserveRatio(true);
        iv.setFitWidth(500);
        StackPane root = new StackPane(iv);
        root.setStyle("-fx-background-color: black;");
        stage.setScene(new Scene(root));
        stage.show();
    }

    private void uploadProfilePhoto() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(null);
        if (file == null) return;
        try {
            File dir = new File("images/profiles");
            if (!dir.exists()) dir.mkdirs();
            String ext = file.getName().substring(file.getName().lastIndexOf('.'));
            File dest = new File(dir, MainApp.getLoggedInUserId() + ext);
            Files.copy(file.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE users SET profile_photo=? WHERE id=?")) {
                ps.setString(1, dest.getAbsolutePath());
                ps.setString(2, MainApp.getLoggedInUserId());
                ps.executeUpdate();
            }
            MainApp.setLoggedInUser(MainApp.getLoggedInUserId(), MainApp.getLoggedInUserName(), MainApp.getLoggedInUserEmail(), MainApp.getLoggedInUserEmployeeId(), MainApp.getLoggedInUserJoinDate(), MainApp.getLoggedInUserDepartment(), MainApp.getLoggedInUserGender(), dest.getAbsolutePath());
            showProfile();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void removeProfilePhoto() {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET profile_photo=NULL WHERE id=?")) {
            ps.setString(1, MainApp.getLoggedInUserId());
            ps.executeUpdate();
            MainApp.setLoggedInUser(MainApp.getLoggedInUserId(), MainApp.getLoggedInUserName(), MainApp.getLoggedInUserEmail(), MainApp.getLoggedInUserEmployeeId(), MainApp.getLoggedInUserJoinDate(), MainApp.getLoggedInUserDepartment(), MainApp.getLoggedInUserGender(), null);
            showProfile();
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ================= TIMER & NAVIGATION =================

    private void updateTimerLabel() {
        int h = secondsElapsed / 3600;
        int m = (secondsElapsed % 3600) / 60;
        int s = secondsElapsed % 60;
        if(timerLabel != null) timerLabel.setText(String.format("%02d:%02d:%02d", h, m, s));
    }

    @FXML private void handleTimer() {
        if (!isRunning) { timeline.play(); isRunning = true; timerButton.setText("Stop"); }
        else { timeline.pause(); isRunning = false; timerButton.setText("Start"); secondsElapsed = 0; updateTimerLabel(); }
    }

    @FXML
    private void showMeetings() {
        mainContent.getChildren().clear();
        try {
            URL fxmlLocation = getClass().getResource("/fxml/Meeting.fxml");
            if (fxmlLocation == null) {
                mainContent.getChildren().add(new Label("Error: Meeting.fxml not found in /fxml/"));
                return;
            }
            Parent meetingView = FXMLLoader.load(fxmlLocation);
            VBox.setVgrow(meetingView, Priority.ALWAYS);
            mainContent.getChildren().add(meetingView);
            setActivePage(btnMeetings);
        } catch (IOException e) {
            e.printStackTrace();
            mainContent.getChildren().add(new Label("Failed to load meeting interface."));
        }
    }

    @FXML
    private void showAbout() {
        mainContent.getChildren().clear();
        mainContent.setPadding(new Insets(50));
        mainContent.setSpacing(20);
        mainContent.setAlignment(Pos.CENTER);

        VBox aboutCard = new VBox(25);
        aboutCard.setAlignment(Pos.CENTER);
        aboutCard.setMaxWidth(600);
        aboutCard.setPadding(new Insets(40));
        aboutCard.setStyle("-fx-background-color: white; -fx-background-radius: 20; " +
                "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 5);");

        Label logo = new Label("TSL");
        logo.setStyle("-fx-font-size: 48px; -fx-font-weight: bold; -fx-text-fill: #61345E;");

        Label version = new Label("Version 1.0.25 (Stable Build)");
        version.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 14px;");

        Separator sep = new Separator();
        sep.setMaxWidth(200);

        Label description = new Label("TimeSheetLogger (TSL) is a premium productivity suite. " +
                "Manage your focus hours, organize team projects, and join encrypted " +
                "video meetings with one click.");
        description.setWrapText(true);
        description.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        description.setStyle("-fx-font-size: 16px; -fx-text-fill: #34495e; -fx-line-spacing: 5px;");

        VBox teamBox = new VBox(5);
        teamBox.setAlignment(Pos.CENTER);
        Label devTitle = new Label("Proudly Developed By");
        devTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #61345E;");

        Label devNames = new Label("The TSL Dev Group");
        devNames.setStyle("-fx-font-size: 15px;");
        teamBox.getChildren().addAll(devTitle, devNames);

        Label copyright = new Label("© 2026 TSL Technologies. All rights reserved.");
        copyright.setStyle("-fx-text-fill: #bdc3c7; -fx-font-size: 12px;");

        aboutCard.getChildren().addAll(logo, version, sep, description, teamBox, copyright);
        mainContent.getChildren().add(aboutCard);

        setActivePage(btnAbout);
    }

    private void setActivePage(Button activeBtn) {
        List<Button> allButtons = Arrays.asList(btnProfile, btnTimeTracker, btnReports, btnProjects,btnInbox, btnSettings, btnMeetings, btnAbout);
        for (Button b : allButtons) {
            if (b != null) b.setStyle("-fx-background-color: transparent; -fx-text-fill: white;");
        }
        if (activeBtn != null) {
            activeBtn.setStyle("-fx-background-color: rgba(255, 255, 255, 0.2); -fx-text-fill: white; -fx-font-weight: bold;");
        }
    }

    @FXML
    private void showTimeTracker() {
        mainContent.getChildren().clear();
        try {
            URL fxmlLocation = getClass().getResource("/fxml/TimeTracker.fxml");
            if (fxmlLocation == null) {
                mainContent.getChildren().add(new Label("Error: TimeTracker.fxml not found."));
                return;
            }
            FXMLLoader loader = new FXMLLoader(fxmlLocation);
            Parent trackerRoot = loader.load();
            VBox.setVgrow(trackerRoot, Priority.ALWAYS);
            mainContent.getChildren().add(trackerRoot);
            setActivePage(btnTimeTracker);
            aiAssistantBtn.setVisible(true);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void showProjects() {
        mainContent.getChildren().clear();
        try {
            URL fxmlLocation = getClass().getResource("/fxml/Projects.fxml");
            if (fxmlLocation == null) {
                mainContent.getChildren().add(new Label("Error: Projects.fxml not found."));
                return;
            }
            Parent projectsView = FXMLLoader.load(fxmlLocation);
            VBox.setVgrow(projectsView, Priority.ALWAYS);
            mainContent.getChildren().add(projectsView);
            setActivePage(btnProjects);
            aiAssistantBtn.setVisible(true);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void setDisplayName(String name, String empId) {
        if (welcomeLabel != null) welcomeLabel.setText("Welcome, " + name + "!");
        this.currentEmployeeId = empId;
    }

    @FXML
    private void handleAIAssistant() {
        mainContent.getChildren().clear();
        try {
            URL fxmlLocation = getClass().getResource("/fxml/AIAssistantView.fxml");
            if (fxmlLocation == null) {
                mainContent.getChildren().add(new Label("Error: AIAssistantView.fxml not found."));
                return;
            }
            Parent aiView = FXMLLoader.load(fxmlLocation);
            VBox.setVgrow(aiView, Priority.ALWAYS);
            mainContent.getChildren().add(aiView);
            aiAssistantBtn.setVisible(false);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void showInbox(){

        try{
            markAllInboxAsRead();
            FXMLLoader loader =
                    new FXMLLoader(getClass().getResource("/fxml/Inbox.fxml"));

            Parent page = loader.load();

            mainContent.getChildren().clear();
            mainContent.getChildren().add(page);
            setActivePage(btnInbox);

            updateInboxBadge();

        }catch(Exception e){
            e.printStackTrace();
        }

    }

    private void markAllInboxAsRead() {
        try (Connection conn = util.DBConnection.getConnection()) {
            String sql = "UPDATE messages SET is_read=TRUE WHERE receiver_id=? AND is_read=FALSE";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, MainApp.getLoggedInUserEmployeeId());
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateInboxBadge(){

        try{

            Connection conn = util.DBConnection.getConnection();

            String sql =
                    "SELECT COUNT(*) FROM messages WHERE receiver_id=? AND is_read=FALSE";

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1,MainApp.getLoggedInUserEmployeeId());

            ResultSet rs = ps.executeQuery();

            if(rs.next()){

                int count = rs.getInt(1);

                if(count>0){
                    inboxBadge.setText(String.valueOf(count));
                    inboxBadge.setVisible(true);
                }else{
                    inboxBadge.setVisible(false);
                }

            }

        }catch(Exception e){
            e.printStackTrace();
        }

    }
    @FXML private void handleLogout() { MainApp.loadLogin(); }
}