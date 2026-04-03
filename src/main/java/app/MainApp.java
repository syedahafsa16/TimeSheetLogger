package app;

import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import util.DBConnection;

public class MainApp extends Application {

    // Role selected on Welcome page
    public static String selectedRole;

    // ================= SESSION DATA =================
    private static String loggedInUserId;
    private static String loggedInUserName;
    private static String loggedInUserEmail;
    private static String loggedInUserEmployeeId;
    private static String loggedInUserJoinDate;
    private static String loggedInUserDepartment;
    private static String loggedInUserGender;
    private static String loggedInUserProfilePhoto;
    // =================================================

    private static Stage primaryStage;
    private static StackPane rootContainer = new StackPane();

    @Override
    public void start(Stage stage) throws Exception {

        // Test DB connection on app start
        DBConnection.getConnection();

        primaryStage = stage;
        rootContainer.setStyle("-fx-background-color: #61345E;");

        Scene mainScene = new Scene(rootContainer);
        primaryStage.setScene(mainScene);
        primaryStage.setTitle("TimeSheetLogger");
        primaryStage.setMaximized(true);
        primaryStage.show();

        showSplashScreen();

        mainScene.getStylesheets().add(
                getClass().getResource("/css/dashboard.css").toExternalForm()
        );
    }

    // ================= PAGE LOADERS =================

    public void showSplashScreen() throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/splash.fxml")
        );
        Parent splash = loader.load();
        rootContainer.getChildren().add(splash);
    }

    public static void loadWelcome() {
        switchPage("/fxml/Welcome.fxml");
    }

    public static void loadLogin() {
        switchPage("/fxml/Login.fxml");
    }

    public static void loadSignUp() {
        switchPage("/fxml/SignUp.fxml");
    }

    public static void loadUserDashboard() {
        switchPage("/fxml/UserDashboard.fxml");
    }

    public static void loadAdminDashboard() { switchPage("/fxml/AdminDashboard.fxml"); }

    // ================= SESSION METHODS =================

    public static void setLoggedInUser(
            String id,
            String fullName,
            String email,
            String employeeId,
            String joinDate,
            String department,
            String gender,
            String profilePhoto
    ) {
        loggedInUserId = id;
        loggedInUserName = fullName;
        loggedInUserEmail = email;
        loggedInUserEmployeeId = employeeId;
        loggedInUserJoinDate = joinDate;
        loggedInUserDepartment = department;
        loggedInUserGender = gender;
        loggedInUserProfilePhoto = profilePhoto;

    }

    public static String getLoggedInUserId() {
        return loggedInUserId;
    }

    public static String getLoggedInUserName() {
        return loggedInUserName;
    }

    public static String getLoggedInUserEmail() {
        return loggedInUserEmail;
    }

    public static String getLoggedInUserEmployeeId() {
        return loggedInUserEmployeeId;
    }

    public static String getLoggedInUserJoinDate() {
        return loggedInUserJoinDate;
    }

    public static String getLoggedInUserDepartment() {
        return loggedInUserDepartment;
    }

    public static String getLoggedInUserGender() {
        return loggedInUserGender;
    }
    public static String getLoggedInUserProfilePhoto() { return loggedInUserProfilePhoto; }
    // ==================================================

    private static void switchPage(String fxmlPath) {
        try {
            // 1. Add the loader
            ProgressIndicator loader = new ProgressIndicator();
            loader.setMaxSize(50, 50);
            loader.setStyle("-fx-progress-color: gray;");
            rootContainer.getChildren().add(loader);

            // 2. Identify what to fade out (if anything exists)
            if (rootContainer.getChildren().size() > 1) {
                Parent oldPage = (Parent) rootContainer.getChildren().get(0);
                FadeTransition fadeOut = new FadeTransition(Duration.millis(300), oldPage);
                fadeOut.setFromValue(1.0);
                fadeOut.setToValue(0.0);

                fadeOut.setOnFinished(e -> proceedToLoad(fxmlPath, loader));
                fadeOut.play();
            } else {
                // If it's the first page being loaded
                proceedToLoad(fxmlPath, loader);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Separate helper to handle the actual FXML loading
    private static void proceedToLoad(String fxmlPath, ProgressIndicator loader) {
        try {
            Parent newPage = FXMLLoader.load(MainApp.class.getResource(fxmlPath));
            newPage.setOpacity(0);

            // CLEAR everything before adding the new page
            rootContainer.getChildren().clear();
            rootContainer.getChildren().add(newPage);
            rootContainer.getChildren().add(loader); // Keep loader on top until fade in starts

            FadeTransition fadeIn = new FadeTransition(Duration.millis(400), newPage);
            fadeIn.setFromValue(0.0);
            fadeIn.setToValue(1.0);

            fadeIn.setOnFinished(ev -> rootContainer.getChildren().remove(loader));
            fadeIn.play();

        } catch (Exception ex) {
            System.err.println("CRITICAL ERROR: Could not load FXML at " + fxmlPath);
            ex.printStackTrace(); // LOOK AT YOUR CONSOLE FOR THIS OUTPUT
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}