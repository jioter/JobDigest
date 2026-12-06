package dev.jobdigest.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobTest {

    @Test
    void uidUsesTheSourceAndExternalId() {
        Job job = new Job("lever:company", "abc-123", "Engineer", "Company", "https://example.test/job",
                "Remote", "Description", "today");

        assertEquals("lever:company:abc-123", job.uid());
    }

    @Test
    void uidFallsBackToTheVacancyUrlWhenIdIsBlank() {
        Job job = new Job("rss-feed", " ", "Engineer", "", "https://example.test/job", "", "", "");

        assertEquals("rss-feed:https://example.test/job", job.uid());
    }
}