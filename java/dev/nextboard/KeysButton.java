package dev.nextboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Opens NextBoard's first page, held the page that was used last. With Ctrl or the like on, or all selected in a terminal, its name, and a tap ends that. */
final class KeysButton extends View {
    private final Deck deck;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sign = new Paint();
    private String on = "";

    KeysButton(Deck d) {
        super(d.getContext());
        deck = d;
        p.setTextSize(d.dp(14));
        setBackground(d.face(0, 14));
        setOnClickListener(v -> { Deck.tick(v); if (d.keys.meta() != 0 || d.keys.all()) d.keys.release(); else d.show(Deck.ALL); });
        setOnLongClickListener(v -> { d.show(d.used); return true; });
        refresh();
    }
    void refresh() {
        StringBuilder s = new StringBuilder();
        for (int m : Keys.MODIFIERS) if ((deck.keys.meta() & m) != 0) s.append(s.length() > 0 ? "+" : "").append(Keys.name(m));
        if (deck.keys.all()) s.append(Deck.say("All", "همه"));
        on = s.toString();
        setContentDescription(on.isEmpty() ? "NextBoard" : on);
        invalidate();
    }
    int width() { return on.isEmpty() ? deck.dp(48) : Math.max(deck.dp(48), Math.round(p.measureText(on)) + deck.dp(32)); }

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
        c.translate(x - 12 * u, y - 12 * u);
        c.scale(u, u);
        Sign.logo(c, sign, deck.text, deck.accent, deck.onAccent);
    }
}
