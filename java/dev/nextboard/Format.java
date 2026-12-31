package dev.nextboard;

import static dev.nextboard.Marks.*;

import android.content.pm.PackageManager;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.util.Log;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/** The other half of the Edit page: bold, code, a list and the like, the way the app before the keyboard writes them. Nobody has to know the signs. */
final class Format {
    /** By the numbers of [Marks]. */
    private static final String[] APPS = { "GitHub, .md", "Telegram", "WhatsApp", "Discord" };
    /** Upper and lower case, no sign of any app. */
    private static final int CASE = 13;
    private static final int[][] OFFERS = {
        { BOLD, ITALIC, STRIKE, CODE, HEADING, LIST, NUMBERS, TASKS, QUOTE, LINK, CASE, PLAIN },
        { BOLD, ITALIC, STRIKE, SPOILER, CODE, CASE, PLAIN },
        { BOLD, ITALIC, STRIKE, CODE, QUOTE, LIST, NUMBERS, CASE, PLAIN },
        { BOLD, ITALIC, UNDERLINE, STRIKE, CODE, SPOILER, HEADING, LIST, QUOTE, LINK, CASE, PLAIN } };
    /** Telegram has keys for these, with Ctrl, the last two with Shift too: the text itself looks so then, there are no signs. */
    private static final int[] OWN = { BOLD, ITALIC, UNDERLINE, STRIKE, CODE, SPOILER, LINK, CASE, PLAIN };
    private static final Map<Integer, Integer> KEYS = Map.of(BOLD, KeyEvent.KEYCODE_B, ITALIC, KeyEvent.KEYCODE_I, UNDERLINE, KeyEvent.KEYCODE_U, CODE, KeyEvent.KEYCODE_E, LINK, KeyEvent.KEYCODE_K, STRIKE, KeyEvent.KEYCODE_X, SPOILER, KeyEvent.KEYCODE_P);
    private static final String TELEGRAMS = ".*(telegram|challegram|nekogram|nekox|exteragram|ayugram|cherrygram|octogram|forkgram|nagram).*";

    private final Deck deck;
    private final File file;
    /** What the user chose for an app, by its package. The others are as we know them. */
    private Map<String, Integer> chosen;
    /** What has its first sign in a terminal and waits for the other one, and which terminal. */
    private final Set<Integer> begun = ConcurrentHashMap.newKeySet();
    private volatile InputConnection in;
    /** This half is the one that is seen. */
    boolean open;
    /** Of an app. The test has one of its own. */
    ToLongFunction<String> version;

    Format(Deck d) {
        deck = d;
        file = new File(d.ime.getFilesDir(), "nextboard.format");
        version = p -> { try { return d.ime.getPackageManager().getPackageInfo(p, 0).getLongVersionCode(); } catch (PackageManager.NameNotFoundException e) { return 0; } };
    }

    // ---- which app

