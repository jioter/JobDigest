package dev.jobdigest.integration.gemini;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.client.ApiClient;
import dev.jobdigest.domain.JobScore;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class GeminiScoreResponseParser {
    private static final int SUMMARY_LIMIT = 500;
    private static final Set<String> VERDICTS = Set.of("apply", "maybe", "skip");

    private GeminiScoreResponseParser() {}

    public static Map<Long, JobScore> parse(String text, Set<Long> expectedIds, ApiClient apiClient) throws IOException {
        JsonNode response = apiClient.readTree(text);
        JsonNode resultList = response.path("results");
        if (!resultList.isArray()) {
            throw new IllegalArgumentException("Response is missing results array");
        }

        Map<Long, JobScore> results = new LinkedHashMap<>();
        for (JsonNode result : resultList) {
            long id = parseJobId(result, expectedIds, results);
            int score = parseScore(result, id);
            validateVerdict(result, id);
            String summary = parseSummary(result, id);
            results.put(id, new JobScore(score, JobScore.verdictForScore(score), summary));
        }

        if (results.size() != expectedIds.size()) {
            throw new IllegalArgumentException("Response is missing one or more requested job results");
        }
        return results;
    }

    private static long parseJobId(JsonNode result, Set<Long> expectedIds, Map<Long, JobScore> parsedResults) {
        JsonNode idNode = result.path("id");
        if (!idNode.isIntegralNumber() || !idNode.canConvertToLong()) {
            throw new IllegalArgumentException("Response contains an invalid job id");
        }

        long id = idNode.longValue();
        if (!expectedIds.contains(id) || parsedResults.containsKey(id)) {
            throw new IllegalArgumentException("Response contains invalid or duplicate job id: " + id);
        }
        return id;
    }

    private static int parseScore(JsonNode result, long id) {
        JsonNode scoreNode = result.path("score");
        if (!scoreNode.isIntegralNumber() || !scoreNode.canConvertToInt()) {
            throw new IllegalArgumentException("Response contains an invalid score for job id: " + id);
        }

        int score = scoreNode.intValue();
        if (score < 0 || score > JobScore.MAX_SCORE) {
            throw new IllegalArgumentException("Response score is out of range for job id: " + id);
        }
        return score;
    }

    private static void validateVerdict(JsonNode result, long id) {
        JsonNode verdictNode = result.path("verdict");
        if (!verdictNode.isTextual()
                || !VERDICTS.contains(verdictNode.textValue().trim().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Response contains an invalid verdict for job id: " + id);
        }
    }

    private static String parseSummary(JsonNode result, long id) {
        JsonNode summaryNode = result.path("summary");
        if (!summaryNode.isTextual()) {
            throw new IllegalArgumentException("Response contains an invalid summary for job id: " + id);
        }

        String summary = normalizeSummary(summaryNode.textValue());
        if (summary.isBlank()) {
            throw new IllegalArgumentException("Response contains an empty summary for job id: " + id);
        }
        return summary;
    }

    private static String normalizeSummary(String summary) {
        String normalized = summary.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").trim();
        int codePoints = normalized.codePointCount(0, normalized.length());
        if (codePoints <= SUMMARY_LIMIT) return normalized;

        int end = normalized.offsetByCodePoints(0, SUMMARY_LIMIT - 1);
        return normalized.substring(0, end) + "…";
    }
}