package io.github.bunkersr16.jeepulse;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class FeedChecker {
    static final String SITE = "https://bunkersr16.github.io/jee-pulse/";
    private static final String CHANNEL = "notices";
    private static final int MAX_ALERTS = 5;

    static synchronized void check(Context context) throws Exception {
        JSONArray items = new JSONObject(download(SITE + "data/updates.json?v=" + System.currentTimeMillis()))
                .getJSONArray("items");
        List<NewNotices.Notice> feed = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.getJSONObject(i);
            feed.add(new NewNotices.Notice(o.getString("id"), o.optString("source", "JEE Pulse"),
                    o.optString("title", "New notice"), o.optString("url", SITE)));
        }
        SharedPreferences prefs = context.getSharedPreferences("feed", Context.MODE_PRIVATE);
        Set<String> seen = new HashSet<>(prefs.getStringSet("seen", new HashSet<>()));
        Set<String> sources = new HashSet<>(prefs.getStringSet("sources", new HashSet<>()));
        List<NewNotices.Notice> fresh = NewNotices.pick(feed, seen, sources);

        // Without permission, leave the notices unrecorded so they alert once it is granted.
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (!fresh.isEmpty() && !manager.areNotificationsEnabled()) return;

        show(context, manager, fresh);
        prefs.edit().putStringSet("seen", seen).putStringSet("sources", sources).apply();
    }

    private static String download(String address) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(20000);
        c.setUseCaches(false);
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1; ) out.write(buffer, 0, n);
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            c.disconnect();
        }
    }

    private static void show(Context context, NotificationManager manager, List<NewNotices.Notice> fresh) {
        if (fresh.isEmpty()) return;
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "New exam notices", NotificationManager.IMPORTANCE_HIGH));
        }
        for (int i = 0; i < Math.min(fresh.size(), MAX_ALERTS); i++) {
            NewNotices.Notice n = fresh.get(i);
            Intent open = n.url.startsWith("https://")
                    ? new Intent(Intent.ACTION_VIEW, Uri.parse(n.url))
                    : new Intent(context, MainActivity.class);
            post(context, manager, n.id.hashCode(), n.source, n.title, open);
        }
        if (fresh.size() > MAX_ALERTS) {
            post(context, manager, 1, "JEE Pulse", (fresh.size() - MAX_ALERTS) + " more new notices",
                    new Intent(context, MainActivity.class));
        }
    }

    private static void post(Context context, NotificationManager manager, int id,
                             String title, String text, Intent open) {
        PendingIntent tap = PendingIntent.getActivity(context, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL)
                : new Notification.Builder(context);
        manager.notify(id, b.setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build());
    }
}
