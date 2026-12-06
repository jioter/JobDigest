package dev.jobdigest.config;

import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AppConfigTest {
    @Test
    void readsAllVacancyVendorsFromOneSourceListAndLoadsSecretsFromEnvironment() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("""
                {
                  "include": ["java"],
                  "excludeInTitle": ["junior"],
                  "sources": [
                    {"type":"rss", "name":"feed", "url":"https://example.test/rss"},
                    {"type":"remoteok", "enabled":false}
                  ],
                  "minScore": 75,
                  "maxScoredPerRun": 10
                }
                """);
        Map<String, String> environment = Map.of(
                Constants.SUPABASE_URL, "https://db.example.test/",
                Constants.SUPABASE_SERVICE_KEY, "database-key",
                Constants.GEMINI_API_KEY, "gemini-key",
                Constants.TELEGRAM_BOT_TOKEN, "telegram-token",
                Constants.TELEGRAM_CHAT_ID, "chat-id");

        AppConfig config = AppConfig.from(sourceConfig, environment, "candidate CV");

        assertEquals(2, config.sources().size());
        assertEquals("rss", config.sources().getFirst().type());
        assertFalse(config.sources().getLast().enabled());
        assertEquals("https://db.example.test", config.supabaseUrl());
        assertEquals("candidate CV", config.candidateCv());
        assertEquals(75, config.minScore());
    }
}