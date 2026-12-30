package fr.gaspard.hurleur;

import java.text.Normalizer;
import java.util.Calendar;

/** Règles pures, sans Android : testables sur PC. */
final class Rules {
    private Rules() {}

    static boolean isTelegram(String pkg) {
        return pkg != null && (pkg.startsWith("org.telegram.") || pkg.equals("org.thunderdog.challegram"));
    }

    /** Prochaine plage {début, fin} en ms ; la plage en cours si on est dedans. Heures en minutes depuis minuit. */
    static long[] nextWindow(long now, int startMin, int endMin) {
        for (int d = -1; d <= 2; d++) {
            long s = at(now, d, startMin);
            long e = at(now, endMin > startMin ? d : d + 1, endMin);
            if (e > now) return new long[] {s, e};
        }
        return new long[] {now, now};
    }

    private static long at(long now, int dayOffset, int minutes) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.add(Calendar.DAY_OF_YEAR, dayOffset);
        c.set(Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(Calendar.MINUTE, minutes % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static String norm(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    /** Filtre facultatif : mots séparés par des virgules ; vide = tout passe. */
    static boolean matches(String text, String words) {
        if (norm(words).replace(",", "").trim().isEmpty()) return true;
        String t = norm(text);
        for (String w : norm(words).split(",")) {
            w = w.trim();
            if (!w.isEmpty() && t.contains(w)) return true;
        }
        return false;
    }

    /**
     * Une notification Telegram contient aussi les anciens messages non lus : ne garder que les nouveaux,
     * sinon un « Up » sonnerait à cause du « Down » qui le précède. lastWhen < 0 : conversation jamais vue.
     */
    static boolean isFresh(long time, long newest, long lastWhen) {
        if (time == newest) return true;
        return lastWhen < 0 ? time > newest - 60000 : time > lastWhen;
    }

    /** Telegram republie ses notifications (message lu ailleurs, etc.) : seul un message plus récent compte. */
    static boolean isNew(long when, int hash, long lastWhen, int lastHash) {
        return when > lastWhen || (when == lastWhen && hash != lastHash);
    }
}
