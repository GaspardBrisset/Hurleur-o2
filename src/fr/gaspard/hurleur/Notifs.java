package fr.gaspard.hurleur;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

final class Notifs {
    static final int ID_RING = 1, ID_WAIT = 2, ID_ARMED = 3;
    static final int IMMUTABLE = 0x04000000;
    private static final String CH_RING = "reveil", CH_INFO = "info";
    private Notifs() {}

    static NotificationManager nm(Context c) { return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE); }
    static void cancel(Context c, int id) { nm(c).cancel(id); }

    // Le SDK de compilation est l'API 23 : les canaux (API 26+) passent par réflexion.
    static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        channel(c, CH_RING, "Réveil", 4);
        channel(c, CH_INFO, "Veille et rappels", 2);
    }

    private static void channel(Context c, String id, String name, int importance) {
        try {
            Class<?> k = Class.forName("android.app.NotificationChannel");
            Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance(id, name, importance);
            k.getMethod("setSound", Uri.class, AudioAttributes.class).invoke(ch, null, null);
            k.getMethod("enableVibration", boolean.class).invoke(ch, false);
            k.getMethod("setLockscreenVisibility", int.class).invoke(ch, Notification.VISIBILITY_PUBLIC);
            NotificationManager.class.getMethod("createNotificationChannel", k).invoke(nm(c), ch);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Notification.Builder builder(Context c, String channel) {
        channels(c);
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                return Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(c, channel);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return new Notification.Builder(c);
    }

    static Intent alarmIntent(Context c) {
        return new Intent(c, AlarmActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
    }

    private static PendingIntent open(Context c, Intent i, int code) {
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT | IMMUTABLE);
    }

    static Notification ringing(Context c) {
        PendingIntent pi = open(c, alarmIntent(c), 1);
        return builder(c, CH_RING).setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("⏰ " + Store.p(c).getString("title", "Telegram"))
                .setContentText(Store.p(c).getString("text", "Touche pour arrêter le réveil"))
                .setPriority(Notification.PRIORITY_MAX).setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true)
                .setContentIntent(pi).setFullScreenIntent(pi, true).build();
    }

    static void showWaiting(Context c, long at) {
        nm(c).notify(ID_WAIT, builder(c, CH_INFO).setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Rappel à " + Store.hm(at)).setContentText("Touche pour confirmer que tu es réveillé")
                .setOngoing(true).setContentIntent(open(c, alarmIntent(c), 1)).build());
    }

    static Notification armed(Context c) {
        return builder(c, CH_INFO).setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Hurleur allumé")
                .setContentText("Telegram te réveille de " + Store.min(Store.startMin(c)) + " à " + Store.min(Store.endMin(c)))
                .setOngoing(true).setShowWhen(false)
                .setContentIntent(open(c, new Intent(c, MainActivity.class), 2)).build();
    }
}
