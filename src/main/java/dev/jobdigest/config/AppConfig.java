package dev.jobdigest.config;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.util.Json;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record AppConfig(
        String candidateCv,
        List<String> includedTerms,
        List<String> excludedTitleTerms,
        List<String> preferredTerms,
        List<SourceDefinition> sources,
        int minScore,
        int maxScoredPerRun,
        int maxGeminiPerRun,
        String geminiApiKey,
        String geminiModel,
        String geminiThinking,
        String geminiApiBaseUrl,
        String supabaseUrl,
        String supabaseServiceKey,
        String telegramBotToken,
        String telegramChatId) {

    public AppConfig {
        includedTerms = List.copyOf(includedTerms);
        excludedTitleTerms = List.copyOf(excludedTitleTerms);
        preferredTerms = List.copyOf(preferredTerms);
        sources = List.copyOf(sources);
    }

    public static AppConfig load() throws IOException {
        Map<String, String> environment = System.getenv();
        Path configPath = Path.of(valueOrDefault(environment, Constants.SOURCES_CONFIG_PATH, Constants.DEFAULT_SOURCES_CONFIG_PATH));
        JsonNode sourceConfig = Json.MAPPER.readTree(Files.readString(configPath));
        return from(sourceConfig, environment, required(environment, Constants.CV_TEXT));
    }

    static AppConfig from(JsonNode sourceConfig, Map<String, String> environment, String candidateCv) {
        JsonNode sourcesNode = sourceConfig.path("sources");
        if (!sourcesNode.isArray()) {
            throw new IllegalArgumentException("Configuration must contain a sources array");
        }

        List<SourceDefinition> sources = new ArrayList<>();
        for (JsonNode node : sourcesNode) {
            String type = node.path("type").asText("").trim().toLowerCase(Locale.ROOT);
            if (type.isEmpty()) throw new IllegalArgumentException("Each source must define a type");
            sources.add(new SourceDefinition(type, node.path("name").asText(""),
                    node.path("url").asText(""), node.path("enabled").asBoolean(true)));
        }

        int minScore = sourceConfig.path("minScore").asInt(Constants.DEFAULT_MIN_SCORE);
        int maxScoredPerRun = sourceConfig.path("maxScoredPerRun")
                .asInt(Constants.DEFAULT_MAX_SCORED_PER_RUN);
        int maxGeminiPerRun = sourceConfig.path("maxGeminiPerRun")
                .asInt(Constants.DEFAULT_MAX_GEMINI_PER_RUN);

        if (minScore < 0 || minScore > 100) {
            throw new IllegalArgumentException("minScore must be between 0 and 100");
        }
        if (maxScoredPerRun < 1) {
            throw new IllegalArgumentException("maxScoredPerRun must be greater than zero");
        }
        if (maxGeminiPerRun < 0) {
            throw new IllegalArgumentException("maxGeminiPerRun must not be negative");
        }

        String supabaseUrl = required(environment, Constants.SUPABASE_URL).replaceAll("/+$", "");
        return new AppConfig(candidateCv, strings(sourceConfig.path("include")),
                strings(sourceConfig.path("excludeInTitle")),
                strings(sourceConfig.path("preferredTerms")),
                sources, minScore, maxScoredPerRun, maxGeminiPerRun,
                required(environment, Constants.GEMINI_API_KEY),
                valueOrDefault(environment, Constants.GEMINI_MODEL, Constants.DEFAULT_GEMINI_MODEL),
                valueOrDefault(environment, Constants.GEMINI_THINKING, Constants.DEFAULT_GEMINI_THINKING),
                valueOrDefault(environment, Constants.GEMINI_API_BASE_URL, Constants.DEFAULT_GEMINI_API_BASE_URL).replaceAll("/+$", ""),
                supabaseUrl, required(environment, Constants.SUPABASE_SERVICE_KEY),
                required(environment, Constants.TELEGRAM_BOT_TOKEN),
                required(environment, Constants.TELEGRAM_CHAT_ID));
    }

    private static List<String> strings(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node.isArray()) node.forEach(value -> values.add(value.asText()));
        return values;
    }

    private static String required(Map<String, String> environment, String name) {
        String value = environment.get(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing env var: " + name);
        return value;
    }

    private static String valueOrDefault(Map<String, String> environment, String name, String defaultValue) {
        String value = environment.get(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}