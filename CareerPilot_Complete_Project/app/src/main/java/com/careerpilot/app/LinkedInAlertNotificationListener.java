package com.careerpilot.app;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
import android.os.Bundle;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Locale;

/**
 * Optional Gmail notification-preview importer for user-created LinkedIn/Naukri job alerts.
 * It never reads Gmail inbox contents or accesses job-board accounts.
 */
public class LinkedInAlertNotificationListener extends NotificationListenerService {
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

        JobShareParser.ParsedJob parsed = JobShareParser.parse(combined, title);
        if (parsed == null) return;

        try {
            android.content.SharedPreferences prefs = getSharedPreferences("careerpilot", MODE_PRIVATE);
            JSONArray jobs = new JSONArray(prefs.getString("importedJobs", "[]"));
            for (int i = 0; i < jobs.length(); i++) {
                if (JobShareParser.canonicalKey(parsed.url).equals(JobShareParser.canonicalKey(jobs.getJSONObject(i).optString("url")))) return;
            }

            JSONObject job = new JSONObject();
            job.put("title", parsed.title);
            job.put("company", "See original listing");
            job.put("url", parsed.url);
            job.put("location", prefs.getString("location", "Bengaluru"));
            job.put("description", parsed.description);
            job.put("skills", parsed.description);
            job.put("source", parsed.source + " Gmail alert");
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
}
