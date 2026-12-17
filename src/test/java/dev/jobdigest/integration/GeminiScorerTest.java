package dev.jobdigest.integration;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.AppConfig;
import dev.jobdigest.domain.JobScore;
import dev.jobdigest.integration.gemini.GeminiQuotaExceededException;
import dev.jobdigest.integration.gemini.GeminiScoreResponseParser;
import dev.jobdigest.integration.gemini.GeminiScorer;
import dev.jobdigest.test.MockHttpServer;
import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiScorerTest {
    private final ApiClient apiClient = new ApiClient();

    @Test
    void parsesResultsDerivesVerdictAndNormalizesSummary() throws Exception {
        String response = """
                {"results":[{"id":7,"score":80,"verdict":"skip","summary":" Good\\n fit "}]}
                """;

        var result = GeminiScoreResponseParser.parse(response, Set.of(7L), apiClient);

        assertEquals(new JobScore(80, "apply", "Good fit"), result.get(7L));
    }

    @Test
    void rejectsUnknownAndDuplicateIds() {
        String unknownId = "{\"results\":[{\"id\":8,\"score\":80,\"verdict\":\"apply\",\"summary\":\"Good\"}]}";
        String validResult = "{\"id\":7,\"score\":80,\"verdict\":\"apply\",\"summary\":\"Good\"}";
        String duplicateId = "{\"results\":[" + validResult + "," + validResult + "]}";

        assertThrows(IllegalArgumentException.class,
                () -> GeminiScoreResponseParser.parse(unknownId, Set.of(7L), apiClient));
        assertThrows(IllegalArgumentException.class,
                () -> GeminiScoreResponseParser.parse(duplicateId, Set.of(7L), apiClient));
    }

    @Test
    void rejectsMissingResultsAndInvalidScores() {
        String missingResult = "{\"results\":[]}";
        String scoreTooHigh = "{\"results\":[{\"id\":7,\"score\":101,\"verdict\":\"apply\",\"summary\":\"Good\"}]}";
        String fractionalScore = "{\"results\":[{\"id\":7,\"score\":70.5,\"verdict\":\"apply\",\"summary\":\"Good\"}]}";

        assertThrows(IllegalArgumentException.class,
                () -> GeminiScoreResponseParser.parse(missingResult, Set.of(7L), apiClient));
        assertThrows(IllegalArgumentException.class,
                () -> GeminiScoreResponseParser.parse(scoreTooHigh, Set.of(7L), apiClient));
        assertThrows(IllegalArgumentException.class,
                () -> GeminiScoreResponseParser.parse(fractionalScore, Set.of(7L), apiClient));
    }

    @Test
    void rejectsInvalidVerdictsAndBlankSummaries() {
        String invalidVerdict = "{\"results\":[{\"id\":7,\"score\":80,\"verdict\":\"ignore\",\"summary\":\"Good\"}]}";
        String blankSummary = "{\"results\":[{\"id\":7,\"score\":80,\"verdict\":\"apply\",\"summary\":\" \\n \"}]}";

        assertThrows(IllegalArgumentException.class,
                () -> GeminiScoreResponseParser.parse(invalidVerdict, Set.of(7L), apiClient));
        assertThrows(IllegalArgumentException.class,
                () -> GeminiScoreResponseParser.parse(blankSummary, Set.of(7L), apiClient));
    }

    @Test
    void truncatesLongSummariesToTheConfiguredBound() throws Exception {
        String response = apiClient.objectMapper().writeValueAsString(Map.of("results", new Object[]{
                Map.of("id", 7, "score", 40, "verdict", "maybe", "summary", "x".repeat(600))}));

        JobScore score = GeminiScoreResponseParser.parse(response, Set.of(7L), apiClient).get(7L);

        assertEquals(500, score.summary().codePointCount(0, score.summary().length()));
        assertTrue(score.summary().endsWith("…"));
    }

    @Test
    void promptsForCandidateFitAcrossJobTypesInsteadOfKeywordOverlap() throws Exception {
        AtomicReference<String> requestBody = new AtomicReference<>();
        try (MockHttpServer server = new MockHttpServer()) {
            server.createContext("/", exchange -> {
                requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                MockHttpServer.respond(exchange, 200, """
                        {"candidates":[{"content":{"parts":[{"text":"{\\"results\\":[{\\"id\\":7,\\"score\\":65,\\"verdict\\":\\"maybe\\",\\"summary\\":\\"UX-focused role\\"}]}"}]}}]}
                        """);
            });
            server.start();

            AppConfig config = new AppConfig("private CV", List.of(), List.of(), List.of(), List.of(), List.of(), 70, 1, 1,
                    "api-key", "gemini-test", "LOW", server.url("/models"),
                    "https://supabase.example", "service-key", "bot-token", "chat-id");
            new GeminiScorer(apiClient, config).scoreBatch("private CV",
                    List.of(Json.MAPPER.readTree("{\"id\":7,\"title\":\"Sr. UX Engineer\"}")));

            String systemPrompt = apiClient.readTree(requestBody.get())
                    .at("/systemInstruction/parts/0/text").asText();
            assertEquals(1024, apiClient.readTree(requestBody.get())
                    .at("/generationConfig/maxOutputTokens").asInt());
            assertTrue(systemPrompt.contains("candidate's actual skills and experience"));
            assertTrue(systemPrompt.contains("raw keyword overlap"));
            assertTrue(systemPrompt.contains("design, UX, or other specialist role"));
            assertFalse(systemPrompt.contains("prioritizes hands-on software-engineering roles"));
        }
    }

    @Test
    void doesNotIncludeGeminiErrorBodiesInExceptions() throws Exception {
        String sensitiveResponse = "sensitive provider response";
        AtomicInteger requestCount = new AtomicInteger();
        try (MockHttpServer server = new MockHttpServer()) {
            server.createContext("/", exchange -> {
                int status = requestCount.getAndIncrement() == 0 ? 500 : 429;
                String body = "{\"error\":{\"message\":\"" + sensitiveResponse + "\"}}";
                MockHttpServer.respond(exchange, status, body);
            });
            server.start();

            AppConfig config = new AppConfig("private CV", List.of(), List.of(), List.of(), List.of(), List.of(), 70, 1, 1,
                    "api-key", "gemini-test", "LOW",
                    server.url("/models"),
                    "https://supabase.example", "service-key", "bot-token", "chat-id");
            GeminiScorer scorer = new GeminiScorer(apiClient, config);
            List<JsonNode> jobs = List.of(Json.MAPPER.readTree("{\"id\":7}"));

            IOException httpFailure = assertThrows(IOException.class,
                    () -> scorer.scoreBatch("private CV", jobs));
            assertTrue(httpFailure.getMessage().contains("500"));
            assertFalse(httpFailure.getMessage().contains(sensitiveResponse));

            GeminiQuotaExceededException quotaFailure = assertThrows(GeminiQuotaExceededException.class,
                    () -> scorer.scoreBatch("private CV", jobs));
            assertEquals("Gemini quota limit reached", quotaFailure.getMessage());
            assertFalse(quotaFailure.getMessage().contains(sensitiveResponse));
        }
    }
}