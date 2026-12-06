package dev.jobdigest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.List;
import java.util.Map;

final class Supabase {
    private final String SUPRABASE_URL = Net.env("SUPABASE_URL").replaceAll("/+$", "");
    private final String SUPRABASE_KEY = Net.env("SUPABASE_SERVICE_KEY");

    /** Inserts jobs, silently skipping ones already stored. Returns number of NEW rows. */
    int insertNew(List<Job> jobs) throws Exception {
        int created = 0;
        for (int i = 0; i < jobs.size(); i += 50) {
            ArrayNode arr = Net.M.createArrayNode();
            for (Job job : jobs.subList(i, Math.min(i + 50, jobs.size()))) {
                ObjectNode object = arr.addObject();
                object.put("uid", job.uid());
                object.put("source", job.source());
                object.put("title", job.title());
                object.put("company", job.company());
                object.put("url", job.url());
                object.put("location", job.location());
                object.put("description", job.description());
                object.put("published_at", job.publishedAt());
            }
            String body = call("POST", "/rest/v1/jobs?on_conflict=uid", arr.toString(),
                    "resolution=ignore-duplicates,return=representation");
            created += Net.json(body).size();
        }
        return created;
    }

    /** Newest unscored jobs first; leftovers are picked up on the next run. */
    JsonNode unscored(int limit) throws Exception {
        String body = call("GET",
                "/rest/v1/jobs?score=is.null&order=id.desc&limit=" + limit
                        + "&select=id,title,company,url,location,description,source", null, null);
        return Net.json(body);
    }

    void update(long id, Map<String, Object> patch) throws Exception {
        call("PATCH", "/rest/v1/jobs?id=eq." + id, Net.M.writeValueAsString(patch), "return=minimal");
    }

    private String call(String method, String path, String body, String prefer) throws Exception {
        var b = HttpRequest.newBuilder(URI.create(SUPRABASE_URL + path))
                .header("apikey", SUPRABASE_KEY)
                .header("Content-Type", "application/json");
        if (SUPRABASE_KEY.startsWith("eyJ")) b.header("Authorization", "Bearer " + SUPRABASE_KEY); // legacy JWT-style key
        if (prefer != null) b.header("Prefer", prefer);
        b.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        var r = Net.send(b);
        if (r.statusCode() / 100 != 2)
            throw new RuntimeException("Supabase " + method + " " + path.split("\\?")[0]
                    + " -> HTTP " + r.statusCode() + ": " + r.body());
        return r.body();
    }
}