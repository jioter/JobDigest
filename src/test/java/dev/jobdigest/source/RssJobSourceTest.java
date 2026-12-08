package dev.jobdigest.source;

import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.SourceDefinition;
import dev.jobdigest.domain.Job;
import dev.jobdigest.test.MockHttpServer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RssJobSourceTest {
    @Test
    void parsesDjinniJavaRssItemsIntoJobs() throws Exception {
        String feed = """
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0">
                  <channel>
                    <item>
                      <title>Senior Java Developer</title>
                      <link>https://djinni.co/jobs/861008-senior-backend-java-developer-crm/</link>
                      <guid>https://djinni.co/jobs/861008-senior-backend-java-developer-crm/</guid>
                      <description><![CDATA[<p>Java services and integrations</p>]]></description>
                      <pubDate>Thu, 03 Dec 2026 17:27:44 +0200</pubDate>
                    </item>
                  </channel>
                </rss>
                """;

        try (MockHttpServer server = new MockHttpServer()) {
            server.createContext("/jobs/rss/", exchange -> MockHttpServer.respond(exchange, 200, feed));
            server.start();
            SourceDefinition definition = new SourceDefinition("rss", "djinni-java",
                    server.url("/jobs/rss/?primary_keyword=Java"), true);

            List<Job> jobs = new RssJobSource(new ApiClient()).fetch(definition);

            assertEquals(1, jobs.size());
            assertEquals(new Job("rss-djinni-java",
                    "https://djinni.co/jobs/861008-senior-backend-java-developer-crm/",
                    "Senior Java Developer", "",
                    "https://djinni.co/jobs/861008-senior-backend-java-developer-crm/",
                    "", "Java services and integrations", "Thu, 03 Dec 2026 17:27:44 +0200"), jobs.getFirst());
        }
    }
}