    private String name() { EditorInfo e = deck.ime.getCurrentInputEditorInfo(); return e == null || e.packageName == null ? "" : e.packageName; }
    private Map<String, Integer> chosen() {
        if (chosen != null) return chosen;
        chosen = new TreeMap<>();
        try {
            if (file.exists()) for (String l : Files.readAllLines(file.toPath())) if (l.matches("[^=]+=[0-3]")) chosen.put(l.substring(0, l.length() - 2), l.charAt(l.length() - 1) - '0');
        } catch (Exception e) { Log.e(Start.TAG, "format", e); }
        return chosen;
    }
    private static int usual(String app) { return app.matches(TELEGRAMS) ? TELEGRAM : app.startsWith("com.whatsapp") ? WHATSAPP : app.startsWith("com.discord") ? DISCORD : GITHUB; }
    private boolean shell() { InputConnection c = deck.keys.app(); return c != null && deck.keys.terminal(c); }
    private int app() { if (shell()) return GITHUB; String n = name(); return chosen().getOrDefault(n, usual(n)); }
    private void choose(int app) {
        String n = name();
        if (app == usual(n)) chosen().remove(n); else chosen().put(n, app);
        List<String> l = chosen().entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.toList());
        deck.work.execute(() -> { try { Files.write(file.toPath(), l); } catch (Exception e) { Log.e(Start.TAG, "format", e); } });
        deck.format(true);
    }
    /** Telegram itself from 12.10 on, and only where one writes a message: that field takes pictures, and the one below a picture knows the signs alone. */
    private boolean own(int app) {
        EditorInfo e = deck.ime.getCurrentInputEditorInfo();
        return app == TELEGRAM && e != null && e.contentMimeTypes != null && e.contentMimeTypes.length > 0 && name().startsWith("org.telegram.messenger") && version.applyAsLong(name()) >= 70310;
    }

    // ---- the page

    View page() {
        int app = app();
        LinearLayout p = deck.keys.page(), r = new LinearLayout(deck.getContext());
        TextView back = tab(Sign.PREVIOUS, false, () -> deck.format(false));
        Deck.name(back, Deck.say("Edit", "ویرایش"));
        add(r, back, 0.6f);
        // in a terminal it is .md files, and one has to get to the words there
        if (shell()) for (int i = 0; i < 4; i++) {
            int code = i < 2 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT, meta = i % 3 == 0 ? Keys.CTRL : 0;
            TextView t = deck.keys.key(i == 0 ? Deck.say("Word ←", "کلمه ←") : i == 1 ? "←" : i == 2 ? "→" : Deck.say("Word →", "کلمه →"), deck.side, true, () -> deck.keys.send(code, meta));
            t.setBackground(deck.face(deck.side, 14));
            add(r, t, 1);
        } else for (int i = 0; i < APPS.length; i++) { int n = i; add(r, tab(APPS[i], i == app, () -> choose(n)), i == 0 ? 1.3f : 1); }
        p.addView(r, new LinearLayout.LayoutParams(-1, 0, 0.8f));
        int[] all = own(app) ? OWN : OFFERS[app];
        int wide = all.length == 9 ? 3 : 4;
        List<TextView> keys = new ArrayList<>();
        for (int i = 0; i < all.length; i += wide) {
            View[] row = new View[Math.min(wide, all.length - i)];
            for (int n = 0; n < row.length; n++) keys.add((TextView) (row[n] = key(all[i + n])));
            deck.keys.row(p, row);
        }
        // one size for all of them, what the longest word leaves. Only a very long one gets smaller by itself
        float room = (deck.getWidth() > 0 ? deck.getWidth() : deck.getResources().getDisplayMetrics().widthPixels) / wide - deck.dp(16), size = 14;
        for (TextView t : keys) size = Math.min(size, 14 * room / Layout.getDesiredWidth(t.getText(), t.getPaint()));
        for (TextView t : keys) if (t.length() > 3) t.setAutoSizeTextTypeUniformWithConfiguration(9, Math.max(11, (int) size), 1, TypedValue.COMPLEX_UNIT_SP); else t.setTextSize(Math.max(11, (int) size));
        return p;
    }
    private void add(LinearLayout to, View v, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        p.setMargins(deck.dp(2), deck.dp(2.5f), deck.dp(2), deck.dp(2.5f));
        to.addView(v, p);
    }
    private TextView tab(String s, boolean on, Runnable go) {
        TextView t = deck.label(s, s.length() == 1 ? 20 : 13, on ? deck.onAccent : deck.text);
        t.setSingleLine(false);
        t.setMaxLines(1);
        if (s.length() > 1) t.setAutoSizeTextTypeUniformWithConfiguration(9, 13, 1, TypedValue.COMPLEX_UNIT_SP);
        t.setBackground(deck.face(on ? deck.accent : deck.side, 14));
        t.setSelected(on);
        t.setOnClickListener(v -> { Deck.tick(v); go.run(); });
        return t;
    }
    /** Each looks like what it does. */
    private TextView key(int what) {
        if (what == CASE) { TextView t = deck.keys.key("Aa", deck.key, false, deck.keys::letters); t.setContentDescription(Deck.say("Upper or lower case", "حروف بزرگ یا کوچک")); return t; }
        String s = what == BOLD ? Deck.say("Bold", "پررنگ") : what == ITALIC ? Deck.say("Italic", "کج") : what == UNDERLINE ? Deck.say("Underline", "زیرخط") : what == STRIKE ? Deck.say("Strike", "خط‌خورده")
            : what == SPOILER ? Deck.say("Spoiler", "اسپویلر") : what == CODE ? Deck.say("Code", "کد") : what == LINK ? Deck.say("Link", "لینک") : what == HEADING ? Deck.say("Heading", "عنوان") : what == LIST ? Deck.say("List", "فهرست")
            : what == NUMBERS ? Deck.say("Numbered", "شماره‌دار") : what == TASKS ? Deck.say("Tasks", "کارها") : what == QUOTE ? Deck.say("Quote", "نقل‌قول") : Deck.say("Plain", "ساده");
        boolean lit = begun(what);
        // its name says what is left to do, and stays until it is done
        if (lit) s = Deck.say("End here", "پایان اینجا");
        TextView t = deck.keys.key(s, lit ? deck.accent : what == PLAIN ? deck.side : deck.key, false, () -> go(what));
        if (lit) t.setTextColor(deck.onAccent);
        String icon = what == SPOILER ? Sign.SPOILER : what == CODE ? Sign.CODE : what == LINK ? Sign.LINK : what == HEADING ? Sign.HEADING : what == LIST ? Sign.LIST : what == NUMBERS ? Sign.NUMBERED : what == TASKS ? Sign.TASKS : what == QUOTE ? Sign.QUOTE : what == PLAIN ? Sign.PLAIN : null;
        if (icon != null && !lit) return deck.keys.icon(t, icon);
        t.setTypeface(Typeface.create(t.getTypeface(), what == BOLD ? Typeface.BOLD : what == ITALIC ? Typeface.ITALIC : Typeface.NORMAL));
        t.setPaintFlags(t.getPaintFlags() | (what == UNDERLINE ? Paint.UNDERLINE_TEXT_FLAG : what == STRIKE ? Paint.STRIKE_THRU_TEXT_FLAG : 0));
        return t;
    }

    // ---- what a button does

    private void go(int what) {
        InputConnection c = deck.keys.app();
        if (c == null) return;
        int app = app();
        if (deck.keys.terminal(c)) { String taken = deck.keys.taken(); c.finishComposingText(); deck.work.execute(() -> shell(c, app, what, taken)); return; }
        boolean own = own(app);
        c.finishComposingText();
        deck.work.execute(() -> { // the app may take its time to answer
            ExtractedText t = c.getExtractedText(new ExtractedTextRequest(), 0);
            CharSequence marked = c.getSelectedText(0);
            String all = t == null || t.text == null ? "" : t.text.toString();
            int from = t == null ? -1 : Math.min(t.selectionStart, t.selectionEnd), to = t == null ? -1 : Math.max(t.selectionStart, t.selectionEnd);
            // it has to be sure what stands there: ours takes its place
            if (from < 0 || to > all.length() || !all.substring(from, to).contentEquals(marked == null ? "" : marked)) { deck.tell(Deck.say("This app does not say what is written there", "این برنامه نمی‌گوید چه چیزی آنجا نوشته شده است")); return; }
            if (own && KEYS.containsKey(what) && !(what == CODE && all.substring(from, to).strip().indexOf('\n') >= 0)) press(c, what, all, from, to, t.startOffset);
            else write(c, Marks.of(all, from, to, app, what, what == LINK ? copied() : null), all, from, to, t.startOffset, own && what == PLAIN);
        });
    }
    /** The link that was copied last. Not on a locked phone: what is copied is the user's own. */
    private String copied() {
        String s = deck.clips.lock.closed.getAsBoolean() ? null : deck.clips.newest();
        return s != null && Marks.address(s.trim()) ? s.trim() : null;
    }
    /** [at]: of the text in the field. [bare]: also what looks so without any signs. */
    private void write(InputConnection c, Marks m, String all, int from, int to, int at, boolean bare) {
        String now = m.text.toString();
        if (now.equals(all) && !bare) return;
        // only what is another: one step for the app's own undo
        int a = 0, z = 0, most = Math.min(all.length(), now.length());
        while (a < most && all.charAt(a) == now.charAt(a)) a++;
        if (bare) a = Math.min(a, from == to ? all.lastIndexOf('\n', from - 1) + 1 : from);
        else if (a > 0 && Character.isHighSurrogate(all.charAt(a - 1))) a--;
        while (z < most - a && all.charAt(all.length() - z - 1) == now.charAt(now.length() - z - 1)) z++;
        int line = all.indexOf('\n', to);
        if (bare) z = Math.min(z, all.length() - (from < to ? to : line < 0 ? all.length() : line));
        else if (z > 0 && Character.isLowSurrogate(all.charAt(all.length() - z))) z--;
        int s = at + a, e = at + all.length() - z;
        String in = now.substring(a, now.length() - z);
        // in a terminal arrows go before it, and the wait for them is not for the main thread
        Consumer<Runnable> run = c instanceof Terminal.Line ? Runnable::run : deck::post;
        run.accept(() -> {
            if (c != deck.keys.app()) return;
            c.beginBatchEdit();
            c.setSelection(s, e);
            if (bare) c.commitText("", 1);
            c.commitText(in, 1);
            c.setSelection(at + m.from, at + m.to);
            c.endBatchEdit();
        });
    }
    /** Telegram's own way, for what is selected or the word at the cursor. */
    private void press(InputConnection c, int what, String all, int from, int to, int at) {
        int[] w = from < to ? new int[] { from, to } : Marks.word(all, from, what == CODE);
        if (w == null) { deck.tell(Deck.say("Select a text first", "اول یک متن را انتخاب کنید")); return; }
        deck.post(() -> {
            if (c != deck.keys.app()) return;
            if (from == to) c.setSelection(at + w[0], at + w[1]);
            deck.keys.send(KEYS.get(what), what == STRIKE || what == SPOILER ? Keys.CTRL | Keys.SHIFT : Keys.CTRL);
            // the key gets there a moment later than the rest. A link asks where it goes first
            if (from == to && what != LINK) deck.postDelayed(() -> { if (c == deck.keys.app()) c.setSelection(at + from, at + from); }, 150);
        });
    }
    /** A terminal does not tell what stands there. What was typed since the last Enter we know, when it has suggestions, and that changes like any text.
     *  For the rest one sign goes where the cursor is, and the second tap puts the other one. On the worker. */
    private void shell(InputConnection c, int app, int what, String taken) {
        Terminal.Line l = c instanceof Terminal.Line ? (Terminal.Line) c : new Terminal.Line(deck, c, () -> { });
        boolean whole = l.back(taken), pair = what <= LINK;
        int[] part = pair && l.touched() > 0 ? l.copied(deck.clips.newest(l.touched())) : null;
        ExtractedText t = l.typed();
        String all = t.text.toString(), link = what == LINK ? copied() : null, url = link == null ? "" : link;
        if (begun(what)) {
            l.commitText(split(app, what, url)[1], 1);
            if (what == LINK && url.isEmpty()) { int in = l.typed().selectionEnd - 1; l.setSelection(in, in); }
            begun.remove(what);
            again();
        } else if (l.fresh() || !all.isEmpty() && (pair || what == PLAIN)) {
            Marks m = Marks.of(all, whole ? 0 : part != null ? part[0] : t.selectionStart, part != null ? part[1] : t.selectionEnd, app, what, url);
            // nothing can be seen to be selected there, so the cursor stays behind it
            m.from = m.to = whole ? m.text.length() : part != null && t.selectionEnd >= part[1] ? t.selectionEnd + m.text.length() - all.length() : m.to;
            write(c, m, all, t.selectionStart, t.selectionEnd, 0, false);
        } else if (pair) {
            l.commitText(split(app, what, url)[0], 1);
            begun.add(what);
            again();
            deck.tell(Deck.say("Go to the end of the text and tap it again", "به پایان متن بروید و دوباره بزنید"));
        } else if (what != PLAIN) {
            String was = l.front();
            String now = Marks.of(was + "x", was.length(), was.length(), app, what, null).text.toString();
            l.front(now.substring(0, now.length() - 1));
        } else deck.tell(Deck.say("This app does not say what is written there", "این برنامه نمی‌گوید چه چیزی آنجا نوشته شده است"));
    }
    private static String[] split(int app, int what, String url) { return Marks.of("x", 0, 1, app, what, url).text.toString().split("x", 2); }
    private boolean begun(int what) { InputConnection c = deck.keys.app(); if (c != in) { in = c; begun.clear(); } return begun.contains(what); }
    private void again() { deck.post(() -> { if (open && deck.isOpen(1)) deck.format(true); }); }
    /** A clip as code, at the cursor. Not on the main thread. */
    void code(String s) {
        InputConnection c = deck.keys.app();
        if (c == null) return;
        CharSequence b = c.getTextBeforeCursor(1, 0), a = c.getTextAfterCursor(1, 0);
        // in a terminal an empty answer says nothing, only after an Enter it is sure
        boolean none = b == null || b.length() == 0, sure = !deck.keys.terminal(c) || c instanceof Terminal.Line && ((Terminal.Line) c).fresh();
        String now = Marks.code(s, app(), none ? sure : b.charAt(0) == '\n', a != null && a.length() > 0 && a.charAt(0) == '\n');
        deck.post(() -> deck.clips.write(now));
    }
}
