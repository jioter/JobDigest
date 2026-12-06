package dev.jobdigest.domain;

public record Job(String source, String id, String title, String company, String url,
                  String location, String description, String publishedAt) {
    public String uid() {
        return source + ":" + (id != null && !id.isBlank() ? id : url);
    }
}