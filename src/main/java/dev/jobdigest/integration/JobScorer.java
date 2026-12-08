package dev.jobdigest.integration;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.domain.JobScore;

import java.util.List;
import java.util.Map;

public interface JobScorer {
    /** Returns one score per supplied job, keyed by its database ID. */
    Map<Long, JobScore> scoreBatch(String candidateCv, List<JsonNode> jobs) throws Exception;
}