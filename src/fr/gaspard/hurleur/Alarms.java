package fr.gaspard.hurleur;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Cycle de vie du réveil : sonner -> rappel -> sonner… jusqu'à confirmation. */
final class Alarms {
    static final int MAX_CYCLES = 20;
    static final String REMIND = "remind", END = "end", TEST = "test", WATCH = "watch";
    private Alarms() {}

    private static AlarmManager am(Context c) { return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); }

    private static PendingIntent pi(Context c, String action) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, AlarmReceiver.class).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT | Notifs.IMMUTABLE);
    }

    private static void exact(Context c, long at, String action) {
        PendingIntent show = PendingIntent.getActivity(c, 3, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | Notifs.IMMUTABLE);
        am(c).setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi(c, action));
    }

    static void scheduleEnd(Context c, long at) { am(c).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, END)); }
    static void cancelEnd(Context c) { am(c).cancel(pi(c, END)); }
    static void test(Context c) { exact(c, System.currentTimeMillis() + 10000, TEST); }

    /** Nouveau message : on (re)part de zéro. */
    static void trigger(Context c, String pkg, String title, String text) {
        Store.p(c).edit().putString("pkg", pkg).putString("title", title).putString("text", text).putInt("cycle", 0).commit();
        ring(c);
    }

    static void ring(Context c) {
        am(c).cancel(pi(c, REMIND));
        Notifs.cancel(c, Notifs.ID_WAIT);
        Store.p(c).edit().putInt("state", Store.RINGING).commit();
        foreground(c, new Intent(c, AlarmService.class));
    }

    /** Service de garde : tient l'app éveillée tant que le bouton est allumé, contrôlé toutes les 10 min. */
    static void startGuard(Context c) {
        am(c).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 10 * 60000L, pi(c, WATCH));
        foreground(c, new Intent(c, GuardService.class));
    }

    static void stopGuard(Context c) {
        am(c).cancel(pi(c, WATCH));
        c.stopService(new Intent(c, GuardService.class));
    }

    private static void foreground(Context c, Intent i) {
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                Context.class.getMethod("startForegroundService", Intent.class).invoke(c, i);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } else {
            c.startService(i);
        }
    }

    /** Se tait, puis resonne dans X minutes. */
    static void snooze(Context c, boolean automatic) {
        int cycle = Store.p(c).getInt("cycle", 0) + (automatic ? 1 : 0);
        if (cycle >= MAX_CYCLES) {
            Store.log(c, "Réveil abandonné après " + MAX_CYCLES + " rappels");
            stop(c);
            return;
        }
        long at = System.currentTimeMillis() + Store.reminder(c) * 60000L;
        Store.p(c).edit().putInt("state", Store.WAITING).putInt("cycle", cycle).putLong("next", at).commit();
        exact(c, at, REMIND);
        c.stopService(new Intent(c, AlarmService.class));
        Notifs.showWaiting(c, at);
    }

    static void stop(Context c) {
        am(c).cancel(pi(c, REMIND));
        Store.p(c).edit().putInt("state", Store.IDLE).commit();
        c.stopService(new Intent(c, AlarmService.class));
        Notifs.cancel(c, Notifs.ID_WAIT);
    }
}
