package dev.jobdigest.integration.supabase;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.domain.Job;

import java.util.List;
import java.util.Map;

public interface JobRepository {
    int insertNew(List<Job> jobs) throws Exception;

    List<JsonNode> unscored(int limit) throws Exception;

    void update(long id, Map<String, Object> values) throws Exception;
}