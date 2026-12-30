package fr.gaspard.hurleur;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Le logo : une lune qui crie. Dessiné sur une grille de 100. */
final class Logo {
    private Logo() {}

    static void draw(Canvas c, float cx, float cy, float size, int color) {
        c.save();
        c.translate(cx - size / 2, cy - size / 2);
        c.scale(size / 100, size / 100);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        Path moon = new Path(), cut = new Path();
        moon.addCircle(40, 54, 30, Path.Direction.CW);
        cut.addCircle(53, 41, 26, Path.Direction.CW);
        moon.op(cut, Path.Op.DIFFERENCE);
        c.drawPath(moon, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int r = 12; r <= 40; r += 14) c.drawArc(new RectF(50 - r, 46 - r, 50 + r, 46 + r), -75, 74, false, p);
        c.restore();
    }
}
