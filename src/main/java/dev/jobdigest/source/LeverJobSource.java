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

final class LeverJobSource implements JobSource {
    private final ApiClient apiClient;

    LeverJobSource(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    @Override
    public String type() {
        return "lever";
    }

    @Override
    public List<Job> fetch(SourceDefinition definition) throws Exception {
        String company = UrlEncoding.pathSegment(definition.name());
        String url = Constants.LEVER_API_BASE_URL + "/" + company + "?mode=json";

        JsonNode response = apiClient.readTree(apiClient.get(url));

        List<Job> jobs = new ArrayList<>();
        for (JsonNode node : response) {
            jobs.add(new Job("lever:" + definition.name(), node.path("id").asText(),
                    node.path("text").asText(), definition.name(), node.path("hostedUrl").asText(),
                    node.path("categories").path("location").asText(),
                    HtmlText.plainText(node.path("descriptionPlain").asText()),
                    node.path("createdAt").asText()));
        }
        return jobs;
    }
}