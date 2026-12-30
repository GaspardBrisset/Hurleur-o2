package fr.gaspard.hurleur;
import java.text.SimpleDateFormat;
public class RulesTest {
    static SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    static int n;
    static void ok(boolean b, String m) { if (!b) throw new AssertionError(m); n++; }
    static void win(String now, int s, int e, String a, String b) throws Exception {
        long[] w = Rules.nextWindow(f.parse(now).getTime(), s * 60, e * 60);
        String r = f.format(w[0]) + " > " + f.format(w[1]);
        ok(r.equals(a + " > " + b), now + " => " + r);
    }
    public static void main(String[] x) throws Exception {
        win("2026-12-25 10:38", 23, 8, "2026-12-25 23:00", "2026-12-26 08:00");
        win("2026-12-25 23:00", 23, 8, "2026-12-25 23:00", "2026-12-26 08:00");
        win("2026-12-26 03:00", 23, 8, "2026-12-25 23:00", "2026-12-26 08:00");
        win("2026-12-26 08:00", 23, 8, "2026-12-26 23:00", "2026-12-27 08:00");
        win("2026-12-25 14:00", 13, 15, "2026-12-25 13:00", "2026-12-25 15:00");
        win("2026-12-25 16:00", 13, 15, "2026-12-26 13:00", "2026-12-26 15:00");
        win("2027-03-28 01:00", 23, 8, "2027-03-27 23:00", "2027-03-28 08:00"); // heure d'été
        win("2026-12-31 23:30", 23, 8, "2026-12-31 23:00", "2027-01-01 08:00");
        ok(Rules.isTelegram("org.telegram.messenger") && Rules.isTelegram("org.telegram.messenger.web")
            && Rules.isTelegram("org.thunderdog.challegram"), "tg");
        ok(!Rules.isTelegram("com.whatsapp") && !Rules.isTelegram(null), "autres");
        ok(Rules.matches("x", " , ") && Rules.matches("Hélène : coucou", "bot, helene") && !Rules.matches("promo", "alerte"), "filtre");
        ok(Rules.isNew(2, 1, 1, 1) && !Rules.isNew(1, 1, 1, 1) && !Rules.isNew(1, 9, 2, 1) && Rules.isNew(1, 2, 1, 1), "nouveau");
        // Down à t=100 (déjà vu), puis Up à t=200 dans la même notification
        ok(!Rules.isFresh(100, 200, 100) && Rules.isFresh(200, 200, 100), "Up après Down");
        // Up vu à 100, puis Down 150 et Up 200 arrivés d'un coup : le Down compte
        ok(Rules.isFresh(150, 200, 100), "Down entre deux");
        ok(!Rules.isFresh(1000, 9999999, -1) && Rules.isFresh(9999999, 9999999, -1), "vieux non lu");
        ok(Rules.matches("Bot  🔴 Site DOWN", "down") && Rules.matches("Down", "down") && !Rules.matches("Bot  Site is Up", "down"), "down seul");
        System.out.println(n + " tests OK");
    }
}
