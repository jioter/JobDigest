package dev.jobdigest.config;

import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppConfigTest {
    @Test
    void readsAllVacancyVendorsFromOneSourceListAndLoadsSecretsFromEnvironment() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("""
                {
                  "include": ["java"],
                  "excludeInTitle": ["junior"],
                  "preferredTerms": ["Figma", "design systems"],
                  "sources": [
                    {"type":"rss", "name":"feed", "url":"https://example.test/rss"},
                    {"type":"remoteok", "enabled":false}
                  ],
                  "minScore": 75,
                  "maxScoredPerRun": 10,
                  "maxGeminiPerRun": 3
                }
                """);
        Map<String, String> environment = environment();

        AppConfig config = AppConfig.from(sourceConfig, environment, "candidate CV");

        assertEquals(2, config.sources().size());
        assertEquals("rss", config.sources().getFirst().type());
        assertFalse(config.sources().getLast().enabled());
        assertEquals("https://db.example.test", config.supabaseUrl());
        assertEquals("candidate CV", config.candidateCv());
        assertEquals(List.of("Figma", "design systems"), config.preferredTerms());
        assertEquals(75, config.minScore());
        assertEquals(3, config.maxGeminiPerRun());
    }

    @Test
    void defaultsGeminiLimitWhenItIsNotConfigured() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("{\"sources\":[]}");

        AppConfig config = AppConfig.from(sourceConfig, environment(), "candidate CV");

        assertEquals(Constants.DEFAULT_MAX_GEMINI_PER_RUN, config.maxGeminiPerRun());
        assertEquals(List.of(), config.preferredTerms());
    }

    @Test
    void rejectsNegativeGeminiLimit() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("""
                {"sources":[],"maxGeminiPerRun":-1}
                """);

        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.from(sourceConfig, Map.of(), "candidate CV"));
    }

    private static Map<String, String> environment() {
        return Map.of(
                Constants.SUPABASE_URL, "https://db.example.test/",
                Constants.SUPABASE_SERVICE_KEY, "database-key",
                Constants.GEMINI_API_KEY, "gemini-key",
                Constants.TELEGRAM_BOT_TOKEN, "telegram-token",
                Constants.TELEGRAM_CHAT_ID, "chat-id");
    }
}