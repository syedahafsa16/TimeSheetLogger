package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Pos;
import javafx.application.Platform;
import util.AIService;

public class AIAssistantController {

    @FXML private VBox chatBox;
    @FXML private TextField userInput;
    @FXML private ScrollPane scrollPane;

    @FXML
    private void handleSend() {

        String message = userInput.getText().trim();
        if (message.isEmpty()) return;

        // Show user message
        addUserMessage(message);
        userInput.clear();

        // Show temporary loading message
        Label loadingLabel = addAIMessage("Thinking... 🤖");

        new Thread(() -> {
            try {
                String response = AIService.chat(message);

                Platform.runLater(() ->
                        loadingLabel.setText(response)
                );

            } catch (Exception e) {
                Platform.runLater(() ->
                        loadingLabel.setText("Error connecting to AI 😢")
                );
            }
        }).start();
    }

    private void addUserMessage(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle(
                "-fx-background-color: #61345E;" +
                        "-fx-text-fill: white;" +
                        "-fx-padding: 10 15;" +
                        "-fx-background-radius: 20;"
        );

        HBox box = new HBox(label);
        box.setAlignment(Pos.CENTER_RIGHT);

        chatBox.getChildren().add(box);
        scrollToBottom();
    }

    // 🔥 IMPORTANT: Now returns Label
    private Label addAIMessage(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle(
                "-fx-background-color: white;" +
                        "-fx-text-fill: #333;" +
                        "-fx-padding: 10 15;" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: #61345E;" +
                        "-fx-border-radius: 20;"
        );

        HBox box = new HBox(label);
        box.setAlignment(Pos.CENTER_LEFT);

        chatBox.getChildren().add(box);
        scrollToBottom();

        return label; // ✅ This fixes your earlier error
    }

    private void scrollToBottom() {
        Platform.runLater(() ->
                scrollPane.setVvalue(1.0)
        );
    }
}