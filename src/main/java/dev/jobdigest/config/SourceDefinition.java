package dev.jobdigest.config;

import java.util.List;

public record SourceDefinition(String type, String name, String url, boolean enabled, List<String> categories) {
    public SourceDefinition {
        categories = List.copyOf(categories);
    }

    public SourceDefinition(String type, String name, String url, boolean enabled) {
        this(type, name, url, enabled, List.of());
    }
}