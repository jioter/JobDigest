package dev.jobdigest.integration;

import dev.jobdigest.domain.JobScore;
import dev.jobdigest.integration.gemini.GeminiQuotaExceededException;
import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HybridJobScorerTest {
    @Test
    void refinesOnlyTheHighestLocalMatchesAndKeepsLocalScoresForTheRest() throws Exception {
        var rows = Json.MAPPER.readTree("""
                [
                  {"id":1,"title":"Java Engineer","description":"Spring Boot, PostgreSQL, AWS"},
                  {"id":2,"title":"Java Developer","description":"AWS"},
                  {"id":3,"title":"Product Designer","description":"Design collaboration"}
                ]
                """);
        List<Long> refinedIds = new ArrayList<>();

        JobScorer gemini = (cv, jobs) -> {
            jobs.forEach(job -> refinedIds.add(job.path("id").asLong()));
            return Map.of(1L, new JobScore(95, "apply", "Gemini refinement"));
        };

        HybridJobScorer scorer = new HybridJobScorer(new LocalJobScorer(), gemini, 1);

        Map<Long, JobScore> scores = scorer.scoreBatch("Java, Spring Boot, PostgreSQL, AWS", List.of(
                rows.get(0), rows.get(1), rows.get(2)));

        assertEquals(List.of(1L), refinedIds);
        assertEquals(3, scores.size());
        assertEquals(95, scores.get(1L).score());
        assertEquals(30, scores.get(2L).score());
        assertEquals(0, scores.get(3L).score());
    }

    @Test
    void usesLocalScoresWhenGeminiFails() throws Exception {
        var row = Json.MAPPER.readTree("""
                {"id":7,"title":"Java Engineer","description":"Spring"}
                """);

        JobScorer gemini = (cv, jobs) -> {
            throw new GeminiQuotaExceededException("quota reached");
        };

        HybridJobScorer scorer = new HybridJobScorer(new LocalJobScorer(), gemini, 5);

        Map<Long, JobScore> scores = scorer.scoreBatch("Java Spring", List.of(row));

        assertEquals(30, scores.get(7L).score());
        assertTrue(scores.get(7L).summary().startsWith("Local CV term overlap"));
    }

    @Test
    void skipsGeminiWhenRefinementLimitIsZero() throws Exception {
        var row = Json.MAPPER.readTree("""
                {"id":9,"title":"Java Engineer","description":"Spring"}
                """);
        JobScorer gemini = (cv, jobs) -> {
            throw new AssertionError("Gemini should be disabled");
        };

        HybridJobScorer scorer = new HybridJobScorer(new LocalJobScorer(), gemini, 0);

        Map<Long, JobScore> scores = scorer.scoreBatch("Java Spring", List.of(row));

        assertEquals(30, scores.get(9L).score());
    }
}