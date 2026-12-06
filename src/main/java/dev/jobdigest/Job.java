package dev.jobdigest;

record Job(String source, String id, String title, String company, String url,
                  String location, String description, String publishedAt) {

    String uid() {
        return source + ":" + (id != null && !id.isBlank() ? id : url);
    }
}