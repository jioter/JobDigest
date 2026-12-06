package dev.jobdigest.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.jobdigest.config.Constants;
import dev.jobdigest.util.Json;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class ApiClient {
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ApiClient() {
        this(HttpClient.newBuilder()
                .connectTimeout(Constants.HTTP_CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build(), Json.MAPPER);
    }

    ApiClient(HttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return send(request, Constants.HTTP_REQUEST_TIMEOUT);
    }

    public HttpResponse<String> send(HttpRequest.Builder request, Duration timeout) throws IOException, InterruptedException {
        return httpClient.send(request.timeout(timeout).build(), HttpResponse.BodyHandlers.ofString());
    }

    public String get(String url) throws IOException, InterruptedException {
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", Constants.HTTP_USER_AGENT)
                .GET());
        if (response.statusCode() / 100 != 2) {
            throw new IOException("GET request returned HTTP " + response.statusCode());
        }
        return response.body();
    }

    public JsonNode readTree(String json) throws IOException {
        return objectMapper.readTree(json);
    }

    public ObjectMapper objectMapper() {
        return objectMapper;
    }
}