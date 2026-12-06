package dev.jobdigest.source;

import dev.jobdigest.config.SourceDefinition;
import dev.jobdigest.domain.Job;

import java.util.List;

public interface JobSource {
    String type();

    List<Job> fetch(SourceDefinition definition) throws Exception;
}