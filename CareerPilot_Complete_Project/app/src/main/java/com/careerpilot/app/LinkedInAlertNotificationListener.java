package com.careerpilot.app;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
import android.os.Bundle;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Optional Gmail notification-preview importer for user-created LinkedIn/Naukri job alerts.
 * It never reads Gmail inbox contents or accesses platform accounts.
 */
public class LinkedInAlertNotificationListener extends NotificationListenerService {
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>]+", Pattern.CASE_INSENSITIVE);

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !"com.google.android.gm".equals(sbn.getPackageName())) return;
        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;

        Bundle extras = notification.extras;
        String title = value(extras.getCharSequence(Notification.EXTRA_TITLE));
        String text = value(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (text.isEmpty()) text = value(extras.getCharSequence(Notification.EXTRA_TEXT));
        String combined = (title + "\n" + text).trim();
        String lower = combined.toLowerCase(Locale.ROOT);

        boolean linkedin = lower.contains("linkedin");
        boolean naukri = lower.contains("naukri");
        boolean jobAlert = lower.contains("job") || lower.contains("jobs")
                || lower.contains("hiring") || lower.contains("opening") || lower.contains("vacancy");
        if ((!linkedin && !naukri) || !jobAlert) return;

        String url = findJobUrl(combined, linkedin, naukri);
        if (url.isEmpty()) return;

        try {
            android.content.SharedPreferences prefs = getSharedPreferences("careerpilot", MODE_PRIVATE);
            JSONArray jobs = new JSONArray(prefs.getString("importedJobs", "[]"));
            for (int i = 0; i < jobs.length(); i++) {
                if (url.equals(jobs.getJSONObject(i).optString("url"))) return;
            }

            JSONObject job = new JSONObject();
            String source = linkedin ? "LinkedIn Gmail alert" : "Naukri Gmail alert";
            job.put("title", extractTitle(title, text, source));
            job.put("company", "See original listing");
            job.put("url", url);
            job.put("location", prefs.getString("location", "Bengaluru"));
            job.put("description", combined);
            job.put("skills", "");
            job.put("source", source);
            job.put("status", "New");
            job.put("requiresAiMatch", true);
            jobs.put(job);

            prefs.edit().putString("importedJobs", jobs.toString())
                    .putLong("lastJobAlertAt", System.currentTimeMillis()).apply();
        } catch (Exception ignored) { }
    }

    private String value(CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }

    private String findJobUrl(String text, boolean linkedin, boolean naukri) {
        Matcher matcher = URL_PATTERN.matcher(text);
        while (matcher.find()) {
            String candidate = matcher.group().replaceAll("[),.]+$", "");
            try {
                Uri parsed = Uri.parse(candidate);
                String host = parsed.getHost() == null ? "" : parsed.getHost().toLowerCase(Locale.ROOT);
                String path = parsed.getPath() == null ? "" : parsed.getPath().toLowerCase(Locale.ROOT);
                boolean isLinkedInHost = host.equals("linkedin.com") || host.endsWith(".linkedin.com");
                boolean isNaukriHost = host.equals("naukri.com") || host.endsWith(".naukri.com");
                if (linkedin && isLinkedInHost && path.contains("/jobs")) return candidate;
                boolean isNaukriJobPath = path.contains("job-listings") || path.contains("/job/") || path.contains("job-details");
                if (naukri && isNaukriHost && isNaukriJobPath) return candidate;
            } catch (Exception ignored) { }
        }
        return "";
    }

    private String extractTitle(String title, String body, String source) {
        if (!title.isEmpty() && !title.toLowerCase(Locale.ROOT).contains("gmail")) return title;
        for (String line : body.split("\\r?\\n")) {
            String candidate = line.trim();
            String lower = candidate.toLowerCase(Locale.ROOT);
            if (!candidate.isEmpty() && !lower.contains("http") && !lower.contains("linkedin")
                    && !lower.contains("naukri") && !lower.contains("unsubscribe")) return candidate;
        }
        return source;
    }
}
