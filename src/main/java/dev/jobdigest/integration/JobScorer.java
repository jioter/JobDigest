package dev.jobdigest.integration;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.domain.JobScore;

import java.util.List;
import java.util.Map;

public interface JobScorer {
    Map<Long, JobScore> scoreBatch(String candidateCv, List<JsonNode> jobs) throws Exception;
}