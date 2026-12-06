package jobdigest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jobdigest.Gemini;
import jobdigest.Net;

import java.net.URI;
import java.net.http.HttpRequest;

final class Telegram {
    private final String TELEGRAM_BOT_TOKEN = Net.env("TELEGRAM_BOT_TOKEN");
    private final String TELEGRAM_CHAT_ID = Net.env("TELEGRAM_CHAT_ID");

    void send(String html) throws Exception {
        var node = requestBody(html);

        var response = Net.send(HttpRequest.newBuilder(URI.create("https://api.telegram.org/bot" + TELEGRAM_BOT_TOKEN + "/sendMessage"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(node.toString())));

        // Never put the URL in errors: it contains the bot token.
        if (response.statusCode() / 100 != 2) throw new RuntimeException("Telegram HTTP " + response.statusCode() + ": " + response.body());
    }

    private ObjectNode requestBody(String html) {
        ObjectNode node = Net.M.createObjectNode();
        node.put("chat_id", TELEGRAM_CHAT_ID);
        node.put("text", html.length() > 4000 ? html.substring(0, 4000) : html);
        node.put("parse_mode", "HTML");
        node.put("disable_web_page_preview", true);
        return node;
    }

    static String format(JsonNode row, Gemini.Result result) {
        String icon = result.score() >= 85 ? "🟢" : "🟡";
        return icon + " <b>" + result.score() + "</b> · " + esc(row.path("title").asText())
                + "\n" + esc(row.path("company").asText())
                + (row.path("location").asText().isBlank() ? "" : " · " + esc(row.path("location").asText()))
                + "\n\n" + esc(result.summary())
                + "\n\n" + esc(row.path("url").asText())
                + "\n<i>" + esc(row.path("source").asText()) + " · " + esc(result.verdict()) + "</i>";
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}