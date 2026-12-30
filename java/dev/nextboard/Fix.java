package dev.nextboard;

import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.Locale;
import java.util.Set;

/** The page that puts a text right: Tidy on the phone, Fix and Cleaner by the AI the user chose, and the way through all versions. Of a selected part, or of the whole field. */
final class Fix {
    /** More than any message. What is longer could come back cut off. */
    private static final int MOST = 100_000;
    private final Deck deck;
    private Versions versions;
    /** The question on its way, and which button it was. */
    private Ai ai;
    private int asked;
    TextView where, first, back, on;
    private final TextView[] go = new TextView[5];
    private String told = "";

    Fix(Deck d) { deck = d; }

    /** What stands in the field. */
    private static final class Field {
        final String before, marked, after, all;
        Field(CharSequence b, CharSequence m, CharSequence a) { before = b.toString(); marked = m == null ? "" : m.toString(); after = a.toString(); all = before + marked + after; }
        String some() { return marked.isEmpty() ? all : marked; }
        String with(String s) { return marked.isEmpty() ? s : before + s + after; }
    }
    /** Not on the main thread: the app may take its time. Null when it does not tell, or not all of it. */
    private static Field read(InputConnection to) {
        CharSequence b = to.getTextBeforeCursor(MOST, 0), m = to.getSelectedText(0), a = to.getTextAfterCursor(MOST, 0);
        return b == null || a == null || b.length() >= MOST || a.length() >= MOST ? null : new Field(b, m, a);
    }
    private Versions versions() { if (versions == null) versions = new Versions(new File(deck.ime.getFilesDir(), "nextboard.versions")); return versions; }

    // ---- the page

