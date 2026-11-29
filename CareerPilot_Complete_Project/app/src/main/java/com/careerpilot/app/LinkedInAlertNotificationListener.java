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
            if (candidate.toLowerCase(java.util.Locale.ROOT).contains("linkedin.com") && candidate.toLowerCase(java.util.Locale.ROOT).contains("/jobs")) { url = candidate; break; }
        }
        if (url.isEmpty()) return;
        try {
            android.content.SharedPreferences prefs = getSharedPreferences("careerpilot", MODE_PRIVATE);
            JSONArray jobs = new JSONArray(prefs.getString("importedJobs", "[]"));
            for (int i = 0; i < jobs.length(); i++) if (url.equals(jobs.getJSONObject(i).optString("url"))) return;
            JSONObject job = new JSONObject();
            String profileSkills = prefs.getString("skills", "C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF, Ethernet");
            String role = prefs.getString("role", "Senior C/C++ Network Engineer");
            String location = prefs.getString("location", "Bengaluru");
            String candidateText = profileSkills.toLowerCase(java.util.Locale.ROOT);
            String jobText = (title + " " + combined).toLowerCase(java.util.Locale.ROOT);
            String[] skillTerms = candidateText.split("[,;]+");
            int total = 0, matched = 0;
            for (String term : skillTerms) { term = term.trim(); if (term.length() > 1) { total++; if (jobText.contains(term)) matched++; } }
            int skillPoints = total == 0 ? 0 : matched * 65 / total;
            int rolePoints = 0;
            for (String term : role.toLowerCase(java.util.Locale.ROOT).split("\\s+")) if (term.length() > 2 && jobText.contains(term)) rolePoints += 7;
            rolePoints = Math.min(25, rolePoints);
            int locationPoints = (jobText.contains(location.toLowerCase(java.util.Locale.ROOT)) || jobText.contains("remote") || jobText.contains("india")) ? 10 : 0;
            int matchScore = Math.min(100, skillPoints + rolePoints + locationPoints);
            if (matchScore < 70) return;
            job.put("matchScore", matchScore);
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