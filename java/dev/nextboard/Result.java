package dev.nextboard;

import android.annotation.SuppressLint;
import android.graphics.drawable.InsetDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.TextView;

/** In the middle of Gboard's toolbar: what the sum before the cursor makes, alone and with the sum, or the clip whose short word was typed. A tap puts what stands there in place of what was typed. */
@SuppressLint("ViewConstructor")
final class Result extends LinearLayout {
    private final Deck deck;
    private final TextView alone, whole;
    private Sum sum;
    private Clips.Named clip;

    Result(Deck d) {
        super(d.getContext());
        deck = d;
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setGravity(Gravity.CENTER);
        setClickable(true); // Gboard's buttons below get no touch between the two
        alone = part(d.accent, d.onAccent, false);
        whole = part(d.special, d.text, true);
    }
    private TextView part(int fill, int color, boolean all) {
        TextView t = deck.label("", 15, color);
        t.setTextDirection(View.TEXT_DIRECTION_LTR);
        t.setEllipsize(TextUtils.TruncateAt.START); // its end is what counts
        t.setBackground(new InsetDrawable(deck.face(fill, 16), deck.dp(3), deck.dp(6), deck.dp(3), deck.dp(6)));
        t.setPadding(deck.dp(15), 0, deck.dp(15), 0);
        t.setOnClickListener(v -> { Deck.tick(v); write(all); });
        addView(t, new LayoutParams(-2, -1));
        return t;
    }
    boolean has() { return sum != null || clip != null; }

    /** Something was typed. */
    void typed() { look(120); }
    private void look(long wait) { removeCallbacks(look); postDelayed(look, wait); }
    private final Runnable look = this::look;
    private void look() {
        EditorInfo e = deck.ime.getCurrentInputEditorInfo();
        InputConnection to = deck.keys.app();
        // no text field, or a password
        int type = e == null ? 0 : e.inputType, kind = type & InputType.TYPE_MASK_CLASS, how = type & InputType.TYPE_MASK_VARIATION;
        boolean secret = kind == InputType.TYPE_CLASS_TEXT ? how == InputType.TYPE_TEXT_VARIATION_PASSWORD || how == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD || how == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            : kind == InputType.TYPE_CLASS_NUMBER && how == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        if (to == null || kind == 0 || secret || deck.keys.meta() != 0 || deck.editor.names()) { show(null, null); return; }
        boolean sums = !"0".equals(Settings.read(deck.ime).get("calc"));
        // the app may take its time to answer
        deck.work.execute(() -> {
            CharSequence t = to.getTextBeforeCursor(Sum.LONGEST + 1, 0);
            Sum s = sums ? Sum.of(t) : null;
            Clips.Named c = s == null ? deck.clips.named(word(t)) : null;
            post(() -> { if (to == deck.keys.app()) show(s, c); else show(null, null); });
        });
    }
    /** The one the cursor is right behind. */
    private static String word(CharSequence t) {
        if (t == null) return "";
        int from = t.length();
        while (from > 0 && !Character.isWhitespace(t.charAt(from - 1))) from--;
        return from == 0 && t.length() > Sum.LONGEST ? "" : t.subSequence(from, t.length()).toString(); // cut off
    }
    void show(Sum s, Clips.Named c) {
        removeCallbacks(look);
        // the message may be sent, or the cursor moved in the app, and nobody tells
        if (s != null || c != null) look(700);
        boolean same = s == null ? sum == null : sum != null && s.whole.equals(sum.whole);
        same &= c == null ? clip == null : clip != null && c.id == clip.id && c.head.equals(clip.head);
        sum = s;
        clip = c;
        if (same) return;
        alone.setVisibility(c == null ? VISIBLE : GONE);
        whole.setEllipsize(c == null ? TextUtils.TruncateAt.START : TextUtils.TruncateAt.END);
        whole.setTextDirection(c == null ? View.TEXT_DIRECTION_LTR : View.TEXT_DIRECTION_FIRST_STRONG);
        if (c != null) whole.setText(c.head.replace('\n', ' '));
        if (s != null) { alone.setText(s.result); alone.setContentDescription("= " + s.result); whole.setText(s.whole); } // a 9 alone would sound like the key
        deck.invalidate(); // it finds the place
    }
    /** What is there now counts, not what was there when the result came. */
    private void write(boolean all) {
        InputConnection to = deck.keys.app();
        boolean named = clip != null;
        show(null, null);
        if (to == null) return;
        if (named) {
            deck.work.execute(() -> { String w = word(to.getTextBeforeCursor(Sum.LONGEST + 1, 0)); Clips.Named c = deck.clips.named(w); if (c != null) deck.clips.instead(to, c.id, w.length()); });
            return;
        }
        deck.work.execute(() -> {
            Sum s = Sum.of(to.getTextBeforeCursor(Sum.LONGEST + 1, 0));
            post(() -> {
                if (s == null || to != deck.keys.app()) return;
                to.beginBatchEdit();
                to.finishComposingText();
                to.deleteSurroundingText(s.length, 0);
                to.commitText(all ? s.whole : s.result, 1);
                to.endBatchEdit();
            });
        });
    }
}
