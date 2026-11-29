package com.careerpilot.ai.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Best-effort extraction from publicly accessible job pages only.
 * Does not log in, solve challenges, use cookies, or bypass access controls.
 */
@Service
public class PublicJobPageExtractor {
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final Pattern JOB_PATH = Pattern.compile("(?i).*(/jobs/view(?:/|$)|/job-listings-|/job/|/job-details/).*");

    public record JobDetails(String title, String company, String location,
                             String description, String source, String status, String message) {}

    public JobDetails extract(String inputUrl) {
        URI uri = validate(inputUrl);
        String source = source(uri.getHost());
        HttpURLConnection connection = null;
        try {
            for (int redirects = 0; redirects <= 3; redirects++) {
                URL url = uri.toURL();
                connection = (HttpURLConnection) url.openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("User-Agent", "CareerPilotStudentApp/1.0 (+public job metadata preview)");
                connection.setRequestProperty("Accept", "text/html,application/xhtml+xml");
                int code = connection.getResponseCode();
                if (code >= 300 && code < 400) {
                    String location = connection.getHeaderField("Location");
                    connection.disconnect(); connection = null;
                    if (location == null || redirects == 3) break;
                    uri = validate(uri.resolve(location).toString());
                    if (!source(uri.getHost()).equals(source)) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job page redirected outside its supported job-board domain.");
                    }
                    continue;
                }
                if (code == 401 || code == 403 || code == 429) {
                    return unavailable(source, "This job board restricts automated access. Open the listing and use Android Share with text, or paste its visible description.");
                }
                if (code < 200 || code >= 300) {
                    return unavailable(source, "The public job page could not be retrieved (HTTP " + code + ").");
                }
                String type = connection.getContentType();
                if (type == null || !type.toLowerCase(Locale.ROOT).contains("text/html")) {
                    return unavailable(source, "The shared link did not return a public HTML job page.");
                }
                byte[] bytes;
                try (InputStream in = connection.getInputStream();
                     ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[8192]; int count; int total = 0;
                    while ((count = in.read(buffer)) != -1) {
                        total += count;
                        if (total > MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Job page is larger than the supported limit.");
                        out.write(buffer, 0, count);
                    }
                    bytes = out.toByteArray();
                }
                Document doc = Jsoup.parse(new String(bytes, StandardCharsets.UTF_8), uri.toString());
                String title = first(doc,
                    "meta[property=og:title]", "content",
                    "meta[name=twitter:title]", "content",
                    "[data-test-job-title]", "text",
                    "h1", "text", "title", "text");
                String company = first(doc,
                    "[data-test-company-name]", "text",
                    ".topcard__org-name-link", "text",
                    ".topcard__flavor", "text",
                    ".company-name", "text",
                    "meta[name=author]", "content");
                String location = first(doc,
                    "[data-test-job-location]", "text",
                    ".job-details-jobs-unified-top-card__primary-description-container", "text",
                    ".location", "text");
                String description = first(doc,
                    "meta[name=description]", "content",
                    "meta[property=og:description]", "content",
                    "[data-test-job-description]", "text",
                    ".description__text", "text",
                    ".job-description", "text",
                    "main", "text");
                // Prefer structured JobPosting JSON-LD where the board publishes it.
                String[] structured = jsonLdJobPosting(doc);
                if (!structured[0].isBlank()) title = structured[0];
                if (!structured[1].isBlank()) company = structured[1];
                if (!structured[2].isBlank()) location = structured[2];
                if (!structured[3].isBlank()) description = structured[3];
                title = clean(title); company = clean(company); location = clean(location);
                description = clean(description);
                if (description.length() > 14000) description = description.substring(0, 14000);
                if (title.isBlank() && description.isBlank()) {
                    return unavailable(source, "The page loaded, but the job details are hidden or rendered dynamically. Use the fallback instructions in CareerPilot.");
                }
                return new JobDetails(title, company, location, description, source,
                    description.length() >= 120 ? "complete" : "partial",
                    description.length() >= 120 ? "Public job details retrieved." : "Only partial public details were available.");
            }
            return unavailable(source, "The job board redirected to a page CareerPilot cannot retrieve.");
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            return unavailable(source, "Could not retrieve public job details. The listing may require login or browser rendering.");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static URI validate(String value) {
        try {
            URI uri = URI.create(value == null ? "" : value.trim()).normalize();
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getUserInfo() != null
                || uri.getPort() != -1 && uri.getPort() != 443
                || !(isDomain(host, "linkedin.com") || isDomain(host, "naukri.com"))
                || !JOB_PATH.matcher(uri.getPath() == null ? "" : uri.getPath()).matches()) {
                throw new IllegalArgumentException();
            }
            return uri;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only direct HTTPS LinkedIn or Naukri job listing URLs are supported.");
        }
    }

    private static boolean isDomain(String host, String domain) {
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals(domain) || h.endsWith("." + domain);
    }

    private static String source(String host) {
        return isDomain(host, "linkedin.com") ? "LinkedIn" : "Naukri";
    }

    private static String first(Document doc, String... selectorAndAttr) {
        for (int i = 0; i + 1 < selectorAndAttr.length; i += 2) {
            Element element = doc.selectFirst(selectorAndAttr[i]);
            if (element != null) {
                String value = "text".equals(selectorAndAttr[i + 1]) ? element.text() : element.attr(selectorAndAttr[i + 1]);
                if (value != null && !value.isBlank()) return value;
            }
        }
        return "";
    }

    private static String[] jsonLdJobPosting(Document doc) {
        String[] values = {"", "", "", ""};
        for (Element script : doc.select("script[type=application/ld+json]")) {
            try {
                org.json.JSONArray candidates = new org.json.JSONArray().put(new org.json.JSONObject(script.data()));
                org.json.JSONObject root = candidates.getJSONObject(0);
                org.json.JSONObject job = findJobPosting(root);
                if (job == null) continue;
                values[0] = job.optString("title", "");
                values[1] = job.optJSONObject("hiringOrganization") == null ? "" : job.optJSONObject("hiringOrganization").optString("name", "");
                org.json.JSONObject jobLocation = job.optJSONObject("jobLocation");
                if (jobLocation != null) {
                    org.json.JSONObject address = jobLocation.optJSONObject("address");
                    if (address != null) values[2] = address.optString("addressLocality", "");
                }
                values[3] = Jsoup.parse(job.optString("description", "")).text();
                return values;
            } catch (Exception ignored) { }
        }
        return values;
    }

    private static org.json.JSONObject findJobPosting(org.json.JSONObject object) {
        String type = object.optString("@type", "");
        if ("JobPosting".equalsIgnoreCase(type)) return object;
        org.json.JSONArray graph = object.optJSONArray("@graph");
        if (graph != null) for (int i = 0; i < graph.length(); i++) {
            org.json.JSONObject found = findJobPosting(graph.optJSONObject(i) == null ? new org.json.JSONObject() : graph.optJSONObject(i));
            if (found != null) return found;
        }
        return null;
    }

    private static String clean(String value) {
        if (value == null) return "";
        return Jsoup.parse(value).text().replaceAll("\\s+", " ").replaceAll("(?i)\\s*[|·-]\\s*(linkedin|naukri)(\\.com)?$", "").trim();
    }

    private static JobDetails unavailable(String source, String message) {
        return new JobDetails("", "", "", "", source, "unavailable", message);
    }
}
