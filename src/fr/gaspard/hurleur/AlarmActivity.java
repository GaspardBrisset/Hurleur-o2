package fr.gaspard.hurleur;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.graphics.Typeface;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Random;

/** Écran du réveil, par-dessus l'écran verrouillé. */
public class AlarmActivity extends Activity {
    private final Handler handler = new Handler();
    private final Random rnd = new Random();
    private TextView clock, title, text, question, answer, info, snooze;
    private String typed = "";
    private int a, b, left;
    private boolean done;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 27) {
            try {
                Activity.class.getMethod("setShowWhenLocked", boolean.class).invoke(this, true);
                Activity.class.getMethod("setTurnScreenOn", boolean.class).invoke(this, true);
            } catch (Exception ignored) { }
        }
        WindowManager.LayoutParams w = getWindow().getAttributes();
        w.screenBrightness = 0.35f;   // réveille par le son, sans éblouir
        getWindow().setAttributes(w);
        build();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (done && Store.state(this) != Store.IDLE) build();
    }

    @Override protected void onResume() { super.onResume(); handler.removeCallbacks(tick); handler.post(tick); }
    @Override protected void onPause() { handler.removeCallbacks(tick); super.onPause(); }
    @Override public void onBackPressed() { if (done) super.onBackPressed(); }

    // Les touches de volume ne coupent pas le réveil.
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (!done && (k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_MUTE)) return true;
        return super.dispatchKeyEvent(e);
    }

    private LinearLayout root() {
        LinearLayout l = Ui.col(this);
        l.setPadding(Ui.dp(this, 24), Ui.dp(this, 28), Ui.dp(this, 24), Ui.dp(this, 24));
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.BG);
        sv.addView(l);
        setContentView(sv);
        return l;
    }

    private TextView centered(LinearLayout l, String s, float sp, int color, boolean bold, int top) {
        TextView t = Ui.text(this, s, sp, color, bold);
        t.setGravity(Gravity.CENTER);
        l.addView(t, Ui.lp(this, top));
        return t;
    }

    private void build() {
        done = false;
        typed = "";
        left = Store.challenge(this);
        LinearLayout l = root();
        clock = centered(l, "", 76, Ui.TXT, false, 0);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        title = centered(l, "", 20, Ui.AMBER, true, 4);
        text = centered(l, "", 16, Ui.TXT, false, 6);
        text.setMaxLines(3);
        text.setEllipsize(TextUtils.TruncateAt.END);
        info = centered(l, "", 14, Ui.DIM, false, 14);

        snooze = Ui.button(this, "Rappel dans " + Store.reminder(this) + " min", Ui.CARD, Ui.TXT, 17, new View.OnClickListener() {
            @Override public void onClick(View v) { Alarms.snooze(AlarmActivity.this, false); refresh(); }
        });

        if (left == 0) {
            final TextView hold = Ui.button(this, "Maintenir 3 secondes pour arrêter", Ui.AMBER, Ui.BG, 18, null);
            final Runnable end = new Runnable() { @Override public void run() { finished(); } };
            hold.setOnTouchListener(new View.OnTouchListener() {
                @Override public boolean onTouch(View v, MotionEvent e) {
                    if (e.getAction() == MotionEvent.ACTION_DOWN) {
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        hold.setText("Continue d'appuyer…");
                        handler.postDelayed(end, 3000);
                    } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                        handler.removeCallbacks(end);
                        hold.setText("Maintenir 3 secondes pour arrêter");
                    }
                    return true;
                }
            });
            l.addView(hold, Ui.lp(this, 28));
        } else {
            question = centered(l, "", 34, Ui.TXT, true, 10);
            answer = centered(l, "", 34, Ui.AMBER, true, 0);
            String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"Effacer", "0", "OK"}};
            for (String[] row : rows) {
                LinearLayout r = new LinearLayout(this);
                for (final String k : row) {
                    boolean ok = k.equals("OK");
                    TextView t = Ui.button(this, k, ok ? Ui.AMBER : Ui.CARD, ok ? Ui.BG : Ui.TXT, k.length() > 2 ? 16 : 24, new View.OnClickListener() {
                        @Override public void onClick(View v) { key(k); }
                    });
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 60), 1);
                    p.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
                    r.addView(t, p);
                }
                l.addView(r, new LinearLayout.LayoutParams(-1, -2));
            }
            ask();
        }
        l.addView(snooze, Ui.lp(this, 18));
        refresh();
    }

    private void ask() {
        a = 12 + rnd.nextInt(38);
        b = 6 + rnd.nextInt(33);
        typed = "";
        question.setText(a + " + " + b + " = ?");
        answer.setText(" ");
    }

    private void key(String k) {
        if (k.equals("Effacer")) typed = "";
        else if (k.equals("OK")) {
            if (typed.equals(String.valueOf(a + b))) {
                if (--left <= 0) { finished(); return; }
            }
            ask();
            return;
        } else if (typed.length() < 3) typed += k;
        answer.setText(typed.isEmpty() ? " " : typed);
    }

    private void refresh() {
        if (done) return;
        int st = Store.state(this);
        if (st == Store.IDLE) { finish(); return; }
        clock.setText(Store.hm(System.currentTimeMillis()));
        title.setText(Store.p(this).getString("title", ""));
        text.setText(Store.p(this).getString("text", ""));
        String what = Store.challenge(this) == 0 ? "" : left > 1 ? "\nEncore " + left + " calculs pour arrêter" : "\nEncore 1 calcul pour arrêter";
        info.setText((st == Store.WAITING ? "Ça resonne à " + Store.hm(Store.p(this).getLong("next", 0)) : "Réveille-toi !") + what);
        snooze.setVisibility(st == Store.WAITING ? View.GONE : View.VISIBLE);
    }

    private void finished() {
        done = true;
        Alarms.stop(this);
        Store.log(this, "Réveil confirmé");
        LinearLayout l = root();
        l.setGravity(Gravity.CENTER);
        centered(l, "Réveil arrêté", 30, Ui.TXT, true, 0);
        final Intent tg = getPackageManager().getLaunchIntentForPackage(Store.p(this).getString("pkg", ""));
        if (tg != null) {
            l.addView(Ui.button(this, "Ouvrir Telegram", Ui.AMBER, Ui.BG, 18, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        try {
                            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
                            Class<?> cb = Class.forName("android.app.KeyguardManager$KeyguardDismissCallback");
                            KeyguardManager.class.getMethod("requestDismissKeyguard", Activity.class, cb).invoke(km, AlarmActivity.this, null);
                        } catch (Exception ignored) { }
                    }
                    startActivity(tg);
                    finish();
                }
            }), Ui.lp(this, 28));
        }
        l.addView(Ui.button(this, "Fermer", Ui.CARD, Ui.TXT, 18, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }), Ui.lp(this, 12));
    }
}
