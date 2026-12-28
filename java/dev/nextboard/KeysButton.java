package dev.nextboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;

/** Opens the computer keys. Drawn like Gboard's icons; with Ctrl or the like on, or all selected in a terminal, its name, and a tap ends that. Behind a sum its result, and a tap writes it. */
final class KeysButton extends View {
    private final Deck deck;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String on = "";
    /** What the sum before the cursor makes. */
    private Sum sum;

    KeysButton(Deck d) {
        super(d.getContext());
        deck = d;
        p.setTextSize(d.dp(14));
        setBackground(d.face(0, 14));
        setOnClickListener(v -> { Deck.tick(v); if (d.keys.meta() != 0 || d.keys.all()) d.keys.release(); else if (sum != null) write(); else d.show(2); });
        refresh();
    }
    void refresh() {
        StringBuilder s = new StringBuilder();
        for (int m : Keys.MODIFIERS) if ((deck.keys.meta() & m) != 0) s.append(s.length() > 0 ? "+" : "").append(Keys.name(m));
        if (deck.keys.all()) s.append(Deck.say("All", "همه"));
        on = s.length() == 0 && sum != null ? "= " + sum.result : s.toString();
        setContentDescription(on.isEmpty() ? Deck.say("Computer keys", "کلیدهای کامپیوتر") : on);
        invalidate();
    }
    /** Something was typed. shortcut: only after a touch on the keyboard, so a result stays there when the cursor is moved in the app; the tap on it looks again. */
    void typed() { removeCallbacks(look); postDelayed(look, 120); }
    private final Runnable look = this::look;
    private void look() {
        EditorInfo e = deck.ime.getCurrentInputEditorInfo();
        InputConnection to = deck.keys.app();
        // no text field, or a password
        int type = e == null ? 0 : e.inputType, kind = type & InputType.TYPE_MASK_CLASS, how = type & InputType.TYPE_MASK_VARIATION;
        boolean secret = kind == InputType.TYPE_CLASS_TEXT ? how == InputType.TYPE_TEXT_VARIATION_PASSWORD || how == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD || how == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            : kind == InputType.TYPE_CLASS_NUMBER && how == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        if (to == null || kind == 0 || secret || deck.keys.meta() != 0 || "0".equals(Settings.read(deck.ime).get("calc"))) { show(null); return; }
        // the app may take its time to answer
        deck.work.execute(() -> { Sum s = Sum.of(to.getTextBeforeCursor(Sum.LONGEST + 1, 0)); post(() -> show(to == deck.keys.app() ? s : null)); });
    }
    void show(Sum s) {
        if (s == sum || s != null && sum != null && s.result.equals(sum.result)) { sum = s; return; }
        sum = s;
        refresh();
    }
    /** In place of the sum, or behind its "=". What is there now counts, not what was there when the result came. */
    private void write() {
        InputConnection to = deck.keys.app();
        show(null);
        if (to == null) return;
        deck.work.execute(() -> {
            Sum s = Sum.of(to.getTextBeforeCursor(Sum.LONGEST + 1, 0));
            post(() -> {
                if (s == null || to != deck.keys.app()) return;
                to.beginBatchEdit();
                to.finishComposingText();
                if (!s.ended) to.deleteSurroundingText(s.length, 0);
                to.commitText(s.result, 1);
                to.endBatchEdit();
            });
        });
    }

    int width() { return on.isEmpty() ? deck.dp(48) : Math.max(deck.dp(48), Math.round(p.measureText(on)) + deck.dp(32)); }

    void place(int x, int y, int w, int h) {
        FrameLayout.LayoutParams l = (FrameLayout.LayoutParams) getLayoutParams();
        if (l.leftMargin == x && l.topMargin == y && l.width == w && l.height == h) return;
        l.leftMargin = x; l.topMargin = y; l.width = w; l.height = h;
        setLayoutParams(l);
    }

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, u = deck.dp(1);
        p.setStyle(Paint.Style.FILL);
        if (!on.isEmpty()) {
            float w = p.measureText(on) / 2 + 12 * u;
            p.setColor(deck.accent);
            c.drawRoundRect(x - w, y - 16 * u, x + w, y + 16 * u, 14 * u, 14 * u, p);
            p.setColor(deck.onAccent);
            c.drawText(on, x - p.measureText(on) / 2, y - (p.ascent() + p.descent()) / 2, p);
            return;
        }
        // a small screen with >_
        p.setColor(deck.text);
        c.drawRoundRect(x - 11 * u, y - 9 * u, x + 11 * u, y + 9 * u, 4 * u, 4 * u, p);
        p.setColor(deck.base);
        p.setStrokeWidth(2 * u);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLines(new float[] { x - 6 * u, y - 4 * u, x - 2 * u, y, x - 2 * u, y, x - 6 * u, y + 4 * u, x + u, y + 4 * u, x + 6 * u, y + 4 * u }, p);
    }
}
