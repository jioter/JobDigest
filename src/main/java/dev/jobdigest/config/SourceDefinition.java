package dev.jobdigest.config;

import java.util.List;

public record SourceDefinition(String type, String name, String url, boolean enabled, List<String> locations) {
    public SourceDefinition {
        locations = List.copyOf(locations);
    }

    public SourceDefinition(String type, String name, String url, boolean enabled) {
        this(type, name, url, enabled, List.of());
    }

    public boolean matchesAnyLocation(List<String> selectedLocations) {
        return locations.stream()
                        .anyMatch(location -> selectedLocations
                        .stream()
                        .anyMatch(location::equalsIgnoreCase));
    }
}