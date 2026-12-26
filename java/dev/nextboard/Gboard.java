package dev.nextboard;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.LinearLayout;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** What we know of Gboard's own window: a few names of views it keeps in every version, and its words for its buttons. */
final class Gboard {
    static final String CLIPBOARD = "Clipboard", EDIT = "Text editing", CLOSE = "Close features menu", EMOJI = "Emoji keyboard", SCAN = "Scan Text";
    private final Context app;
    private final View window;
    /** The English word and what the button is called in Gboard's language. */
    private final Map<String, Set<String>> words = new HashMap<>(Map.of(CLIPBOARD, one(CLIPBOARD), EDIT, one(EDIT), CLOSE, one(CLOSE), EMOJI, one(EMOJI)));
    { Set<String> s = one(SCAN); for (String e : new String[] { SCAN, "Scan Text with OCR", "Scan text with OCR" }) { s.add(e); words.put(e, s); } } // its label, and what it says to a blind user
    private static Set<String> one(String s) { return new HashSet<>(Set.of(s)); }

    Gboard(Context c, View window) {
        app = c;
        this.window = window;
        new Thread(this::learn, Start.TAG).start();
    }

    /** Its texts have no names, but the English ones are known: whatever text has one of them in English is the word in its language too. */
    private void learn() {
        try {
            Configuration en = new Configuration(app.getResources().getConfiguration());
            en.setLocale(Locale.ENGLISH);
            Resources now = app.getResources(), english = app.createConfigurationContext(en).getResources();
            int type = 0;
            for (int t = 1; t < 0x60 && type == 0; t++) try { if (now.getResourceTypeName(0x7f000000 | t << 16).equals("string")) type = 0x7f000000 | t << 16; } catch (Resources.NotFoundException e) { }
            if (type == 0) return;
            for (int id = type, missing = 0; missing < 2000 && id < type + 0xffff; id++) {
                CharSequence e = english.getText(id, null);
                missing = e == null ? missing + 1 : 0;
                Set<String> w = e == null ? null : words.get(e.toString());
                if (w != null) synchronized (words) { w.add(now.getText(id).toString()); }
            }
        } catch (Throwable e) { Log.e(Start.TAG, "words", e); }
    }
    boolean is(View v, String word) {
        CharSequence d = v.getContentDescription();
        synchronized (words) { return d != null && words.get(word).contains(d.toString()); }
    }

    View named(String id) {
        int n = app.getResources().getIdentifier(id, "id", app.getPackageName());
        View v = n == 0 ? null : window.findViewById(n);
        return v != null && v.isShown() ? v : null;
    }
    /** The whole keyboard with its toolbar, in the window. Null: not there now. */
    Rect place() {
        View v = named("keyboard_holder");
        return v == null || v.getWidth() == 0 || v.getHeight() == 0 ? null : at(v);
    }
    static Rect at(View v) {
        int[] p = new int[2];
        v.getLocationInWindow(p);
        return new Rect(p[0], p[1], p[0] + Math.round(v.getWidth() * v.getScaleX()), p[1] + v.getHeight());
    }

    private View menu() { return named("key_pos_header_access_points_menu"); }
    boolean menuOpen() { View m = menu(); return m != null && is(m, CLOSE); }
    /** Its emoji page, or the search there, which has letters again. */
    boolean emojiOpen() {
        if (named("key_pos_back_to_prime") != null && !numbersOpen()) return true;
        for (String id : new String[] { "expandable_header_selected_category_container", "keyboard_expression_header_container", "key_pos_search_header_cancel" })
            if (named(id) != null) return true;
        return false;
    }
    /** Its numbers and signs, ?123: they have the ABC key of the emoji page too. */
    boolean numbersOpen() { return named("key_pos_back_to_prime") != null && named("key_pos_space") != null; }
    /** The emoji button in its menu. [refused]: the one that is off for this field, its name goes on with why. */
    View emojiTile(boolean refused) {
        View all = menuOpen() ? named("keyboard_holder") : null;
        return all == null ? null : find(all, v -> {
            CharSequence d = v.getContentDescription();
            if (d == null || !refused) return d != null && v.isClickable() && is(v, EMOJI);
            synchronized (words) { for (String w : words.get(EMOJI)) if (d.length() > w.length() && d.toString().startsWith(w)) return true; }
            return false;
        });
    }
    /** Make it look like the others: a tap on it works, by us. */
    static void light(View v) {
        if (!v.isEnabled()) v.setEnabled(true);
        if (v.getAlpha() < 1) v.setAlpha(1);
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) light(((ViewGroup) v).getChildAt(i));
    }
    /** The tabs below its emoji: emoji, GIFs, stickers, emoticons. Among its numbers: what the space bar is in. */
    View emojiTabs() {
        View abc = named("key_pos_back_to_prime");
        if (abc == null) return null;
        for (ViewParent p = abc.getParent(); p instanceof ViewGroup; p = p.getParent()) {
            ViewGroup g = (ViewGroup) p;
            if (g.getChildCount() < 3) continue;
            View wide = null;
            for (int i = 0; i < g.getChildCount(); i++) if (wide == null || g.getChildAt(i).getWidth() > wide.getWidth()) wide = g.getChildAt(i);
            return wide instanceof ViewGroup && wide.getHeight() < abc.getHeight() * 2 ? wide : null;
        }
        return null;
    }
    static View after(View v) { ViewGroup p = (ViewGroup) v.getParent(); return p.getChildAt(p.indexOfChild(v) + 1); }
    /** False: they are there already. */
    boolean tapLetters() { View v = named("key_pos_back_to_prime"); if (v != null) tap(v); return v != null; }

    /** The part of the toolbar between the menu button and the microphone: buttons, or while typing suggestions. */
    LinearLayout strip() {
        View m = menu();
        if (m == null || !(m.getParent() instanceof ViewGroup)) return null;
        ViewGroup p = (ViewGroup) m.getParent();
        for (int i = 0; i < p.getChildCount(); i++) if (p.getChildAt(i) instanceof LinearLayout && p.getChildAt(i).isShown()) return (LinearLayout) p.getChildAt(i);
        return null;
    }
    static View find(View v, Predicate<View> what) {
        if (v.getVisibility() != View.VISIBLE) return null;
        if (what.test(v)) return v;
        if (v instanceof ViewGroup) for (int i = ((ViewGroup) v).getChildCount() - 1; i >= 0; i--) {
            View f = find(((ViewGroup) v).getChildAt(i), what);
            if (f != null) return f;
        }
        return null;
    }
    /** Is Gboard's button [word] at this place of the window? */
    boolean hit(String word, int x, int y) {
        View all = named("keyboard_holder");
        Rect r = new Rect();
        return all != null && find(all, v -> v.isClickable() && is(v, word) && v.getGlobalVisibleRect(r) && at(v).contains(x, y)) != null;
    }

    void tapMenu() { View m = menu(); if (m != null) tap(m); }
    /** Tap one of Gboard's buttons for the user; what lies over the keyboard does not matter. */
    void tap(View m) {
        View all = named("keyboard_holder");
        if (all == null) return;
        Rect a = at(all), b = at(m);
        long t = SystemClock.uptimeMillis();
        for (int action : new int[] { MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP }) {
            MotionEvent e = MotionEvent.obtain(t, t + 20 * action, action, b.centerX() - a.left, b.centerY() - a.top, 0);
            e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            all.dispatchTouchEvent(e);
            e.recycle();
        }
    }
}
