package dev.jobdigest;

import com.fasterxml.jackson.databind.JsonNode;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class Sources {
    interface Task { void run() throws Exception; }

    static List<Job> fetchAll(JsonNode cfg) {
        List<Job> jobs = new ArrayList<>();
        for (JsonNode node : cfg.path("rss"))
            guard("rss:" + node.path("name").asText(), () -> jobs.addAll(rss(node.path("name").asText(), node.path("url").asText())));
        for (JsonNode node : cfg.path("greenhouse"))
            guard("greenhouse:" + node.asText(), () -> jobs.addAll(greenhouse(node.asText())));
        for (JsonNode node : cfg.path("lever"))
            guard("lever:" + node.asText(), () -> jobs.addAll(lever(node.asText())));
        if (cfg.path("remoteok").asBoolean(false))
            guard("remoteok", () -> jobs.addAll(remoteOk()));
        return jobs;
    }

    private static void guard(String name, Task task) {
        try {
            task.run();
        } catch (Exception e) {
            System.err.println("source " + name + " failed: " + e.getMessage());
        }
    }

    static List<Job> rss(String name, String url) throws Exception {
        var f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // XXE protection
        Document doc = f.newDocumentBuilder().parse(new InputSource(new StringReader(Net.get(url))));
        NodeList items = doc.getElementsByTagName("item");
        List<Job> jobs = new ArrayList<>();
        for (int i = 0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            jobs.add(new Job("rss-" + name, tag(item, "guid"), tag(item, "title"), "", tag(item, "link"), "", text(tag(item, "description")), tag(item, "pubDate")));
        }
        return jobs;
    }

    static List<Job> remoteOk() throws Exception {
        // RemoteOK terms: link back to the original job URL (we do) and don't hammer the API.
        List<Job> jobs = new ArrayList<>();

        for (JsonNode node : Net.json(Net.get("https://remoteok.com/api"))) {
            if (!node.has("position")) continue; // first element is a legal notice
            jobs.add(new Job("remoteok", node.path("id").asText(), node.path("position").asText(),
                    node.path("company").asText(), node.path("url").asText(), node.path("location").asText(),
                    text(node.path("description").asText()), node.path("date").asText()));
        }
        return jobs;
    }

    static List<Job> greenhouse(String board) throws Exception {
        JsonNode json = Net.json(Net.get("https://boards-api.greenhouse.io/v1/boards/" + board + "/jobs?content=true"));
        List<Job> jobs = new ArrayList<>();

        for (JsonNode node : json.path("jobs"))
            jobs.add(new Job("greenhouse:" + board, node.path("id").asText(), node.path("title").asText(), board,
                    node.path("absolute_url").asText(), node.path("location").path("name").asText(),
                    text(node.path("content").asText()), node.path("updated_at").asText()));
        return jobs;
    }

    static List<Job> lever(String company) throws Exception {
        JsonNode json = Net.json(Net.get("https://api.lever.co/v0/postings/" + company + "?mode=json"));
        List<Job> jobs = new ArrayList<>();

        for (JsonNode node : json)
            jobs.add(new Job("lever:" + company, node.path("id").asText(), node.path("text").asText(), company,
                    node.path("hostedUrl").asText(), node.path("categories").path("location").asText(),
                    text(node.path("descriptionPlain").asText()), node.path("createdAt").asText()));
        return jobs;
    }

    /** Cheap keyword pre-filter so we don't spend Gemini quota on irrelevant jobs. */
    static boolean matches(JsonNode cfg, Job job) {
        String title = job.title().toLowerCase();
        String hay = title + " " + job.description().toLowerCase();
        boolean hasInclude = cfg.path("include").elements().hasNext();
        boolean ok = !hasInclude;
        for (JsonNode node : cfg.path("include")) if (has(hay, node.asText())) ok = true;
        if (!ok) return false;
        for (JsonNode node : cfg.path("excludeInTitle")) if (has(title, node.asText())) return false;
        return true;
    }

    private static boolean has(String haystack, String term) {
        String t = term.toLowerCase();
        return Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(t) + "(?![\\p{L}\\p{N}])")
                .matcher(haystack).find(); // "java" won't match "javascript"
    }

    private static String tag(Element e, String name) {
        NodeList l = e.getElementsByTagName(name);
        return l.getLength() == 0 ? "" : l.item(0).getTextContent().trim();
    }

    static String text(String html) {
        if (html == null) return "";
        String string = html
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&");
        string = string
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return string.length() > 4000 ? string.substring(0, 4000) : string;
    }
}