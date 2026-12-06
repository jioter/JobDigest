package dev.jobdigest.integration;

public final class GeminiQuotaExceededException extends RuntimeException {
    public GeminiQuotaExceededException(String message) {
        super(message);
    }
}