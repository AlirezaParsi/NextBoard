package dev.nextboard;

import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.view.Gravity;
import android.widget.TextView;

/** One sign, with what is seen of it in the middle: every font leaves other room around its own, and then some stand too low. Clock and magnifier are drawn here, like the keyboard's own icons. */
@SuppressLint({ "ViewConstructor", "AppCompatCustomView" })
final class Sign extends TextView {
    static final String CLOCK = "◷", SEARCH = "⌕";
    /** Size of a drawn icon, and the units it is drawn in. */
    private static final int ICON = 22, UNITS = 24;
    private final Deck deck;
    /** Signs smaller than this are drawn larger, half as large again at most. In dp. */
    private final float least;
    /** False for what has its place in a line, like a comma. */
    boolean middle = true;
    private final Rect ink = new Rect();
    private String of;
    private float size;

    Sign(Deck d, String s, float sp, int color, float least) {
        super(d.getContext());
        deck = d;
        this.least = least;
        setText(s);
        setTextSize(sp);
        setTextColor(color);
        setGravity(Gravity.CENTER);
        setSingleLine();
        setIncludeFontPadding(false);
    }

    private static Path icon(String s) {
        Path p = new Path();
        if (s.equals(CLOCK)) {
            p.addCircle(12, 12, 8.5f, Path.Direction.CW);
            p.moveTo(12, 7.2f); p.lineTo(12, 12.3f); p.lineTo(15.4f, 14.3f);
        } else if (s.equals(SEARCH)) {
            p.addCircle(10.2f, 10.2f, 6, Path.Direction.CW);
            p.moveTo(14.5f, 14.5f); p.lineTo(20, 20);
        } else return null;
        return p;
    }
    private static void pen(Paint p, int color) {
        p.setAntiAlias(true);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.9f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }
    /** The same icon for the beginning of a line of text. */
    static ShapeDrawable before(Deck deck, String s, int color, float dp) {
        ShapeDrawable d = new ShapeDrawable(new PathShape(icon(s), UNITS, UNITS));
        pen(d.getPaint(), color);
        d.setIntrinsicWidth(deck.dp(dp));
        d.setIntrinsicHeight(deck.dp(dp));
        return d;
    }

    private final Paint pen = new Paint();
    @Override protected void onDraw(Canvas c) {
        String s = getText().toString();
        Path icon = icon(s);
        if (!middle || s.isEmpty()) { super.onDraw(c); return; }
        c.save();
        c.translate(getScrollX() + getWidth() / 2f, getScrollY() + getHeight() / 2f);
        if (icon != null) {
            float by = deck.dp(ICON) / (float) UNITS;
            c.scale(by, by);
            c.translate(-UNITS / 2f, -UNITS / 2f);
            pen(pen, getCurrentTextColor());
            c.drawPath(icon, pen);
        } else {
            Paint p = getPaint();
            if (!s.equals(of) || size != p.getTextSize()) { p.getTextBounds(s, 0, s.length(), ink); of = s; size = p.getTextSize(); }
            float w = Math.max(1, ink.width()), h = Math.max(1, ink.height()), by = Math.max(1, Math.min(1.5f, deck.dp(least) / Math.max(w, h)));
            by = Math.min(by, Math.min((getWidth() - deck.dp(2)) / w, (getHeight() - deck.dp(4)) / h)); // a turtle is larger than its place
            c.scale(by, by);
            p.setColor(getCurrentTextColor());
            c.drawText(s, -ink.exactCenterX(), -ink.exactCenterY(), p);
        }
        c.restore();
    }
}
