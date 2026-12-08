package dev.jobdigest.integration.supabase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.AppConfig;
import dev.jobdigest.config.Constants;
import dev.jobdigest.domain.Job;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class SupabaseJobRepository implements JobRepository {
    private final ApiClient apiClient;
    private final String baseUrl;
    private final String serviceKey;

    public SupabaseJobRepository(ApiClient apiClient, AppConfig config) {
        this.apiClient = apiClient;
        this.baseUrl = config.supabaseUrl();
        this.serviceKey = config.supabaseServiceKey();
    }

    @Override
    public int insertNew(List<Job> jobs) throws Exception {
        int created = 0;
        for (int start = 0; start < jobs.size(); start += Constants.JOBS_PER_DATABASE_BATCH) {

            ArrayNode batch = apiClient.objectMapper().createArrayNode();
            for (Job job : jobs.subList(start, Math.min(start + Constants.JOBS_PER_DATABASE_BATCH, jobs.size()))) {
                ObjectNode row = batch.addObject();
                row.put("uid", job.uid());
                row.put("source", job.source());
                row.put("title", job.title());
                row.put("company", job.company());
                row.put("url", job.url());
                row.put("location", job.location());
                row.put("description", job.description());
                row.put("published_at", job.publishedAt());
            }

            String response = call("POST", "/rest/v1/jobs?on_conflict=uid", batch.toString(),
                    "resolution=ignore-duplicates,return=representation");

            created += apiClient.readTree(response).size();
        }
        return created;
    }

    @Override
    public List<JsonNode> unscored(int limit) throws Exception {
        String path = "/rest/v1/jobs?score=is.null&order=id.desc&limit=" + limit
                + "&select=id,title,company,url,location,description,source";

        JsonNode response = apiClient.readTree(call("GET", path, null, null));

        if (!response.isArray()) throw new IOException("Supabase returned an invalid jobs response");

        List<JsonNode> rows = new ArrayList<>();
        response.forEach(rows::add);
        return rows;
    }

    @Override
    public void update(long id, Map<String, Object> values) throws Exception {
        String body = apiClient.objectMapper().writeValueAsString(values);

        call("PATCH", "/rest/v1/jobs?id=eq." + id, body, "return=minimal");
    }

    private String call(String method, String path, String body, String prefer) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("apikey", serviceKey)
                .header("Content-Type", Constants.JSON_CONTENT_TYPE);

        if (serviceKey.startsWith("eyJ")) request.header("Authorization", "Bearer " + serviceKey);

        if (prefer != null) request.header("Prefer", prefer);

        request.method(method, body == null ?
                  HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));

        HttpResponse<String> response = apiClient.send(request);

        if (response.statusCode() / 100 != 2) {
            throw new IOException("Supabase " + method + " returned HTTP " + response.statusCode());
        }

        return response.body();
    }
}