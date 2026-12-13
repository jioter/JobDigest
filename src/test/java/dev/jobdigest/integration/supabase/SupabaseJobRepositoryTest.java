package dev.jobdigest.integration.supabase;

import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.AppConfig;
import dev.jobdigest.domain.Job;
import dev.jobdigest.test.MockHttpServer;
import dev.jobdigest.util.Json;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SupabaseJobRepositoryTest {
    @Test
    void sendsExpectedHttpMethodsHeadersAndPayloads() throws Exception {
        List<CapturedRequest> requests = new CopyOnWriteArrayList<>();
        try (MockHttpServer server = new MockHttpServer()) {
            server.createContext("/rest/v1/jobs", exchange -> {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                requests.add(new CapturedRequest(exchange.getRequestMethod(),
                        exchange.getRequestURI().getRawPath() + "?" + exchange.getRequestURI().getRawQuery(),
                        exchange.getRequestHeaders().getFirst("apikey"),
                        exchange.getRequestHeaders().getFirst("Prefer"), body));
                String response = switch (exchange.getRequestMethod()) {
                    case "POST" -> "[{\"id\":12}]";
                    case "GET" -> "[{\"id\":12,\"title\":\"Backend Engineer\"}]";
                    default -> "";
                };
                MockHttpServer.respond(exchange, exchange.getRequestMethod().equals("PATCH") ? 204 : 200, response);
            });
            server.start();

            SupabaseJobRepository repository = new SupabaseJobRepository(new ApiClient(), config(server.url("")));
            Job job = new Job("rss-test", "job-12", "Backend Engineer", "Example Co",
                    "https://example.test/jobs/12", "Remote", "Java role", "2026-12-08");

            assertEquals(1, repository.insertNew(List.of(job)));
            assertEquals(12, repository.unscored(5).getFirst().path("id").asInt());
            repository.update(12, Map.of("score", 82, "verdict", "apply"));

            assertEquals(3, requests.size());
            assertEquals("POST", requests.getFirst().method());
            assertEquals("/rest/v1/jobs?on_conflict=uid", requests.getFirst().path());
            assertEquals("service-key", requests.getFirst().apiKey());
            assertEquals("resolution=ignore-duplicates,return=representation", requests.get(0).prefer());
            assertEquals("rss-test:job-12", Json.MAPPER.readTree(requests.get(0).body()).get(0).path("uid").asText());

            assertEquals("GET", requests.get(1).method());
            assertEquals("/rest/v1/jobs?score=is.null&order=id.desc&limit=5&select=id,title,company,url,location,description,source",
                    requests.get(1).path());
            assertEquals("service-key", requests.get(1).apiKey());
            assertEquals("", requests.get(1).body());
            assertEquals("PATCH", requests.get(2).method());
            assertEquals("/rest/v1/jobs?id=eq.12", requests.get(2).path());
            assertEquals("service-key", requests.get(2).apiKey());
            assertEquals("return=minimal", requests.get(2).prefer());
            var update = Json.MAPPER.readTree(requests.get(2).body());
            assertEquals(82, update.path("score").asInt());
            assertEquals("apply", update.path("verdict").asText());
        }
    }

    private static AppConfig config(String supabaseUrl) {
        return new AppConfig("candidate CV", List.of(), List.of(), List.of(), List.of(), List.of(), 70, 5, 0,
                "gemini-key", "gemini-model", "LOW", "https://gemini.example.test/models",
                supabaseUrl, "service-key", "telegram-token", "chat-id");
    }

    private record CapturedRequest(String method, String path, String apiKey, String prefer, String body) {}
}