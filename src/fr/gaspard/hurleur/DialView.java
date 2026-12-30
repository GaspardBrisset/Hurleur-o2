package fr.gaspard.hurleur;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import java.util.Calendar;

/** Cadran de 24 h : l'arc montre la plage, le centre est le bouton marche/arrêt. */
public class DialView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean on, pressed;
    private int start, end;
    private String sub = "";

    public DialView(Context c) { super(c); setClickable(true); setFocusable(true); }

    void set(boolean on, int start, int end, String sub) {
        this.on = on; this.start = start; this.end = end; this.sub = sub;
        setContentDescription((on ? "Allumé, " : "Éteint, ") + sub + ". Toucher pour " + (on ? "éteindre" : "allumer"));
        invalidate();
    }

    private float d(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, Math.round(Math.min(width, d(300))));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float dx = e.getX() - getWidth() / 2f, dy = e.getY() - getHeight() / 2f;
        boolean in = Math.hypot(dx, dy) <= getHeight() / 2f - d(48);
        if (e.getAction() == MotionEvent.ACTION_DOWN && !in) return false;
        if (e.getAction() == MotionEvent.ACTION_DOWN) { pressed = true; invalidate(); }
        if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) { pressed = false; invalidate(); }
        return super.onTouchEvent(e);
    }

    private void dot(Canvas c, float cx, float cy, float r, float minutes, float size, int color) {
        double a = Math.toRadians(minutes / 4 - 90);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawCircle(cx + (float) (r * Math.cos(a)), cy + (float) (r * Math.sin(a)), size, p);
    }

    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, R = getHeight() / 2f - d(16);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(d(16));
        p.setColor(Ui.CARD);
        c.drawCircle(cx, cy, R, p);
        int len = ((end - start) + 1440) % 1440;
        if (len == 0) len = 1440;
        p.setColor(on ? Ui.AMBER : Ui.LINE);
        c.drawArc(new RectF(cx - R, cy - R, cx + R, cy + R), start / 4f - 90, len / 4f, false, p);

        for (int h = 0; h < 24; h++) if (h % 6 != 0) dot(c, cx, cy, R - d(18), h * 60, d(1.2f), Ui.LINE);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setTextSize(d(12));
        p.setColor(Ui.DIM);
        float rt = R - d(20);
        c.drawText("0", cx, cy - rt + d(4), p);
        c.drawText("12", cx, cy + rt + d(4), p);
        c.drawText("6", cx + rt, cy + d(4), p);
        c.drawText("18", cx - rt, cy + d(4), p);

        Calendar n = Calendar.getInstance();
        float now = n.get(Calendar.HOUR_OF_DAY) * 60 + n.get(Calendar.MINUTE);
        dot(c, cx, cy, R, now, d(7), Ui.BG);
        dot(c, cx, cy, R, now, d(4.5f), Ui.TXT);

        float rb = (R - d(36)) * (pressed ? 0.96f : 1f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? Ui.AMBER_DARK : Ui.CARD);
        c.drawCircle(cx, cy, rb, p);
        Logo.draw(c, cx, cy - d(34), d(62), on ? Ui.AMBER : Ui.DIM);
        p.setColor(on ? Ui.AMBER : Ui.TXT);
        p.setTextSize(d(27));
        c.drawText(on ? "Allumé" : "Éteint", cx, cy + d(26), p);
        p.setTypeface(Typeface.DEFAULT);
        p.setTextSize(d(14));
        p.setColor(on ? Ui.TXT : Ui.DIM);
        c.drawText(sub, cx, cy + d(50), p);
    }
}
