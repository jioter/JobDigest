package dev.jobdigest.integration.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.AppConfig;
import dev.jobdigest.config.Constants;
import dev.jobdigest.domain.JobScore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public final class TelegramNotifier {
    private final ApiClient apiClient;
    private final String botToken;
    private final String chatId;

    public TelegramNotifier(ApiClient apiClient, AppConfig config) {
        this.apiClient = apiClient;
        this.botToken = config.telegramBotToken();
        this.chatId = config.telegramChatId();
    }

    public void send(String html) throws Exception {
        URI endpoint = URI.create(Constants.TELEGRAM_API_BASE_URL + botToken + "/sendMessage");

        var message = getMessage(html);

        HttpResponse<String> response = sentMessage(endpoint, message);

        if (response.statusCode() / 100 != 2) {
            throw new IOException("Telegram returned HTTP " + response.statusCode());
        }
    }

    private HttpResponse<String> sentMessage(URI endpoint, ObjectNode message) throws IOException, InterruptedException {
        return apiClient.send(HttpRequest.newBuilder(endpoint)
                .header("Content-Type", Constants.JSON_CONTENT_TYPE)
                .POST(HttpRequest.BodyPublishers.ofString(message.toString())));
    }

    private ObjectNode getMessage(String html) {
        ObjectNode message = apiClient.objectMapper().createObjectNode();
        message.put("chat_id", chatId);
        message.put("text", truncate(html, Constants.TELEGRAM_MESSAGE_LIMIT));
        message.put("parse_mode", "HTML");
        message.put("disable_web_page_preview", true);
        return message;
    }

    public static String format(JsonNode row, JobScore score) {
        String icon = score.score() >= 85 ? "🟢" : "🟡";
        String location = row.path("location").asText();
        return icon + " <b>" + score.score() + "</b> · " + escape(row.path("title").asText())
                + "\n" + escape(row.path("company").asText())
                + (location.isBlank() ? "" : " · " + escape(location))
                + "\n\n" + escape(score.summary())
                + "\n\n" + escape(row.path("url").asText())
                + "\n<i>" + escape(row.path("source").asText()) + " · " + escape(score.verdict()) + "</i>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String truncate(String value, int limit) {
        return value.length() <= limit ? value : value.substring(0, limit);
    }
}