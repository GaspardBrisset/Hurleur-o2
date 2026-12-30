package fr.gaspard.hurleur;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Parcelable;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class TelegramListener extends NotificationListenerService {
    static volatile boolean connected;
    private final Handler handler = new Handler();

    @Override public void onListenerConnected() {
        connected = true;
        boolean first = !Store.p(this).getBoolean("seeded", false);
        Store.p(this).edit().putBoolean("seeded", true).commit();
        StatusBarNotification[] all = active();
        for (StatusBarNotification s : all) {
            if (!Rules.isTelegram(s.getPackageName())) continue;
            // Rattrape ce qui est arrivé pendant une coupure, mais pas les vieux messages.
            if (first || System.currentTimeMillis() - s.getPostTime() > 15 * 60000L) remember(s);
            else onNotificationPosted(s);
        }
    }

    public void onListenerDisconnected() {
        connected = false;
        rebind(this);
    }

    static void rebind(Context c) {
        try {
            NotificationListenerService.class.getMethod("requestRebind", ComponentName.class)
                    .invoke(null, new ComponentName(c, TelegramListener.class));
        } catch (Exception ignored) { }
    }

    @Override public void onDestroy() { connected = false; super.onDestroy(); }

    private StatusBarNotification[] active() {
        try {
            StatusBarNotification[] a = getActiveNotifications();
            if (a != null) return a;
        } catch (Exception ignored) { }
        return new StatusBarNotification[0];
    }

    @Override public void onNotificationPosted(final StatusBarNotification s) {
        if (s == null || !Rules.isTelegram(s.getPackageName())) return;   // seul Telegram est lu
        int f = s.getNotification().flags;
        if ((f & (Notification.FLAG_ONGOING_EVENT | Notification.FLAG_FOREGROUND_SERVICE)) != 0) return;
        if ((f & Notification.FLAG_GROUP_SUMMARY) == 0) {
            handle(s, false);
            return;
        }
        // Résumé de groupe : utile seulement si Telegram n'a publié aucun message détaillé.
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hurleur:resume").acquire(6000);
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                for (StatusBarNotification o : active()) {
                    if (o.getPackageName().equals(s.getPackageName())
                            && (o.getNotification().flags & (Notification.FLAG_GROUP_SUMMARY
                                | Notification.FLAG_ONGOING_EVENT | Notification.FLAG_FOREGROUND_SERVICE)) == 0) {
                        remember(s);
                        return;
                    }
                }
                handle(s, true);
            }
        }, 2500);
    }

    private static String str(Bundle b, String k) {
        CharSequence v = b == null ? null : b.getCharSequence(k);
        return v == null ? "" : v.toString();
    }

    private static long when(StatusBarNotification s) {
        long w = s.getNotification().when;
        return w > 0 ? w : s.getPostTime();
    }

    private static String text(StatusBarNotification s) {
        Bundle e = s.getNotification().extras;
        String big = str(e, Notification.EXTRA_BIG_TEXT);
        return big.isEmpty() ? str(e, Notification.EXTRA_TEXT) : big;
    }

    private static String cut(String t) {
        t = t.replace('\n', ' ');
        return t.length() > 60 ? t.substring(0, 60) + "…" : t;
    }

    private void remember(StatusBarNotification s) {
        long[] old = Store.seen(this, s.getKey());
        if (old == null || when(s) >= old[0]) Store.markSeen(this, s.getKey(), when(s), text(s).hashCode());
    }

    private void handle(StatusBarNotification s, boolean summary) {
        long when = when(s);
        String title = str(s.getNotification().extras, Notification.EXTRA_TITLE);
        String text = text(s);
        long[] old = Store.seen(this, s.getKey());
        int hash = summary ? 0 : text.hashCode();
        if (old != null && !Rules.isNew(when, hash, old[0], summary ? 0 : (int) old[1])) return;
        Store.markSeen(this, s.getKey(), when, text.hashCode());

        if (!Store.isActiveNow(this)) return;

        // Tous les messages non lus arrivés depuis le dernier passage.
        StringBuilder fresh = new StringBuilder(title).append(' ');
        String last = text;
        Parcelable[] msgs = s.getNotification().extras.getParcelableArray("android.messages");
        CharSequence[] lines = s.getNotification().extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if (msgs != null && msgs.length > 0) {
            long newest = -1;
            for (Parcelable p : msgs) if (p instanceof Bundle) newest = Math.max(newest, ((Bundle) p).getLong("time"));
            for (Parcelable p : msgs) {
                if (!(p instanceof Bundle)) continue;
                Bundle b = (Bundle) p;
                long t = b.getLong("time");
                String body = str(b, "text");
                if (Rules.isFresh(t, newest, old == null ? -1 : old[0])) fresh.append(' ').append(body);
                if (t == newest && !body.isEmpty()) last = body;
            }
        } else if (lines != null && lines.length > 0 && lines[0] != null) {
            last = lines[0].toString();     // résumé Telegram : le plus récent est en premier
            fresh.append(last);
        } else {
            fresh.append(text);
        }
        String name = title.isEmpty() ? "Telegram" : title;
        if (!Rules.matches(fresh.toString(), Store.words(this))) {
            Store.log(this, "Ignoré (filtre) : " + name + " : " + cut(last));
            return;
        }
        Store.log(this, "RÉVEIL : " + name + " : " + cut(last));
        Alarms.trigger(this, s.getPackageName(), name, last);
    }
}
