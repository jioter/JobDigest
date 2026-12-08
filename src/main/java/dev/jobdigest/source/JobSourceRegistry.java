package dev.jobdigest.source;

import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.SourceDefinition;
import dev.jobdigest.domain.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class JobSourceRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger(JobSourceRegistry.class);

    private final Map<String, JobSource> sources;

    public JobSourceRegistry(ApiClient apiClient) {
        this.sources = Stream.of(new RssJobSource(apiClient),
                                 new GreenhouseJobSource(apiClient),
                                 new LeverJobSource(apiClient),
                                 new RemoteOkJobSource(apiClient))
                .collect(Collectors.toUnmodifiableMap(JobSource::type, Function.identity()));
    }

    public List<Job> fetchAll(List<SourceDefinition> definitions) {
        List<Job> jobs = new ArrayList<>();

        for (SourceDefinition definition : definitions) {
            if (!definition.enabled()) continue;

            JobSource source = sources.get(definition.type());
            if (source == null) {
                throw new IllegalArgumentException("Unsupported vacancy source type: " + definition.type());
            }

            try {
                List<Job> fetched = source.fetch(definition);
                jobs.addAll(fetched);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                LOGGER.warn("Source {} was interrupted", sourceName(definition));
                break;
            } catch (Exception exception) {
                LOGGER.warn("Source {} failed ({})", sourceName(definition), exception.getClass().getSimpleName());
            }
        }
        return jobs;
    }

    private static String sourceName(SourceDefinition definition) {
        return definition.name().isBlank() ? definition.type() : definition.type() + ":" + definition.name();
    }
}