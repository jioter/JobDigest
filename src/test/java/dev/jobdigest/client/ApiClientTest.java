package dev.jobdigest.client;

import dev.jobdigest.config.Constants;
import dev.jobdigest.test.MockHttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApiClientTest {
    private final ApiClient apiClient = new ApiClient();

    @Test
    void getSendsTheSharedUserAgentAndReturnsResponseBody() throws Exception {
        AtomicReference<String> userAgent = new AtomicReference<>();
        try (MockHttpServer server = new MockHttpServer()) {
            server.createContext("/jobs", exchange -> {
                userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
                MockHttpServer.respond(exchange, 200, "vacancies");
            });
            server.start();

            String response = apiClient.get(server.url("/jobs"));

            assertEquals("vacancies", response);
            assertEquals(Constants.HTTP_USER_AGENT, userAgent.get());
        }
    }

    @Test
    void getRejectsNonSuccessfulResponsesWithoutIncludingResponseBody() throws Exception {
        try (MockHttpServer server = new MockHttpServer()) {
            server.createContext("/jobs", exchange ->
                    MockHttpServer.respond(exchange, 403, "private server response"));
            server.start();

            IOException exception = assertThrows(IOException.class, () -> apiClient.get(server.url("/jobs")));

            assertEquals("GET request returned HTTP 403", exception.getMessage());
        }
    }
}