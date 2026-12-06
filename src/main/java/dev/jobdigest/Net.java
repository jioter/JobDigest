package dev.jobdigest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class Net {
    static final ObjectMapper M = new ObjectMapper();

    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    static HttpResponse<String> send(HttpRequest.Builder b) throws Exception {
        return send(b, Duration.ofSeconds(30));
    }

    static HttpResponse<String> send(HttpRequest.Builder b, Duration timeout) throws Exception {
        return client.send(b.timeout(timeout).build(), HttpResponse.BodyHandlers.ofString());
    }

    static String get(String url) throws Exception {
        var response = send(HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", "JobDigest/1.0 (personal job search)")
                .GET());
        if (response.statusCode() / 100 != 2) throw new RuntimeException("GET " + url + " -> HTTP " + response.statusCode());
        return response.body();
    }

    static JsonNode json(String s) throws Exception {
        return M.readTree(s);
    }

    static String env(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing env var: " + name);
        return value;
    }
}