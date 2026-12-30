package fr.gaspard.hurleur;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import org.json.JSONObject;

/** Réglages et état, conservés même si Android tue l'app. */
final class Store {
    static final int IDLE = 0, RINGING = 1, WAITING = 2;
    private Store() {}

    static SharedPreferences p(Context c) { return c.getSharedPreferences("hurleur", Context.MODE_PRIVATE); }

    static int startMin(Context c) { return p(c).getInt("start", 23 * 60); }
    static int endMin(Context c) { return p(c).getInt("end", 8 * 60); }
    static int reminder(Context c) { return p(c).getInt("reminder", 5); }
    static int challenge(Context c) { return p(c).getInt("challenge", 2); }
    static int sound(Context c) { return p(c).getInt("sound", 0); }
    static boolean everyNight(Context c) { return p(c).getBoolean("every", false); }
    static String words(Context c) { return p(c).getString("words", "down"); }
    static int state(Context c) { return p(c).getInt("state", IDLE); }

    static void arm(Context c) {
        long[] w = Rules.nextWindow(System.currentTimeMillis(), startMin(c), endMin(c));
        p(c).edit().putBoolean("on", true).putLong("from", w[0]).putLong("to", w[1]).putInt("deaf", 0).commit();
        Alarms.scheduleEnd(c, w[1]);
        Alarms.startGuard(c);
    }

    static void disarm(Context c) {
        p(c).edit().putBoolean("on", false).commit();
        Alarms.cancelEnd(c);
        Alarms.stopGuard(c);
    }

    /** Vrai si le bouton est allumé ; éteint (ou reconduit) tout seul quand la plage est finie. */
    static boolean isOn(Context c) {
        if (!p(c).getBoolean("on", false)) return false;
        if (System.currentTimeMillis() >= p(c).getLong("to", 0)) {
            if (everyNight(c)) arm(c); else disarm(c);
        }
        return p(c).getBoolean("on", false);
    }

    static boolean isActiveNow(Context c) {
        long now = System.currentTimeMillis();
        return isOn(c) && now >= p(c).getLong("from", 0) && now < p(c).getLong("to", 0);
    }

    static String hm(long t) { return new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date(t)); }
    static String min(int m) { return String.format(Locale.FRANCE, "%02d:%02d", m / 60, m % 60); }

    static void log(Context c, String line) {
        String when = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.FRANCE).format(new Date());
        String all = when + "  " + line + "\n" + p(c).getString("log", "");
        String[] l = all.split("\n");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.length && i < 25; i++) b.append(l[i]).append('\n');
        p(c).edit().putString("log", b.toString()).apply();
    }

    static long[] seen(Context c, String key) {
        try {
            String v = new JSONObject(p(c).getString("seen", "{}")).optString(key, "");
            if (!v.isEmpty()) {
                String[] s = v.split("/");
                return new long[] {Long.parseLong(s[0]), Long.parseLong(s[1])};
            }
        } catch (Exception ignored) { }
        return null;
    }

    static void markSeen(Context c, String key, long when, int hash) {
        JSONObject o;
        try { o = new JSONObject(p(c).getString("seen", "{}")); } catch (Exception e) { o = new JSONObject(); }
        try {
            o.put(key, when + "/" + hash);
            while (o.length() > 200) {
                String oldest = null; long min = Long.MAX_VALUE;
                for (Iterator<String> it = o.keys(); it.hasNext();) {
                    String k = it.next();
                    long w = Long.parseLong(o.getString(k).split("/")[0]);
                    if (w < min) { min = w; oldest = k; }
                }
                o.remove(oldest);
            }
        } catch (Exception ignored) { }
        p(c).edit().putString("seen", o.toString()).commit();
    }
}
