package controller;

import app.MainApp;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

public class SplashController {

    @FXML
    private StackPane splashRoot;

    @FXML
    private Label taglineLabel;

    @FXML
    private Label loadingLabel;

    @FXML
    public void initialize() {
        // 1️⃣ Load video
        String videoPath = getClass().getResource("/videos/tsl_splash.mp4").toExternalForm();
        Media media = new Media(videoPath);
        MediaPlayer mediaPlayer = new MediaPlayer(media);
        MediaView mediaView = new MediaView(mediaPlayer);

        mediaView.setPreserveRatio(true);
        // Bind the video size to the root size so it fits the screen
        mediaView.fitWidthProperty().bind(splashRoot.widthProperty());
        mediaView.fitHeightProperty().bind(splashRoot.heightProperty());

        // 2️⃣ Add video to root behind labels
        splashRoot.getChildren().add(0, mediaView);

        // 3️⃣ Loading dots animation
        Timeline dotsTimeline = new Timeline(
                new KeyFrame(Duration.seconds(0), e -> loadingLabel.setText("Loading.")),
                new KeyFrame(Duration.seconds(0.5), e -> loadingLabel.setText("Loading..")),
                new KeyFrame(Duration.seconds(1), e -> loadingLabel.setText("Loading...")),
                new KeyFrame(Duration.seconds(1.5), e -> loadingLabel.setText("Loading...."))
        );
        dotsTimeline.setCycleCount(Timeline.INDEFINITE);
        dotsTimeline.play();

        // 4️⃣ Play video
        mediaPlayer.play();

        // 5️⃣ Transition to Welcome or Login screen when video ends
        mediaPlayer.setOnEndOfMedia(() -> {
            try {
                // STOP the dots animation before leaving
                dotsTimeline.stop();

                // SWITCH the page inside the same window
                MainApp.loadWelcome();

                // DO NOT use getWindow().hide() here anymore!
            } catch (Exception e) {
                e.printStackTrace();
                System.err.println("Transition failed!");
            }
        });
    }
}