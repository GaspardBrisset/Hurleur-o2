package fr.gaspard.hurleur;

import android.app.NotificationManager;
import android.content.Context;

/** Ne pas déranger : désactivé seulement s'il empêcherait l'alarme de sonner. */
final class Dnd {
    private static final int ALARMS_ALLOWED = 1 << 5;   // Policy.PRIORITY_CATEGORY_ALARMS (API 28)
    private Dnd() {}

    static boolean allowed(Context c) { return Notifs.nm(c).isNotificationPolicyAccessGranted(); }

    static boolean blocksAlarm(Context c) {
        NotificationManager nm = Notifs.nm(c);
        int f = nm.getCurrentInterruptionFilter();
        if (f == NotificationManager.INTERRUPTION_FILTER_NONE) return true;
        if (f != NotificationManager.INTERRUPTION_FILTER_PRIORITY || android.os.Build.VERSION.SDK_INT < 28 || !allowed(c)) return false;
        return (nm.getNotificationPolicy().priorityCategories & ALARMS_ALLOWED) == 0;
    }

    static void breakThrough(Context c) {
        try {
            if (allowed(c) && blocksAlarm(c)) {
                Notifs.nm(c).setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
                Store.log(c, "Ne pas déranger désactivé pour pouvoir sonner");
            }
        } catch (Exception e) {
            Store.log(c, "Ne pas déranger non modifiable : " + e.getMessage());
        }
    }
}
