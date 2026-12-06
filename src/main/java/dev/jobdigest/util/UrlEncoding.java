package dev.jobdigest.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class UrlEncoding {
    private UrlEncoding() {}

    public static String pathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}