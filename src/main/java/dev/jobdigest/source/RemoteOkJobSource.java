package dev.jobdigest.source;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.Constants;
import dev.jobdigest.config.SourceDefinition;
import dev.jobdigest.domain.Job;
import dev.jobdigest.util.HtmlText;

import java.util.ArrayList;
import java.util.List;

final class RemoteOkJobSource implements JobSource {
    private final ApiClient apiClient;

    RemoteOkJobSource(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    @Override
    public String type() {
        return "remoteok";
    }

    @Override
    public List<Job> fetch(SourceDefinition definition) throws Exception {
        JsonNode response = apiClient.readTree(apiClient.get(Constants.REMOTE_OK_API_URL));

        List<Job> jobs = new ArrayList<>();
        for (JsonNode node : response) {
            if (!node.has("position")) continue;
            jobs.add(new Job("remoteok", node.path("id").asText(), node.path("position").asText(),
                    node.path("company").asText(), node.path("url").asText(),
                    node.path("location").asText(), HtmlText.plainText(node.path("description").asText()),
                    node.path("date").asText()));
        }
        return jobs;
    }
}