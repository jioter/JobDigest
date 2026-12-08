package dev.jobdigest.integration;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.domain.JobScore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HybridJobScorer implements JobScorer {
    private static final Logger LOGGER = LoggerFactory.getLogger(HybridJobScorer.class);

    private final JobScorer localScorer;
    private final JobScorer geminiScorer;
    private final int maxGeminiPerRun;

    public HybridJobScorer(JobScorer localScorer, JobScorer geminiScorer, int maxGeminiPerRun) {
        if (maxGeminiPerRun < 0) {
            throw new IllegalArgumentException("maxGeminiPerRun must not be negative");
        }
        this.localScorer = localScorer;
        this.geminiScorer = geminiScorer;
        this.maxGeminiPerRun = maxGeminiPerRun;
    }

    @Override
    public Map<Long, JobScore> scoreBatch(String candidateCv, List<JsonNode> jobs) throws Exception {
        Map<Long, JobScore> scores = new LinkedHashMap<>(localScorer.scoreBatch(candidateCv, jobs));
        if (maxGeminiPerRun == 0) return scores;

        List<JsonNode> shortlist = selectGeminiShortlist(jobs, scores);
        if (shortlist.isEmpty()) return scores;

        LOGGER.info("Locally scored {} vacancies; refining {} with Gemini", jobs.size(), shortlist.size());
        try {
            scores.putAll(geminiScorer.scoreBatch(candidateCv, shortlist));
        } catch (InterruptedException exception) {
            throw exception;
        } catch (Exception exception) {
            LOGGER.warn("Gemini refinement failed; using local scores ({})", exception.getClass().getSimpleName());
        }
        return scores;
    }

    private List<JsonNode> selectGeminiShortlist(List<JsonNode> jobs, Map<Long, JobScore> scores) {
        List<JsonNode> shortlist = new ArrayList<>();
        for (JsonNode job : jobs) {
            JobScore score = scoreFor(job, scores);
            if (score != null && score.score() > 0) shortlist.add(job);
        }

        shortlist.sort(Comparator.comparingInt((JsonNode job) -> scoreFor(job, scores).score()).reversed());
        return shortlist.size() <= maxGeminiPerRun
                ? shortlist
                : new ArrayList<>(shortlist.subList(0, maxGeminiPerRun));
    }

    private static JobScore scoreFor(JsonNode job, Map<Long, JobScore> scores) {
        return scores.get(job.path("id").asLong(-1));
    }
}