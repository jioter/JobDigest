package dev.jobdigest.integration;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.domain.JobScore;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LocalJobScorer implements JobScorer {
    private static final Pattern TERM = Pattern.compile("[\\p{L}\\p{N}+#.]+");
    private static final Pattern SKILL_TERM = Pattern.compile(".*[\\p{L}\\p{N}].*");
    private static final int TITLE_MATCH_POINTS = 20;
    private static final int DESCRIPTION_MATCH_POINTS = 10;
    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "been", "by", "can", "candidate", "company",
            "development", "developer", "experienced", "for", "from", "have", "in", "include", "including",
            "is", "it", "its", "job", "looking", "must", "new", "of", "on", "or", "our", "position",
            "requirements", "responsibilities", "role", "senior", "skills", "software", "strong", "team",
            "the", "their", "this", "to", "with", "work", "working", "years", "you", "your", "will",
            "backend", "engineer", "lead", "manager", "remote", "specialist", "experience", "knowledge",
            "та", "і", "в", "на", "з", "до", "для", "від", "про", "що", "це", "як", "або", "не", "ми",
            "ви", "вони", "років", "досвід", "роботи", "робота", "розробки", "розробник", "команда",
            "компанія", "вакансія", "знання");

    @Override
    public Map<Long, JobScore> scoreBatch(String candidateCv, List<JsonNode> jobs) {
        Set<String> cvTerms = terms(candidateCv);
        Set<Long> expectedIds = new HashSet<>();
        Map<Long, JobScore> scores = new LinkedHashMap<>();
        for (JsonNode job : jobs) {
            long id = job.path("id").asLong(-1);
            if (id < 0 || !expectedIds.add(id)) {
                throw new IllegalArgumentException("Invalid or duplicate job id: " + id);
            }

            scores.put(id, scoreJob(cvTerms, job));
        }
        return scores;
    }

    private static JobScore scoreJob(Set<String> cvTerms, JsonNode job) {
        Set<String> titleTerms = terms(job.path("title").asText(""));
        Set<String> descriptionTerms = terms(job.path("description").asText(""));
        Set<String> matchedTerms = new LinkedHashSet<>();
        int score = 0;

        for (String term : cvTerms) {
            boolean inTitle = titleTerms.contains(term);
            boolean inDescription = descriptionTerms.contains(term);

            if (inTitle || inDescription) matchedTerms.add(term);
            if (inTitle) score += TITLE_MATCH_POINTS;
            if (inDescription) score += DESCRIPTION_MATCH_POINTS;
        }

        int boundedScore = Math.min(JobScore.MAX_SCORE, score);
        return new JobScore(boundedScore, JobScore.verdictForScore(boundedScore), summaryFor(matchedTerms));
    }

    private static String summaryFor(Set<String> matchedTerms) {
        if (matchedTerms.isEmpty()) return "No CV terms matched; local estimate only.";
        return "Local CV term overlap: " + String.join(", ", matchedTerms.stream().limit(8).toList());
    }

    private static Set<String> terms(String text) {
        Set<String> terms = new LinkedHashSet<>();
        Matcher matcher = TERM.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String term = matcher.group();
            if (isSkillTerm(term) && !STOP_WORDS.contains(term)) {
                terms.add(term);
            }
        }
        return terms;
    }

    private static boolean isSkillTerm(String term) {
        return term.equals("c") || term.length() > 1 && SKILL_TERM.matcher(term).matches();
    }
}