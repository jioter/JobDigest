package dev.jobdigest.source;

import dev.jobdigest.domain.Job;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class JobFilters {
    private JobFilters() {}

    public static boolean matches(List<String> includedTerms, List<String> excludedTitleTerms, Job job) {
        String title = job.title().toLowerCase(Locale.ROOT);
        String haystack = title + " " + job.description().toLowerCase(Locale.ROOT);
        boolean hasIncludedTerms = !includedTerms.isEmpty();
        boolean hasMatch = !hasIncludedTerms || includedTerms.stream().anyMatch(term -> has(haystack, term));
        if (!hasMatch) return false;
        return excludedTitleTerms.stream().noneMatch(term -> has(title, term));
    }

    private static boolean has(String text, String term) {
        String normalizedTerm = term.toLowerCase(Locale.ROOT);
        return Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(normalizedTerm)
                        + "(?![\\p{L}\\p{N}])")
                .matcher(text).find();
    }
}