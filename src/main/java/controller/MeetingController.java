package controller;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import javafx.scene.web.WebEngine;

public class MeetingController {

    @FXML private VBox joinArea;
    @FXML private VBox videoArea;
    @FXML private TextField roomNameField;
    @FXML private WebView meetingWebView;


    @FXML
    public void handleLaunchMeeting() {
        String roomName = roomNameField.getText().trim();

        // Step 1: Force a unique name to avoid Jitsi security warnings
        // Jitsi likes long, unique strings.
        if (roomName.isEmpty()) {
            roomName = "TSL-Secure-Meeting-" + System.currentTimeMillis();
        } else {
            // Clean the name and add a prefix
            roomName = "TSL-" + roomName.replaceAll("\\s+", "-");
        }

        // Step 2: Use the MAGIC URL parameters
        // #config.prejoinPageEnabled=false tells Jitsi to SKIP that stuck screen
        String jitsiUrl = "https://meet.jit.si/" + roomName + "#config.prejoinPageEnabled=false";

        try {
            // Step 3: Open in browser
            java.awt.Desktop.getDesktop().browse(new java.net.URI(jitsiUrl));

            // Step 4: Show a success message in your app
            meetingWebView.getEngine().loadContent(
                    "<body style='background:#61345E; color:white; display:flex; " +
                            "align-items:center; justify-content:center; height:100vh; font-family:sans-serif;'>" +
                            "<h2>Meeting Joined!</h2></body>"
            );
        } catch (Exception e) {
            e.printStackTrace();
        }

        joinArea.setVisible(false);
        joinArea.setManaged(false);
        videoArea.setVisible(true);
        videoArea.setManaged(true);
    }
    @FXML
    public void handleLeaveMeeting() {
        meetingWebView.getEngine().load("about:blank");
        videoArea.setVisible(false);
        videoArea.setManaged(false);
        joinArea.setVisible(true);
        joinArea.setManaged(true);
    }
}