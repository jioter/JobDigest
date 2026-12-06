package dev.jobdigest.source;

import dev.jobdigest.client.ApiClient;
import dev.jobdigest.config.SourceDefinition;
import dev.jobdigest.domain.Job;
import dev.jobdigest.util.HtmlText;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

final class RssJobSource implements JobSource {
    private final ApiClient apiClient;

    RssJobSource(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    @Override
    public String type() {
        return "rss";
    }

    @Override
    public List<Job> fetch(SourceDefinition definition) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);

        Document document = factory.newDocumentBuilder()
                .parse(new InputSource(new StringReader(apiClient.get(definition.url()))));

        NodeList items = document.getElementsByTagName("item");
        List<Job> jobs = new ArrayList<>();
        for (int index = 0; index < items.getLength(); index++) {
            Element item = (Element) items.item(index);
            jobs.add(new Job("rss-" + definition.name(),
                    tag(item, "guid"),
                    tag(item, "title"),
                    "",
                    tag(item, "link"),
                    "",
                    HtmlText.plainText(tag(item, "description")),
                    tag(item, "pubDate")));
        }
        return jobs;
    }

    private static String tag(Element element, String name) {
        NodeList nodes = element.getElementsByTagName(name);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }
}