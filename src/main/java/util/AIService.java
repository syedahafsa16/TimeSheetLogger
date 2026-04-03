package util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class AIService {

    private static final String API_URL =
            "https://router.huggingface.co/v1/chat/completions";

    private static final String API_TOKEN = "YOUR_API_KEY";

    public static String chat(String userMessage) throws Exception {

        String requestBody = """
        {
          "model": "Qwen/Qwen3.5-35B-A3B:novita",
          "messages": [
            {
              "role": "system",
              "content": "You are TSL AI Assistant. Reply briefly and clearly. If user greets, respond politely and ask how you can help."
            },
            {
              "role": "user",
              "content": "%s"
            }
          ],
          "max_tokens": 300,
          "temperature": 0.6,
          "stream": false
        }
        """.formatted(userMessage.replace("\"", "\\\""));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Authorization", "Bearer " + API_TOKEN)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        String json = response.body();

        // ✅ Safer extraction
        int choiceIndex = json.indexOf("\"choices\"");
        int contentIndex = json.indexOf("\"content\"", choiceIndex);
        int startQuote = json.indexOf("\"", contentIndex + 10);
        int endQuote = json.indexOf("\"", startQuote + 1);

        if (startQuote != -1 && endQuote != -1) {
            return json.substring(startQuote + 1, endQuote)
                    .replace("\\n", "\n")
                    .replace("\\\"", "\"")
                    .trim();
        }

        return "Sorry, couldn't read AI response.";
    }
}