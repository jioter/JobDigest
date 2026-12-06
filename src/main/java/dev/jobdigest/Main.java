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
        int maxScoredPerRun = cfg.path("maxScoredPerRun").asInt(15);

        List<Job> fetched = Sources.fetchAll(cfg);
        List<Job> relevant = fetched.stream().filter(j -> Sources.matches(cfg, j)).toList();
        System.out.printf("fetched=%d relevant=%d%n", fetched.size(), relevant.size());

        Supabase db = new Supabase();
        System.out.println("new rows: " + db.insertNew(relevant));

        List<JsonNode> rows = new ArrayList<>();
        db.unscored(maxScoredPerRun).forEach(rows::add);
        if (rows.isEmpty()) {
            System.out.println("nothing to score, no Gemini call");
            return;
        }

        Map<Long, Gemini.Result> results;
        try {
            results = new Gemini().scoreBatch(cv, rows);
        } catch (Gemini.QuotaExceeded e) {
            System.err.println("Gemini quota: " + e.getMessage());
            System.err.println("Stopping; " + rows.size() + " jobs stay unscored for the next run.");
            return;
        } catch (Exception e) {
            List<Long> ids = rows.stream().map(row -> row.path("id").asLong()).toList();
            System.err.println("batch " + ids + " failed: " + e.getMessage());
            return;
        }

        Telegram tg = new Telegram();
        int sent = 0;
        int scored = 0;
        for (JsonNode row : rows) {
            long id = row.path("id").asLong();
            Gemini.Result result = results.get(id);
            if (result == null) continue;
            try {
                boolean send = result.score() >= minScore;
                if (send) { tg.send(Telegram.format(row, result)); sent++; }
                db.update(id, Map.of("score", result.score(), "verdict", result.verdict(),
                        "summary", result.summary(), "notified", send));
                scored++;
            } catch (Exception e) {
                System.err.println("job " + id + " failed: " + e.getMessage());
            }
        }
        System.out.printf("scored=%d sent=%d%n", scored, sent);
    }
}