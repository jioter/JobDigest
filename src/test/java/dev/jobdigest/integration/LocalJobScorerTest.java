package dev.jobdigest.integration;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalJobScorerTest {
    private final LocalJobScorer scorer = new LocalJobScorer();

    @Test
    void scoresCaseInsensitiveCvTermsAndWeightsTitleMatchesMoreHeavily() throws Exception {
        var jobs = Json.MAPPER.readTree("""
                [
                  {"id":1,"title":"Java Engineer","description":"Spring Boot, PostgreSQL, AWS"},
                  {"id":2,"title":"Product Designer","description":"Design collaboration"},
                  {"id":3,"title":"Product Designer","description":"Java"}
                ]
                """);

        var scores = scorer.scoreBatch("Java, Spring Boot, PostgreSQL, AWS; experienced engineer", List.of(
                jobs.get(0), jobs.get(1), jobs.get(2)));

        assertEquals(60, scores.get(1L).score());
        assertEquals("maybe", scores.get(1L).verdict());
        assertTrue(scores.get(1L).summary().contains("java"));
        assertEquals(0, scores.get(2L).score());
        assertEquals("skip", scores.get(2L).verdict());
        assertEquals(10, scores.get(3L).score());
        assertTrue(scores.get(1L).score() > scores.get(3L).score());
    }

    @Test
    void repeatedTermsDoNotInflateTheScore() throws Exception {
        var job = Json.MAPPER.readTree("""
                {"id":4,"title":"Java Java Engineer","description":"Spring Spring Spring"}
                """);

        var scores = scorer.scoreBatch("Java Java Java Spring Spring", List.of(job));

        assertEquals(30, scores.get(4L).score());
    }

    @Test
    void genericKeywordOverlapDoesNotQualifyAsASoftwareEngineeringMatch() throws Exception {
        var job = Json.MAPPER.readTree("""
                {"id":5,"title":"Sr. UX Engineer","description":"Technical data AI-assisted build code practices with other teams; design systems, prototypes, accessibility, research, user testing, and collaboration"}
                """);

        var scores = scorer.scoreBatch(
                "technical data AI assisted build code practices other design systems prototypes accessibility research user testing collaboration",
                List.of(job));

        assertTrue(scores.get(5L).score() < 40);
    }

    @Test
    void configuredPreferredTermsCanMakeDesignRolesStrongMatches() throws Exception {
        var job = Json.MAPPER.readTree("""
                {"id":6,"title":"Senior UX Designer","description":"Figma design systems prototyping accessibility user research"}
                """);
        LocalJobScorer designScorer = new LocalJobScorer(
                List.of("Figma", "design systems", "prototyping", "accessibility", "user research"));

        var scores = designScorer.scoreBatch(
                "Figma design systems prototyping accessibility user research", List.of(job));

        assertEquals(70, scores.get(6L).score());
        assertEquals("apply", scores.get(6L).verdict());
    }

    @Test
    void scoresLargeBatchOfRepetitiveDescriptionsWithinReasonableTime() {
        String repeatedSkills = String.join(" ", Collections.nCopies(100,
                "Java Spring Kotlin PostgreSQL AWS"));
        List<JsonNode> jobs = new ArrayList<>();
        IntStream.range(0, 1_000).forEach(id -> jobs.add(Json.MAPPER.createObjectNode()
                .put("id", id)
                .put("title", "Java Engineer")
                .put("description", repeatedSkills)));

        var scores = assertTimeout(Duration.ofSeconds(10),
                () -> scorer.scoreBatch("Java Spring Kotlin PostgreSQL AWS", jobs));

        assertEquals(1_000, scores.size());
        assertEquals(70, scores.get(0L).score());
        assertEquals(70, scores.get(999L).score());
    }
}