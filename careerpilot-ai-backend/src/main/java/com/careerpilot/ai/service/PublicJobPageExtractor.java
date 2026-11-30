package com.careerpilot.ai.service;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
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
 * Best-effort extraction from publicly accessible LinkedIn/Naukri job pages.
 * It never logs in, sends cookies, solves challenges, or bypasses access controls.
 */
@Service
public class PublicJobPageExtractor {
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final Pattern LINKEDIN_PATH = Pattern.compile("(?i)^/jobs/view(?:/[^/]+)?/?$");
    private static final Pattern NAUKRI_PATH = Pattern.compile("(?i)^/(?:job-listings-[^/]+|job/[^/]+|job-details/[^/]+)/?$");

    public record JobDetails(String title, String company, String location,
                             String description, String source, String status, String message) {}

    public JobDetails extract(String inputUrl) {
        URI uri = validate(inputUrl);
        String source = source(uri.getHost());
        HttpURLConnection connection = null;
        try {
            for (int redirects = 0; redirects <= 3; redirects++) {
                connection = (HttpURLConnection) new URL(uri.toString()).openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("User-Agent","CareerPilotStudentApp/1.0 (+public job metadata preview)");
                connection.setRequestProperty("Accept","text/html,application/xhtml+xml");
                connection.setRequestProperty("Accept-Encoding","identity");
                int code = connection.getResponseCode();

                if (code >= 300 && code < 400) {
                    String location = connection.getHeaderField("Location");
                    connection.disconnect();
                    connection = null;
                    if (location == null || redirects == 3)
                        return unavailable(source,"The public listing redirected to an unsupported page.");
                    URI next;
                    try {
                        next = validate(uri.resolve(location).toString());
                    } catch (ResponseStatusException blockedRedirect) {
                        return unavailable(source,"The job board redirected to a sign-in or unsupported page. Open the listing in your browser.");
                    }
                    if (!source(next.getHost()).equals(source))
                        return unavailable(source,"The job board redirected outside its supported public listing domain.");
                    uri = next;
                    continue;
                }

                if (code == 401 || code == 403 || code == 429)
                    return unavailable(source,"This job board restricts automated access. Open the listing and share its visible text, or enter the description manually.");
                if (code < 200 || code >= 300)
                    return unavailable(source,"The public job page could not be retrieved (HTTP " + code + ").");
                String contentType = connection.getContentType();
                if (contentType == null || !contentType.toLowerCase(Locale.ROOT).contains("text/html"))
                    return unavailable(source,"The shared link did not return a public HTML job page.");
                long contentLength = connection.getContentLengthLong();
                if (contentLength > MAX_BYTES)
                    return unavailable(source,"The public job page is larger than the supported limit.");

                byte[] bytes;
                try (InputStream input = connection.getInputStream();
                     ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[8192];
                    int count;
                    int total = 0;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        if (total > MAX_BYTES)
                            return unavailable(source,"The public job page is larger than the supported limit.");
                        output.write(buffer,0,count);
                    }
                    bytes = output.toByteArray();
                }
                return parseHtml(new String(bytes,StandardCharsets.UTF_8),uri,source);
            }
            return unavailable(source,"The job board redirected too many times.");
        } catch (ResponseStatusException error) {
            throw error;
        } catch (Exception error) {
            return unavailable(source,"Could not retrieve public job details. The listing may require login or browser rendering.");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    static URI validate(String value) {
        try {
            if (value == null || value.trim().isEmpty() || value.trim().length() > 4096)
                throw new IllegalArgumentException();
            URI uri = new URI(value.trim()).normalize();
            String host = uri.getHost();
            String path = uri.getPath();
            if (!"https".equalsIgnoreCase(uri.getScheme())
                || host == null
                || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || (uri.getRawQuery() != null && uri.getRawQuery().length() > 2048)
                || path == null
                || !(isDomain(host,"linkedin.com") || isDomain(host,"naukri.com"))
                || !supportedPath(host,path)) {
                throw new IllegalArgumentException();
            }
            return uri;
        } catch (Exception error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only direct HTTPS LinkedIn or Naukri job listing URLs are supported.");
        }
    }

    private static boolean supportedPath(String host,String path) {
        return isDomain(host,"linkedin.com")
            ? LINKEDIN_PATH.matcher(path).matches()
            : NAUKRI_PATH.matcher(path).matches();
    }

    private static boolean isDomain(String host,String domain) {
        String normalized = host.toLowerCase(Locale.ROOT);
        return normalized.equals(domain) || normalized.endsWith("." + domain);
    }

    private static String source(String host) {
        return isDomain(host,"linkedin.com") ? "LinkedIn" : "Naukri";
    }

    static JobDetails parseHtml(String html,URI pageUri,String source) {
        Document document = Jsoup.parse(html == null ? "" : html,pageUri.toString());
        String title = first(document,
            "meta[property=og:title]","content",
            "meta[name=twitter:title]","content",
            "[data-test-job-title]","text",
            "h1","text",
            "title","text");
        String company = first(document,
            "[data-test-company-name]","text",
            ".topcard__org-name-link","text",
            ".topcard__flavor","text",
            ".company-name","text",
            "meta[name=author]","content");
        String location = first(document,
            "[data-test-job-location]","text",
            ".job-details-jobs-unified-top-card__primary-description-container","text",
            ".location","text");
        String description = first(document,
            "[data-test-job-description]","text",
            ".description__text","text",
            ".job-description","text",
            "meta[name=description]","content",
            "meta[property=og:description]","content",
            "main","text");

        String[] structured = jsonLdJobPosting(document);
        if (!structured[0].isEmpty()) title = structured[0];
        if (!structured[1].isEmpty()) company = structured[1];
        if (!structured[2].isEmpty()) location = structured[2];
        if (!structured[3].isEmpty()) description = structured[3];

        title = bounded(clean(title),500);
        company = bounded(clean(company),500);
        location = bounded(clean(location),500);
        description = bounded(clean(description),14000);
        if ((title.isEmpty() && description.isEmpty()) || (description.isEmpty() && isGenericPageTitle(title)))
            return unavailable(source,"The page loaded, but job details are hidden or rendered dynamically. Use Android Share with text or paste the visible description.");
        boolean complete = description.length() >= 120;
        return new JobDetails(title,company,location,description,source,
            complete ? "complete" : "partial",
            complete ? "Public job details retrieved. Review them before matching." : "Only partial public details were available. Review the listing in your browser.");
    }

    private static boolean isGenericPageTitle(String title) {
        return title != null && title.trim().matches("(?i)^(sign in|log in|login|join now|welcome back|create an account|authentication required|jobs at linkedin|naukri jobs)$");
    }

    private static String first(Document document,String... selectorAndAttribute) {
        for (int index=0;index+1<selectorAndAttribute.length;index+=2) {
            Element element = document.selectFirst(selectorAndAttribute[index]);
            if (element == null) continue;
            String value = "text".equals(selectorAndAttribute[index+1])
                ? element.text() : element.attr(selectorAndAttribute[index+1]);
            if (value != null && !value.trim().isEmpty()) return value;
        }
        return "";
    }

    private static String[] jsonLdJobPosting(Document document) {
        String[] values = {"","","",""};
        for (Element script : document.select("script[type=application/ld+json]")) {
            try {
                Object root = new JSONTokener(script.data()).nextValue();
                JSONObject job = findJobPosting(root);
                if (job == null) continue;
                values[0] = job.optString("title","");
                JSONObject organization = firstObject(job.opt("hiringOrganization"));
                if (organization != null) values[1] = organization.optString("name","");
                JSONObject location = firstObject(job.opt("jobLocation"));
                if (location != null) {
                    JSONObject address = firstObject(location.opt("address"));
                    if (address != null) {
                        String locality = address.optString("addressLocality","");
                        String region = address.optString("addressRegion","");
                        String country = address.optString("addressCountry","");
                        values[2] = joinLocation(locality,region,country);
                    }
                }
                values[3] = Jsoup.parse(job.optString("description","")).text();
                return values;
            } catch (Exception ignored) {
                // Ignore malformed JSON-LD and continue with public HTML metadata.
            }
        }
        return values;
    }

    private static JSONObject findJobPosting(Object node) {
        if (node instanceof JSONArray array) {
            for (int index=0;index<array.length();index++) {
                JSONObject found = findJobPosting(array.opt(index));
                if (found != null) return found;
            }
        } else if (node instanceof JSONObject object) {
            Object type = object.opt("@type");
            if (isJobPostingType(type)) return object;
            JSONObject nested = findJobPosting(object.opt("@graph"));
            if (nested != null) return nested;
            nested = findJobPosting(object.opt("mainEntity"));
            if (nested != null) return nested;
        }
        return null;
    }

    private static boolean isJobPostingType(Object type) {
        if (type instanceof String) return "JobPosting".equalsIgnoreCase((String)type);
        if (type instanceof JSONArray array) {
            for (int index=0;index<array.length();index++)
                if ("JobPosting".equalsIgnoreCase(array.optString(index,""))) return true;
        }
        return false;
    }

    private static JSONObject firstObject(Object value) {
        if (value instanceof JSONObject) return (JSONObject)value;
        if (value instanceof JSONArray array) {
            for (int index=0;index<array.length();index++)
                if (array.opt(index) instanceof JSONObject) return array.optJSONObject(index);
        }
        return null;
    }

    private static String joinLocation(String locality,String region,String country) {
        StringBuilder result = new StringBuilder();
        for (String part : new String[]{locality,region,country}) {
            String clean = part == null ? "" : part.trim();
            if (!clean.isEmpty() && !result.toString().toLowerCase(Locale.ROOT).contains(clean.toLowerCase(Locale.ROOT))) {
                if (result.length()>0) result.append(", ");
                result.append(clean);
            }
        }
        return result.toString();
    }

    private static String clean(String value) {
        if (value == null) return "";
        return Jsoup.parse(value).text().replaceAll("\\s+"," ")
            .replaceAll("(?i)\\s*[|·-]\\s*(linkedin|naukri)(\\.com)?$","").trim();
    }

    private static String bounded(String value,int max) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() > max ? trimmed.substring(0,max) : trimmed;
    }

    private static JobDetails unavailable(String source,String message) {
        return new JobDetails("","","","",source,"unavailable",message);
    }
}
