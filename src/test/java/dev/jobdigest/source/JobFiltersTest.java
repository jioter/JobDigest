package dev.jobdigest.source;

import dev.jobdigest.domain.Job;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobFiltersTest {
    private final Job job = new Job("rss-feed", "1", "Senior Java Engineer", "Company", "https://example.test",
            "Remote", "Build services with Spring and Kotlin", "today");

    @Test
    void includeTermsMatchTitleOrDescriptionWithoutCaseSensitivity() {
        assertTrue(JobFilters.matches(List.of("spring"), List.of(), job));
        assertTrue(JobFilters.matches(List.of("JAVA"), List.of(), job));
    }

    @Test
    void includeTermsUseWordBoundaries() {
        Job javascriptJob = new Job("rss-feed", "2", "JavaScript developer", "Company", "https://example.test", "Remote", "", "today");

        assertFalse(JobFilters.matches(List.of("java"), List.of(), javascriptJob));
    }

    @Test
    void includeTermsTreatRegexCharactersLiterally() {
        Job cppJob = new Job("rss-feed", "3", "C++ Engineer", "Company", "https://example.test", "Remote", "", "today");
        Job cPlusJob = new Job("rss-feed", "4", "C+ Engineer", "Company", "https://example.test", "Remote", "", "today");

        assertTrue(JobFilters.matches(List.of("C++"), List.of(), cppJob));
        assertFalse(JobFilters.matches(List.of("C++"), List.of(), cPlusJob));
    }

    @Test
    void excludedTermsOnlyRejectMatchingTitles() {
        assertFalse(JobFilters.matches(List.of(), List.of("senior"), job));
        assertTrue(JobFilters.matches(List.of(), List.of("junior"), job));
    }
}