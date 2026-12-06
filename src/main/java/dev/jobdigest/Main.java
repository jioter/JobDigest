package dev.jobdigest;

import com.fasterxml.jackson.databind.JsonNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Main {

    public static void main(String[] args) {
        try {
            run();
        } catch (Throwable t) {
            System.err.println("FATAL: " + t);
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void run() throws Exception {
        JsonNode cfg = Net.M.readTree(Files.readString(Path.of("sources.json")));
        String cv = Files.readString(Path.of("cv.md"));
        int minScore = cfg.path("minScore").asInt(70);
        int maxScoredPerRun = cfg.path("maxScoredPerRun").asInt(20);

        List<Job> fetched = Sources.fetchAll(cfg);
        List<Job> relevant = fetched.stream().filter(j -> Sources.matches(cfg, j)).toList();
        System.out.printf("fetched=%d relevant=%d%n", fetched.size(), relevant.size());

        Supabase db = new Supabase();
        System.out.println("new rows: " + db.insertNew(relevant));

        Gemini ai = new Gemini();
        Telegram tg = new Telegram();
        int sent = 0;
        List<JsonNode> rows = new ArrayList<>();
        db.unscored(maxScoredPerRun).forEach(rows::add);
        long deadline = System.currentTimeMillis() + 10 * 60_000L;
        for (int start = 0; start < rows.size(); start += 5) {
            if (System.currentTimeMillis() > deadline) {
                System.err.println("time budget reached, rest next run");
                break;
            }
            List<JsonNode> chunk = rows.subList(start, Math.min(start + 5, rows.size()));
            Map<Long, Gemini.Result> results;
            try {
                results = ai.scoreBatch(cv, chunk);
            } catch (Exception e) {
                List<Long> ids = chunk.stream().map(row -> row.path("id").asLong()).toList();
                System.err.println("batch " + ids + " failed: " + e.getMessage());
                continue;
            }
            for (JsonNode row : chunk) {
                long id = row.get("id").asLong();
                Gemini.Result result = results.get(id);
                try {
                    boolean send = result.score() >= minScore;
                    if (send) { tg.send(Telegram.format(row, result)); sent++; }
                    db.update(id, Map.of("score", result.score(), "verdict", result.verdict(),
                            "summary", result.summary(), "notified", send));
                } catch (Exception e) {
                    System.err.println("job " + id + " failed: " + e.getMessage());
                }
            }
        }
        System.out.println("sent to Telegram: " + sent);
    }
}