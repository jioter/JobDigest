package dev.jobdigest.integration.gemini;

public final class GeminiQuotaExceededException extends RuntimeException {
    public GeminiQuotaExceededException(String message) {
        super(message);
    }
}