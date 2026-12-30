package fr.gaspard.hurleur;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

public class MainActivity extends Activity {
    private LinearLayout root;
    private ScrollView sv;
    private DialView dial;
    private final Handler handler = new Handler();
    private final Runnable minute = new Runnable() {
        @Override public void run() { dial(); handler.postDelayed(this, 20000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Notifs.channels(this);   // sur Android 13+, déclenche la demande d'autorisation
    }

    @Override protected void onResume() {
        super.onResume();
        if (Store.state(this) != Store.IDLE) startActivity(Notifs.alarmIntent(this));
        render();
        handler.removeCallbacks(minute);
        handler.postDelayed(minute, 20000);
    }

    @Override protected void onPause() { handler.removeCallbacks(minute); super.onPause(); }

    private boolean canListen() {
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (s == null) return false;
        for (String x : s.split(":")) {
            ComponentName c = ComponentName.unflattenFromString(x);
            if (c != null && c.getPackageName().equals(getPackageName())) return true;
        }
        return false;
    }

    private boolean ask(String method) {
        try {
            return (Boolean) NotificationManager.class.getMethod(method).invoke(Notifs.nm(this));
        } catch (Exception e) {
            return true;
        }
    }

    private void open(String action, boolean withPackage) {
        Intent i = new Intent(action);
        if (withPackage) i.setData(Uri.parse("package:" + getPackageName()));
        i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
        try {
            startActivity(i);
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        }
    }

    private LinearLayout card() {
        LinearLayout c = Ui.col(this);
        c.setBackground(Ui.box(this, Ui.CARD, 20));
        c.setClipToOutline(true);
        root.addView(c, Ui.lp(this, 10));
        return c;
    }

    private void line(LinearLayout card, View v) {
        if (card.getChildCount() > 0) {
            View sep = new View(this);
            sep.setBackgroundColor(0xFF232634);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1)));
            p.leftMargin = Ui.dp(this, 18);
            card.addView(sep, p);
        }
        card.addView(v, new LinearLayout.LayoutParams(-1, -2));
    }

    private void section(String s) {
        TextView t = Ui.text(this, s, 14, Ui.DIM, true);
        t.setPadding(Ui.dp(this, 18), 0, 0, 0);
        root.addView(t, Ui.lp(this, 28));
    }

    private void render() {
        int scroll = sv == null ? 0 : sv.getScrollY();
        root = Ui.col(this);
        root.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 36));
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(root);
        setContentView(sv);

        final boolean on = Store.isOn(this);
        TextView name = Ui.text(this, "Hurleur", 20, Ui.TXT, true);
        name.setGravity(Gravity.CENTER);
        root.addView(name, Ui.lp(this, 0));

        dial = new DialView(this);
        dial.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (on) {
                    Store.disarm(MainActivity.this);
                    render();
                } else if (!canListen()) {
                    Toast.makeText(MainActivity.this, "Autorise d'abord Hurleur à lire les notifications", Toast.LENGTH_LONG).show();
                } else turnOn();
            }
        });
        root.addView(dial, Ui.lp(this, 20));
        dial();

        LinearLayout hours = new LinearLayout(this);
        hours.addView(hour("Début", "start", Store.startMin(this)), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = Ui.dp(this, 10);
        hours.addView(hour("Fin", "end", Store.endMin(this)), p);
        root.addView(hours, Ui.lp(this, 24));

        permissions();
        settings();
        root.addView(Ui.button(this, "Tester le réveil", Ui.AMBER_DARK, Ui.AMBER, 16, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Alarms.test(MainActivity.this);
                Toast.makeText(MainActivity.this, "Verrouille ton téléphone, ça sonne dans 10 secondes", Toast.LENGTH_LONG).show();
            }
        }), Ui.lp(this, 16));

        final int y = scroll;
        sv.post(new Runnable() { @Override public void run() { sv.scrollTo(0, y); } });
    }

    private void dial() {
        boolean on = Store.isOn(this);
        String sub = !on ? "Touche pour allumer"
                : Store.isActiveNow(this) ? "jusqu'à " + Store.min(Store.endMin(this))
                : "à partir de " + Store.min(Store.startMin(this));
        dial.set(on, Store.startMin(this), Store.endMin(this), sub);
    }

    private View hour(String label, final String key, final int value) {
        LinearLayout c = Ui.col(this);
        c.setGravity(Gravity.CENTER);
        c.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 14));
        c.setBackground(Ui.ripple(this, Ui.CARD, 20));
        c.addView(Ui.text(this, label, 14, Ui.DIM, false), new LinearLayout.LayoutParams(-2, -2));
        TextView t = Ui.text(this, Store.min(value), 32, Ui.TXT, false);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        c.addView(t, new LinearLayout.LayoutParams(-2, -2));
        c.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override public void onTimeSet(TimePicker t, int h, int m) {
                        Store.p(MainActivity.this).edit().putInt(key, h * 60 + m).commit();
                        if (Store.isOn(MainActivity.this)) Store.arm(MainActivity.this);
                        render();
                    }
                }, value / 60, value % 60, true).show();
            }
        });
        return c;
    }

    private LinearLayout todo;

    /** Une chose à régler : n'apparaît que si elle manque. */
    private void need(String title, String help, View.OnClickListener l) {
        if (todo == null) {
            section("À régler avant de dormir");
            todo = card();
        }
        LinearLayout c = Ui.col(this);
        c.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
        c.setBackground(Ui.ripple(this, Ui.CARD, 0));
        c.addView(Ui.text(this, title, 16, Ui.CORAL, true));
        c.addView(Ui.text(this, help, 14, Ui.DIM, false), Ui.lp(this, 3));
        if (l != null) c.setOnClickListener(l);
        line(todo, c);
    }

    private View.OnClickListener go(final String action, final boolean pkg) {
        return new View.OnClickListener() { @Override public void onClick(View v) { open(action, pkg); } };
    }

    private void permissions() {
        todo = null;
        String listenScreen = "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS";
        if (!canListen()) {
            need("Lire les notifications", "Touche ici, puis active Hurleur.", go(listenScreen, false));
            if (Build.VERSION.SDK_INT >= 33)
                need("C'est grisé ou refusé ?", "Essaie d'abord la ligne au-dessus. Ensuite touche ici, puis les 3 points en haut à droite, « Autoriser les paramètres restreints », et recommence.",
                        go(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, true));
        } else if (!TelegramListener.connected) {
            need("L'écoute démarre", "Si ce message reste affiché, désactive puis réactive l'accès aux notifications.", go(listenScreen, false));
        }
        if (!ask("areNotificationsEnabled"))
            need("Afficher le réveil", "Autorise les notifications de Hurleur.", go("android.settings.APP_NOTIFICATION_SETTINGS", false));
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()))
            need("Rester actif la nuit", "Autorise Hurleur à tourner sans restriction de batterie.", go(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, true));
        if (!Settings.canDrawOverlays(this))
            need("S'afficher par-dessus", "Pour ouvrir l'écran du réveil à coup sûr.", go(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true));
        if (Build.VERSION.SDK_INT >= 34 && !ask("canUseFullScreenIntent"))
            need("Plein écran", "Autorise le réveil sur l'écran verrouillé.", go("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", true));
        if (!Dnd.allowed(this))
            need("Passer outre Ne pas déranger", "Hurleur pourra couper ce mode s'il bloque le réveil.", go(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, false));
        final String tg = sleepyTelegram();
        if (tg != null) need("Telegram peut être endormi", "Touche ici, puis Batterie, et choisis « Sans restriction ».", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + tg)));
            }
        });
        if (!online()) need("Pas d'Internet", "Sans connexion, Telegram ne reçoit rien et le réveil ne sonnera pas.", null);
        if (todo == null) {
            TextView ok = Ui.text(this, "✓  Tout est prêt", 15, Ui.GREEN, true);
            ok.setGravity(Gravity.CENTER);
            root.addView(ok, Ui.lp(this, 18));
        }
    }

    private boolean online() {
        NetworkInfo n = ((ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
        return n != null && n.isConnected();
    }

    /** Le Telegram installé qui reste soumis à l'optimisation de batterie, sinon null. */
    private String sleepyTelegram() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        for (String p : new String[] {"org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.messenger.beta",
                "org.telegram.plus", "org.thunderdog.challegram"})
            if (getPackageManager().getLaunchIntentForPackage(p) != null && !pm.isIgnoringBatteryOptimizations(p)) return p;
        return null;
    }

    private boolean ready() {
        return ask("areNotificationsEnabled") && Settings.canDrawOverlays(this) && Dnd.allowed(this) && online()
                && sleepyTelegram() == null && (Build.VERSION.SDK_INT < 34 || ask("canUseFullScreenIntent"))
                && ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
    }

    private void turnOn() {
        Store.arm(this);
        render();
        if (!ready()) new AlertDialog.Builder(this).setTitle("Allumé, mais pas garanti")
                .setMessage("Il reste des choses à régler plus bas. Tant qu'elles ne le sont pas, ton téléphone peut empêcher le réveil de sonner.")
                .setPositiveButton("OK", null).show();
    }

    /** Ligne de réglage : nom à gauche, valeur à droite. */
    private void option(LinearLayout card, String title, String value, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(this, 56));
        r.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 10));
        r.setBackground(Ui.ripple(this, Ui.CARD, 0));
        r.addView(Ui.text(this, title, 16, Ui.TXT, false), new LinearLayout.LayoutParams(-2, -2));
        TextView v = Ui.text(this, value, 15, Ui.AMBER, false);
        v.setGravity(Gravity.END);
        v.setMaxLines(2);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = Ui.dp(this, 16);
        r.addView(v, p);
        r.setOnClickListener(l);
        line(card, r);
    }

    private void choice(LinearLayout card, String title, String[] labels, int[] values, String key, int current) {
        int sel = 0;
        for (int i = 0; i < values.length; i++) if (values[i] == current) sel = i;
        option(card, title, labels[sel], choose(title, labels, values, key, sel));
    }

    private View.OnClickListener choose(final String title, final String[] labels, final int[] values, final String key, final int sel) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this).setTitle(title)
                        .setSingleChoiceItems(labels, sel, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                Store.p(MainActivity.this).edit().putInt(key, values[w]).commit();
                                d.dismiss();
                                render();
                            }
                        }).show();
            }
        };
    }

    private void settings() {
        section("Réglages");
        LinearLayout c = card();
        choice(c, "Son", new String[] {"Sirène", "Alarme du téléphone"}, new int[] {0, 1}, "sound", Store.sound(this));
        choice(c, "Rappel", new String[] {"Toutes les 2 min", "Toutes les 5 min", "Toutes les 10 min", "Toutes les 15 min"},
                new int[] {2, 5, 10, 15}, "reminder", Store.reminder(this));
        choice(c, "Pour arrêter", new String[] {"Appui long", "1 calcul", "2 calculs", "4 calculs"},
                new int[] {0, 1, 2, 4}, "challenge", Store.challenge(this));
        option(c, "Chaque nuit", Store.everyNight(this) ? "Oui" : "Non, une seule fois", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.p(MainActivity.this).edit().putBoolean("every", !Store.everyNight(MainActivity.this)).commit();
                render();
            }
        });
        final String w = Store.words(this);
        option(c, "Messages", w.trim().isEmpty() ? "Tous" : w, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final EditText e = new EditText(MainActivity.this);
                e.setInputType(InputType.TYPE_CLASS_TEXT);
                e.setText(w);
                new AlertDialog.Builder(MainActivity.this).setTitle("Noms ou mots, séparés par des virgules")
                        .setMessage("Laisse vide pour être réveillé par tous les messages Telegram.").setView(e)
                        .setNegativeButton("Annuler", null)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int i) {
                                Store.p(MainActivity.this).edit().putString("words", e.getText().toString()).commit();
                                render();
                            }
                        }).show();
            }
        });
        option(c, "Journal", "Voir", new View.OnClickListener() {
            @Override public void onClick(View v) {
                String log = Store.p(MainActivity.this).getString("log", "").trim();
                new AlertDialog.Builder(MainActivity.this).setTitle("Journal")
                        .setMessage(log.isEmpty() ? "Rien pour l'instant." : log).setPositiveButton("Fermer", null).show();
            }
        });
    }
}
