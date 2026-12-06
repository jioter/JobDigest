package dev.jobdigest.source;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.Constants;
import dev.jobdigest.config.SourceDefinition;
import dev.jobdigest.domain.Job;
import dev.jobdigest.util.HtmlText;
import dev.jobdigest.util.UrlEncoding;

import java.util.ArrayList;
import java.util.List;

final class GreenhouseJobSource implements JobSource {
    private final ApiClient apiClient;

    GreenhouseJobSource(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    @Override
    public String type() {
        return "greenhouse";
    }

    @Override
    public List<Job> fetch(SourceDefinition definition) throws Exception {
        String board = UrlEncoding.pathSegment(definition.name());
        String url = Constants.GREENHOUSE_API_BASE_URL + "/" + board + "/jobs?content=true";

        JsonNode response = apiClient.readTree(apiClient.get(url));

        List<Job> jobs = new ArrayList<>();
        for (JsonNode node : response.path("jobs")) {
            jobs.add(new Job("greenhouse:" + definition.name(), node.path("id").asText(),
                    node.path("title").asText(), definition.name(), node.path("absolute_url").asText(),
                    node.path("location").path("name").asText(),
                    HtmlText.plainText(node.path("content").asText()), node.path("updated_at").asText()));
        }
        return jobs;
    }
}