    View page() {
        told = "";
        LinearLayout p = deck.keys.page();
        first = button(Deck.say("Original", "متن اصلی"), () -> step(-Integer.MAX_VALUE));
        back = button("‹", () -> step(-1));
        on = button("›", () -> step(1));
        Deck.name(back, Deck.say("One version back", "یک نسخه قبل"));
        Deck.name(on, Deck.say("One version on", "یک نسخه بعد"));
        where = deck.label("", 14, deck.text);
        where.setSingleLine(false);
        where.setMaxLines(5);
        where.setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        where.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        where.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout r = new LinearLayout(deck.getContext()), big = new LinearLayout(deck.getContext());
        add(r, first, 3); add(r, where, 5); add(r, back, 1.4f); add(r, on, 1.4f);
        p.addView(r, new LinearLayout.LayoutParams(-1, 0, 2));
        add(big, tool(Versions.TIDY, Deck.say("Spaces and lines", "فاصله‌ها و خط‌ها"), this::tidy), 1);
        add(big, tool(Versions.FIX, Deck.say("Mistakes only", "فقط غلط‌ها"), () -> ask(Versions.FIX)), 1);
        add(big, tool(Versions.CLEANER, Deck.say("Clearer, ready to send", "واضح‌تر، آمادهٔ ارسال"), () -> ask(Versions.CLEANER)), 1);
        p.addView(big, new LinearLayout.LayoutParams(-1, 0, 3));
        light();
        see(null);
        String no = closed();
        if (no != null) { tell(no); return p; }
        InputConnection to = deck.keys.app();
        deck.work.execute(() -> { Field f = read(to); Versions.Text t = f == null || f.all.isEmpty() ? null : versions().find(f.all); deck.post(() -> { if (told.isEmpty()) see(t); }); });
        return p;
    }
    private void add(LinearLayout row, View v, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        p.setMargins(deck.dp(3), deck.dp(3), deck.dp(3), deck.dp(3));
        row.addView(v, p);
    }
    private TextView button(String s, Runnable r) {
        TextView t = deck.label(s, s.length() == 1 ? 24 : 14, deck.text);
        t.setBackground(deck.face(deck.side, 12));
        t.setOnClickListener(v -> { Deck.tick(v); r.run(); });
        return t;
    }
    private static String name(int how) {
        return how == Versions.FIRST ? Deck.say("Original", "متن اصلی") : how == Versions.YOURS ? Deck.say("Yours", "نوشتهٔ شما") : how == Versions.TIDY ? Deck.say("Tidy", "مرتب") : how == Versions.FIX ? Deck.say("Fix", "اصلاح") : Deck.say("Cleaner", "روان‌تر");
    }
    private View tool(int how, String what, Runnable r) {
        LinearLayout t = new LinearLayout(deck.getContext());
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(deck.dp(4), 0, deck.dp(4), 0);
        TextView n = go[how] = deck.label(name(how), 17, deck.text), w = deck.label(what, 12, deck.dim);
        w.setSingleLine(false);
        w.setMaxLines(2);
        t.addView(n);
        t.addView(w);
        t.setContentDescription(name(how) + ", " + what);
        t.setOnClickListener(v -> { Deck.tick(v); r.run(); });
        return t;
    }
    /** The one at work is lit, and a tap stops it. */
    private void light() {
        for (int i = Versions.TIDY; i <= Versions.CLEANER; i++) {
            boolean busy = ai != null && asked == i;
            go[i].setText(busy ? Deck.say("Stop", "توقف") : name(i));
            go[i].setTextColor(busy ? deck.onAccent : deck.text);
            View all = (View) go[i].getParent();
            all.setBackground(deck.face(busy ? deck.accent : deck.key, 14));
            ((TextView) ((LinearLayout) all).getChildAt(1)).setTextColor(busy ? deck.onAccent : deck.dim);
        }
    }
    /** Where we are among the versions. */
    private void see(Versions.Text t) {
        if (where == null) return;
        int n = t == null ? 0 : t.all.size();
        where.setText(ai != null ? Deck.say("The AI is writing…", "هوش مصنوعی می‌نویسد…") : n < 2 ? Deck.say("The whole text, or what you selected", "همهٔ متن، یا بخشی که انتخاب کرده‌اید") : String.format(Locale.getDefault(), "%d / %d", t.at + 1, n) + "  ·  " + name(t.now().how));
        able(first, n > 1 && t.at > 0);
        able(back, n > 1 && t.at > 0);
        able(on, n > 1 && t.at < n - 1);
    }
    private static void able(View v, boolean b) { v.setEnabled(b); v.setAlpha(b ? 1 : 0.4f); }
    void tell(String s) { told = s; if (where != null) where.setText(s); }

    // ---- what it does

