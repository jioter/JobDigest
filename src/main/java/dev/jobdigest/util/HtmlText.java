package dev.jobdigest.util;

import dev.jobdigest.config.Constants;

public final class HtmlText {
    private HtmlText() {}

    public static String plainText(String html) {
        if (html == null) return "";
        String text = html
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return text.length() > Constants.JOB_DESCRIPTION_LIMIT
                ? text.substring(0, Constants.JOB_DESCRIPTION_LIMIT) : text;
    }
}