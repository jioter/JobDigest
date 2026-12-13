package dev.jobdigest.config;

import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {
    @Test
    void readsAllVacancyVendorsFromOneSourceListAndLoadsSecretsFromEnvironment() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("""
                {
                  "sources": [
                    {"type":"rss", "name":"feed", "url":"https://example.test/rss",
                     "locations":["Ukraine", "Global remote"]},
                    {"type":"remoteok", "enabled":false}
                  ],
                  "minScore": 75,
                  "maxScoredPerRun": 10,
                  "maxGeminiPerRun": 3
                }
                """);

        Properties filtersConfig = new Properties();
        filtersConfig.setProperty("include", "java, spring");
        filtersConfig.setProperty("excludeInTitle", "junior");
        filtersConfig.setProperty("preferredTerms", "Figma, design systems");
        filtersConfig.setProperty("locations", "Global remote, Ukraine");

        Map<String, String> environment = environment();

        AppConfig config = AppConfig.from(sourceConfig, filtersConfig, environment, "candidate CV");

        assertEquals(2, config.sources().size());
        assertEquals("rss", config.sources().getFirst().type());
        assertEquals(List.of("Ukraine", "Global remote"), config.sources().getFirst().locations());
        assertFalse(config.sources().getLast().enabled());
        assertEquals(List.of(), config.sources().getLast().locations());
        assertEquals("https://db.example.test", config.supabaseUrl());
        assertEquals("candidate CV", config.candidateCv());
        assertEquals(List.of("java", "spring"), config.includedTerms());
        assertEquals(List.of("junior"), config.excludedTitleTerms());
        assertEquals(List.of("Figma", "design systems"), config.preferredTerms());
        assertEquals(List.of("Global remote", "Ukraine"), config.selectedLocations());
        assertEquals(75, config.minScore());
        assertEquals(3, config.maxGeminiPerRun());
    }

    @Test
    void defaultsGeminiLimitWhenItIsNotConfigured() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("{\"sources\":[{\"type\":\"rss\",\"locations\":[\"Ukraine\"]}]}");

        AppConfig config = AppConfig.from(sourceConfig, new Properties(), environment(), "candidate CV");

        assertEquals(Constants.DEFAULT_MAX_GEMINI_PER_RUN, config.maxGeminiPerRun());
        assertEquals(List.of(), config.includedTerms());
        assertEquals(List.of(), config.excludedTitleTerms());
        assertEquals(List.of(), config.preferredTerms());
        assertEquals(List.of(), config.selectedLocations());
    }

    @Test
    void rejectsSelectedLocationsNotDeclaredByAnySource() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("{\"sources\":[{\"type\":\"rss\",\"locations\":[\"Ukraine\"]}]}");
        Properties filtersConfig = new Properties();
        filtersConfig.setProperty("locations", "Europe");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> AppConfig.from(sourceConfig, filtersConfig, environment(), "candidate CV"));

        assertTrue(exception.getMessage().contains("Supported locations: Ukraine"));
    }

    @Test
    void sourceLocationSelectionMatchesCaseInsensitivelyAndSupportsMultipleLocations() {
        SourceDefinition source = new SourceDefinition("rss", "feed", "", true,
                List.of("Ukraine", "Global remote"));

        assertTrue(source.matchesAnyLocation(List.of("global remote")));
        assertFalse(source.matchesAnyLocation(List.of("Europe")));
    }

    @Test
    void rejectsNegativeGeminiLimit() throws Exception {
        var sourceConfig = Json.MAPPER.readTree("""
                {"sources":[{"type":"rss","locations":["Ukraine"]}],"maxGeminiPerRun":-1}
                """);

        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.from(sourceConfig, new Properties(), Map.of(), "candidate CV"));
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