    /** Why not here, null when it can go on. */
    private String closed() {
        InputConnection to = deck.keys.app();
        return to == null || deck.keys.terminal(to) || Result.secret(deck.ime.getCurrentInputEditorInfo()) ? Deck.say("This does not work in this field", "در این کادر کار نمی‌کند") : null;
    }
    private boolean hidden() { EditorInfo e = deck.ime.getCurrentInputEditorInfo(); return e != null && (e.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0; }
    private interface Do { void with(InputConnection to, Field f); }
    /** With what stands there now, on the worker. */
    private void now(Do d) {
        String no = closed();
        if (no != null) { tell(no); return; }
        tell("");
        InputConnection to = deck.keys.app();
        deck.work.execute(() -> {
            Field f = read(to);
            if (f == null || f.some().trim().isEmpty()) { String s = f == null ? Deck.say("This does not work in this field", "در این کادر کار نمی‌کند") : Deck.say("Nothing written here yet", "هنوز چیزی اینجا نوشته نشده"); deck.post(() -> tell(s)); return; }
            d.with(to, f);
        });
    }

    private void tidy() {
        boolean keep = !hidden();
        now((to, f) -> {
            String s = Tidy.of(f.some());
            if (s.equals(f.some())) { deck.post(() -> tell(Deck.say("Nothing to tidy here", "چیزی برای مرتب کردن نیست"))); return; }
            Versions.Text t = versions().of(f.all, keep);
            versions().add(t, f.with(s), Versions.TIDY);
            write(to, f, t, "");
        });
    }
    private void step(int by) {
        boolean keep = !hidden();
        now((to, f) -> {
            Versions.Text t = versions().of(f.all, keep);
            int at = by < -1 ? 0 : t.at + by;
            if (at < 0 || at >= t.all.size() || at == t.at) { deck.post(() -> see(t)); return; }
            t.at = at;
            write(to, f, t, "");
        });
    }
    private void ask(int how) {
        if (ai != null) { boolean same = asked == how; ai.stop(); ai = null; light(); see(null); tell(""); if (same) return; }
        if (hidden()) { tell(Deck.say("In private mode nothing is sent", "در حالت خصوصی چیزی فرستاده نمی‌شود")); return; }
        now((to, f) -> {
            Ai a = Ai.of(deck.ime);
            String no = a == null ? Deck.say("Fix and Cleaner need a key: in your root app NextBoard, Typing", "اصلاح و روان‌تر کلید می‌خواهند: در برنامهٔ روت، نکست‌بورد، تایپ") : f.some().length() > Ai.MOST ? Ai.long_().getMessage() : null;
            if (no != null) { deck.post(() -> tell(no)); return; }
            Versions.Text t = versions().of(f.all, true);
            versions().save();
            String some = Tidy.of(f.some());
            deck.post(() -> {
                if (ai != null) return;
                ai = a; asked = how;
                light(); see(t);
                new Thread(() -> {
                    String s = null, wrong = null;
                    try { s = a.ask(some, how == Versions.CLEANER); } catch (Ai.No e) { wrong = e.getMessage(); }
                    String got = s, say = wrong;
                    deck.post(() -> { if (a.stopped() || ai != a) return; ai = null; if (deck.isOpen(Deck.FIX)) light(); if (got == null) { see(t); tell(say); } else deck.work.execute(() -> came(to, f, t, got, how)); });
                }, "nextboard ai").start();
            });
        });
    }
    /** The answer. It goes into the field only when that still says what was asked about. */
    private void came(InputConnection to, Field f, Versions.Text t, String s, int how) {
        String all = f.with(s);
        if (all.equals(f.all)) { deck.post(() -> { see(t); tell(Deck.say("It was fine already", "از اول درست بود")); }); return; }
        Set<String> gone = Ai.gone(f.some(), s);
        String look = gone.isEmpty() ? "" : Deck.say("Look again: %s is missing", "دوباره نگاه کنید: %s نیست").replace("%s", "\u2068" + gone.iterator().next() + "\u2069");
        Field is = read(to);
        if (is == null || !is.all.equals(f.all)) {
            // the user went on writing: that stays, and the answer waits behind it
            if (is != null && Versions.like(is.all, f.all)) versions().of(is.all, true);
            int at = t.at;
            versions().add(t, all, how);
            t.at = at;
            versions().save();
            deck.post(() -> { see(t); tell(Deck.say("Your text changed meanwhile. The answer is the last version", "متن شما در این میان عوض شد. جواب آخرین نسخه است")); });
            return;
        }
        versions().add(t, all, how);
        write(to, is, t, look);
    }
    /** The version that is chosen in place of what stands there. On the worker. */
    private void write(InputConnection to, Field f, Versions.Text t, String then) {
        Versions.Version v = t.now();
        deck.post(() -> {
            if (to != deck.keys.app()) return;
            deck.keys.nothing();
            to.beginBatchEdit();
            to.finishComposingText();
            // exactly what was read, so what an app did not show stays
            to.deleteSurroundingText(f.before.length(), f.after.length());
            to.commitText(v.text, 1);
            to.endBatchEdit();
            see(t);
            tell(then);
            if (then.isEmpty()) see(t);
            deck.postDelayed(() -> deck.work.execute(() -> { Field is = read(to); if (is != null && Versions.like(is.all, v.text)) v.shown = is.all; versions().save(); }), 300);
        });
    }
}
