package dev.jobdigest.domain;

public record JobScore(int score, String verdict, String summary) {
    public static final int MAX_SCORE = 100;
    private static final int APPLY_THRESHOLD = 70;
    private static final int MAYBE_THRESHOLD = 40;

    public static String verdictForScore(int score) {
        return score >= APPLY_THRESHOLD ? "apply" : score >= MAYBE_THRESHOLD ? "maybe" : "skip";
    }
}