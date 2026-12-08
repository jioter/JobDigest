package dev.jobdigest.integration;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.domain.JobScore;
import dev.jobdigest.integration.telegram.TelegramNotifier;
import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TelegramNotifierTest {

    @Test
    void formattedMessageEscapesUserSuppliedHtml() throws Exception {
        JsonNode job = Json.MAPPER.readTree("""
                {"title":"<Developer>","company":"A&B","location":"Remote", "url":"https://example.test",
                 "source":"rss-feed"}
                """);

        String message = TelegramNotifier.format(job, new JobScore(90, "apply", "<Good fit>"));

        assertTrue(message.contains("&lt;Developer&gt;"));
        assertTrue(message.contains("A&amp;B"));
        assertTrue(message.contains("&lt;Good fit&gt;"));
    }
}