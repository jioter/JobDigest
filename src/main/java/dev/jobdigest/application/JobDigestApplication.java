package dev.jobdigest.application;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.AppConfig;
import dev.jobdigest.domain.Job;
import dev.jobdigest.domain.JobScore;
import dev.jobdigest.integration.HybridJobScorer;
import dev.jobdigest.integration.JobScorer;
import dev.jobdigest.integration.LocalJobScorer;
import dev.jobdigest.integration.gemini.GeminiScorer;
import dev.jobdigest.integration.supabase.JobRepository;
import dev.jobdigest.integration.supabase.SupabaseJobRepository;
import dev.jobdigest.integration.telegram.TelegramNotifier;
import dev.jobdigest.source.JobFilters;
import dev.jobdigest.source.JobSourceRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

public final class JobDigestApplication {
    private static final Logger LOGGER = LoggerFactory.getLogger(JobDigestApplication.class);

    public void run() throws Exception {
        AppConfig config = AppConfig.load();
        ApiClient apiClient = new ApiClient();

        JobSourceRegistry sourceRegistry = new JobSourceRegistry(apiClient);

        List<Job> fetchedJobs = sourceRegistry.fetchAll(config.sources().stream()
                .filter(source -> source.matchesAnyLocation(config.selectedLocations()))
                .toList());

        List<Job> relevantJobs = fetchedJobs.stream()
                .filter(job -> JobFilters.matches(config.includedTerms(), config.excludedTitleTerms(), job))
                .toList();
        LOGGER.info("Fetched {} vacancies; {} passed keyword filters", fetchedJobs.size(), relevantJobs.size());

        JobRepository repository = new SupabaseJobRepository(apiClient, config);
        LOGGER.info("Inserted {} new vacancies", repository.insertNew(relevantJobs));

        List<JsonNode> unscoredJobs = repository.unscored(config.maxScoredPerRun());
        if (unscoredJobs.isEmpty()) {
            LOGGER.info("No unscored vacancies are available");
            return;
        }

        JobScorer scorer = createScorer(apiClient, config);
        Map<Long, JobScore> scores;
        try {
            scores = scorer.scoreBatch(config.candidateCv(), unscoredJobs);
        } catch (Exception exception) {
            restoreInterruptIfNeeded(exception);
            LOGGER.warn("Vacancy scoring failed ({})", exception.getClass().getSimpleName());
            return;
        }

        TelegramNotifier notifier = new TelegramNotifier(apiClient, config);
        int scoredCount = 0;
        int sentCount = 0;
        for (JsonNode job : unscoredJobs) {
            long id = job.path("id").asLong();
            JobScore score = scores.get(id);
            if (score == null) continue;

            try {
                boolean shouldNotify = score.score() >= config.minScore();
                if (shouldNotify) {
                    notifier.send(TelegramNotifier.format(job, score));
                    sentCount++;
                }
                repository.update(id, Map.of("score", score.score(), "verdict", score.verdict(), "summary", score.summary(), "notified", shouldNotify));
                scoredCount++;
            } catch (Exception exception) {
                restoreInterruptIfNeeded(exception);
                LOGGER.warn("Processing vacancy {} failed ({})", id, exception.getClass().getSimpleName());
            }
        }
        LOGGER.info("Scored {} vacancies; sent {} notifications", scoredCount, sentCount);
    }

    private static void restoreInterruptIfNeeded(Exception exception) {
        if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
    }

    private static JobScorer createScorer(ApiClient apiClient, AppConfig config) {
        JobScorer localScorer = new LocalJobScorer(config.preferredTerms());
        JobScorer geminiScorer = new GeminiScorer(apiClient, config);
        return new HybridJobScorer(localScorer, geminiScorer, config.maxGeminiPerRun());
    }
}