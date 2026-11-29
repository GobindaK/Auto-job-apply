package com.careerpilot.app;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
import android.os.Bundle;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LinkedInAlertNotificationListener extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !"com.google.android.gm".equals(sbn.getPackageName())) return;
        Notification n = sbn.getNotification();
        if (n == null || n.extras == null) return;
        Bundle e = n.extras;
        String title = String.valueOf(e.getCharSequence(Notification.EXTRA_TITLE, ""));
        String text = String.valueOf(e.getCharSequence(Notification.EXTRA_BIG_TEXT, ""));
        if (text.isEmpty()) text = String.valueOf(e.getCharSequence(Notification.EXTRA_TEXT, ""));
        String combined = (title + "\n" + text).trim();
        String lower = combined.toLowerCase(java.util.Locale.ROOT);
        if (!lower.contains("linkedin") || !(lower.contains("job") || lower.contains("jobs") || lower.contains("hiring"))) return;
        Matcher m = Pattern.compile("https?://[^\\s<>]+", Pattern.CASE_INSENSITIVE).matcher(combined);
        String url = "";
        while (m.find()) {
            String candidate = m.group().replaceAll("[),.]+$", "");
            if (candidate.toLowerCase(java.util.Locale.ROOT).contains("linkedin.com/jobs")) { url = candidate; break; }
        }
        if (url.isEmpty()) return;
        try {
            android.content.SharedPreferences prefs = getSharedPreferences("careerpilot", MODE_PRIVATE);
            JSONArray jobs = new JSONArray(prefs.getString("importedJobs", "[]"));
            for (int i = 0; i < jobs.length(); i++) if (url.equals(jobs.getJSONObject(i).optString("url"))) return;
            JSONObject job = new JSONObject();
            job.put("title", title.isEmpty() ? "LinkedIn job alert" : title);
            job.put("company", "From LinkedIn alert email");
            job.put("url", url);
            job.put("location", prefs.getString("location", "Bengaluru"));
            job.put("description", combined);
            job.put("skills", combined);
            job.put("source", "LinkedIn email alert");
            job.put("status", "Saved");
            jobs.put(job);
            prefs.edit().putString("importedJobs", jobs.toString()).putLong("lastLinkedInAlertAt", System.currentTimeMillis()).apply();
        } catch (Exception ignored) { }
    }
}