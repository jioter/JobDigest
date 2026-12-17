package dev.jobdigest.config;

import java.time.Duration;

public final class Constants {
    public static final String SOURCES_CONFIG_PATH = "SOURCES_CONFIG_PATH";
    public static final String FILTERS_CONFIG_PATH = "FILTERS_CONFIG_PATH";
    public static final String CV_TEXT = "CV_TEXT";
    public static final String SUPABASE_URL = "SUPABASE_URL";
    public static final String SUPABASE_SERVICE_KEY = "SUPABASE_SERVICE_KEY";
    public static final String GEMINI_API_KEY = "GEMINI_API_KEY";
    public static final String GEMINI_MODEL = "GEMINI_MODEL";
    public static final String GEMINI_THINKING = "GEMINI_THINKING";
    public static final String GEMINI_API_BASE_URL = "GEMINI_API_BASE_URL";
    public static final String TELEGRAM_BOT_TOKEN = "TELEGRAM_BOT_TOKEN";
    public static final String TELEGRAM_CHAT_ID = "TELEGRAM_CHAT_ID";

    public static final String DEFAULT_SOURCES_CONFIG_PATH = "sources.json";
    public static final String DEFAULT_FILTERS_CONFIG_PATH = "filters.properties";
    public static final String DEFAULT_GEMINI_MODEL = "gemini-3.5-flash";
    public static final String DEFAULT_GEMINI_THINKING = "LOW";
    public static final String DEFAULT_GEMINI_API_BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models";
    public static final String REMOTE_OK_API_URL = "https://remoteok.com/api";
    public static final String GREENHOUSE_API_BASE_URL = "https://boards-api.greenhouse.io/v1/boards";
    public static final String LEVER_API_BASE_URL = "https://api.lever.co/v0/postings";
    public static final String TELEGRAM_API_BASE_URL = "https://api.telegram.org/bot";
    public static final String HTTP_USER_AGENT = "JobDigest/1.0 (personal job search)";
    public static final String JSON_CONTENT_TYPE = "application/json";

    public static final Duration HTTP_CONNECT_TIMEOUT = Duration.ofSeconds(15);
    public static final Duration HTTP_REQUEST_TIMEOUT = Duration.ofSeconds(30);
    public static final Duration GEMINI_REQUEST_TIMEOUT = Duration.ofSeconds(90);
    public static final int GEMINI_MAX_ATTEMPTS = 2;
    public static final int GEMINI_MAX_RETRY_DELAY_SECONDS = 60;
    public static final int GEMINI_OUTPUT_TOKEN_LIMIT = 1024;
    public static final int GEMINI_DESCRIPTION_LIMIT = 1000;
    public static final int JOB_DESCRIPTION_LIMIT = 4000;
    public static final int JOBS_PER_DATABASE_BATCH = 50;
    public static final int TELEGRAM_MESSAGE_LIMIT = 4000;
    public static final int DEFAULT_MIN_SCORE = 70;
    public static final int DEFAULT_MAX_SCORED_PER_RUN = 15;
    public static final int DEFAULT_MAX_GEMINI_PER_RUN = 5;

    private Constants() {}
}