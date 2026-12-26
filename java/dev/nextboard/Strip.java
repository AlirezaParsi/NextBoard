package dev.nextboard;

import android.annotation.SuppressLint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.IntFunction;

/** What was found, side by side in one low row above the keyboard, so that the app stays in sight. The rest is made while one swipes to it. */
@SuppressLint("ViewConstructor")
final class Strip extends HorizontalScrollView {
    private static final int MORE = 12;
    private final Deck deck;
    private final LinearLayout row;
    private IntFunction<View> make;
    int count;

    Strip(Deck d) {
        super(d.getContext());
        deck = d;
        setHorizontalScrollBarEnabled(false);
        setLayoutDirection(LAYOUT_DIRECTION_LTR); // like the suggestions of the keyboard
        row = new LinearLayout(getContext());
        row.setPadding(d.dp(5), 0, d.dp(5), d.dp(6));
        addView(row, new LayoutParams(-2, -1));
    }
    /** [none]: what stands there when there is nothing. */
    void show(int n, IntFunction<View> how, String none) {
        row.removeAllViews();
        count = n;
        make = how;
        scrollTo(0, 0);
        if (n > 0) { more(); post(fill); return; }
        TextView t = deck.label(none, 13, deck.dim);
        t.setPadding(deck.dp(11), 0, deck.dp(11), 0);
        row.addView(t, new LinearLayout.LayoutParams(-2, -1));
    }
    private void more() {
        for (int i = row.getChildCount(), end = Math.min(count, i + MORE); i < end; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -1);
            p.setMargins(deck.dp(3), 0, deck.dp(3), 0);
            row.addView(make.apply(i), p);
        }
    }
    /** Some more than is seen, a few at a time: all at once would hold up the letters. */
    private final Runnable fill = this::fill;
    private void fill() { if (row.getChildCount() < count && row.getWidth() - getScrollX() < 3 * getWidth()) { more(); removeCallbacks(fill); post(fill); } }
    View first() { return row.getChildAt(0); }
    @Override protected void onScrollChanged(int l, int t, int was, int top) {
        super.onScrollChanged(l, t, was, top);
        if (make != null) { removeCallbacks(fill); post(fill); }
    }
}
