package dev.jobdigest.integration;

import dev.jobdigest.client.ApiClient;
import dev.jobdigest.domain.JobScore;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeminiScorerTest {
    private final ApiClient apiClient = new ApiClient();

    @Test
    void parsesResultsAndClampsScores() throws Exception {
        String response = """
                {"results":[{"id":7,"score":120,"verdict":"apply","summary":"Good fit"}]}
                """;

        var result = GeminiScorer.parseResults(response, Set.of(7L), apiClient);

        assertEquals(new JobScore(100, "apply", "Good fit"), result.get(7L));
    }

    @Test
    void rejectsUnknownAndDuplicateIds() {
        String unknownId = "{\"results\":[{\"id\":8,\"score\":80}]}";
        String duplicateId = "{\"results\":[{\"id\":7},{\"id\":7}]}";

        assertThrows(IllegalArgumentException.class,
                () -> GeminiScorer.parseResults(unknownId, Set.of(7L), apiClient));
        assertThrows(IllegalArgumentException.class,
                () -> GeminiScorer.parseResults(duplicateId, Set.of(7L), apiClient));
    }
}