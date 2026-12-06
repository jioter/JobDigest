package dev.jobdigest;

import com.fasterxml.jackson.databind.JsonNode;

import java.nio.file.Files;
import java.nio.file.Path;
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
        int batch = cfg.path("maxScoredPerRun").asInt(20);

        List<Job> fetched = Sources.fetchAll(cfg);
        List<Job> relevant = fetched.stream().filter(j -> Sources.matches(cfg, j)).toList();
        System.out.printf("fetched=%d relevant=%d%n", fetched.size(), relevant.size());

        Supabase db = new Supabase();
        System.out.println("new rows: " + db.insertNew(relevant));

        Gemini ai = new Gemini();
        Telegram tg = new Telegram();
        int sent = 0;
        for (JsonNode row : db.unscored(batch)) {
            long id = row.get("id").asLong();
            try {
                Gemini.Result AIResponse = ai.score(cv, row);
                boolean send = AIResponse.score() >= minScore;
                if (send) { tg.send(Telegram.format(row, AIResponse)); sent++; }
                db.update(id, Map.of("score", AIResponse.score(), "verdict", AIResponse.verdict(),
                        "summary", AIResponse.summary(), "notified", send));
            } catch (Exception e) {
                System.err.println("job " + id + " failed: " + e.getMessage());
            }
        }
        System.out.println("sent to Telegram: " + sent);    }
}