package dev.nextboard;

import android.graphics.Paint;
import android.icu.util.ULocale;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.widget.TextView;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/** What looks like another font in every app: the same words in other letters that Unicode has. Typed above the keyboard, below it stands in every style, side by side, and the tapped one goes to the app. */
final class Styles {
    /** Of a long text no more is seen in the row. */
    private static final int SHOWN = 24;
    /** Kinds that change only Persian and Arabic. */
    private static final String PERSIAN = "ـءگ﴿";
    private final Deck deck;
    private final File last;
    private List<String[]> all;
    private volatile String wanted = "";
    private Strip list;
    /** The names of those that were chosen, the newest first. */
    private List<String> used;

    Styles(Deck d) { deck = d; last = new File(d.ime.getFilesDir(), "nextboard.style"); }

    /** Those the phone can draw, the ones used before first. */
    private List<String[]> all() {
        if (all != null) return all;
        List<String[]> l = new ArrayList<>();
        if (used == null) {
            used = new ArrayList<>();
            try { if (last.exists()) used.addAll(Files.readAllLines(last.toPath())); } catch (Exception e) { Log.e(Start.TAG, "style", e); }
        }
        Paint p = new Paint();
        for (String[] s : Groups.STYLES) {
            boolean drawn = true;
            for (int i = 2; i < s.length; i++) for (String w : s[i].split(" ")) drawn &= Symbols.drawn(p, w);
            if (drawn) l.add(s);
        }
        l.sort(Comparator.comparingInt(s -> used.contains(s[0]) ? used.indexOf(s[0]) : Integer.MAX_VALUE));
        return all = l;
    }

    // Letters that do not join the next one
    private static final String ENDS = "اآأإٱدذرزژڈڑوؤةۀىء";
    static String make(String[] style, String text) {
        StringBuilder b = new StringBuilder();
        boolean persian = text.codePoints().anyMatch(Styles::persian);
        if (style[1].equals("~") || style[1].equals("﴿") && persian) return (style[2] + " " + text + " " + style[3]).trim();
        if (style[1].equals("﴿")) return text;
        // there are no Persian letters upside down, and these marks do not meet Persian ones
        if (persian && (style[1].equals("<") || style[1].equals("+") && "\u0338\u0334\u0308".contains(style[2]))) return text;
        Map<String, String> other = new HashMap<>();
        if (style[1].equals("گ")) {
            String[] w = style[2].split(" ");
            for (int i = 0; i < w.length; i += 2) other.put(w[i], w[i + 1]);
        }
        String[] to = style[1].equals("=") || style[1].equals("<") ? style[2].split(" ") : null;
        for (int i = 0, n; i < text.length(); i += n) {
            int c = text.codePointAt(i), next = i + (n = Character.charCount(c)) < text.length() ? text.codePointAt(i + n) : ' ';
            if (to != null) {
                int k = c >= 'A' && c <= 'Z' ? c - 'A' : c >= 'a' && c <= 'z' ? c - 'a' + 26 : c >= '0' && c <= '9' ? c - '0' + 52 : -1;
                String s = k >= 0 ? to[k] : style[1].equals("<") && "?!.,()[]<>&'_".indexOf(c) >= 0 ? "¿¡˙')(][><⅋,‾".substring("?!.,()[]<>&'_".indexOf(c)).substring(0, 1) : new String(Character.toChars(c));
                if (style[1].equals("<")) b.insert(0, s); else b.append(s);
                continue;
            }
            if (!other.isEmpty()) {
                int k = i + n;
                while (k < text.length() && Character.getType(text.charAt(k)) == Character.NON_SPACING_MARK) k++;
                String s = Character.toString(c), end = k < text.length() && (persian(text.charAt(k)) || text.charAt(k) == 'ـ') ? null : other.get(s + "$");
                b.append(end != null ? end : other.getOrDefault(s, s));
                continue;
            }
            b.appendCodePoint(c);
            int t = Character.getType(next);
            if (t == Character.NON_SPACING_MARK) continue; // what belongs to this letter first
            if (style[1].equals("+")) { if (Character.isLetterOrDigit(c) || Character.getType(c) == Character.NON_SPACING_MARK || c > ' ' && c < 127 || c == ' ') b.append(style[2]); }
            else if (style[1].equals("ء")) { if (persian(c)) b.append(style[2]); }
            else if (persian(c) && ENDS.indexOf(c) < 0 && persian(next) && next != 'ء') b.append(style[2]);
        }
        return style[1].equals("+") ? b.toString().trim() : b.toString();
    }
    private static boolean persian(int c) { return c >= 0x620 && c < 0x700 && c != 'ـ' && Character.getType(c) == Character.OTHER_LETTER; }

    View results() { return list = new Strip(deck); }
    /** Whether the keyboard is set to a language in Persian or Arabic letters. */
    BooleanSupplier arabic = this::isArabic;
    private boolean isArabic() {
        InputMethodSubtype s = deck.ime.getSystemService(InputMethodManager.class).getCurrentInputMethodSubtype();
        String l = s == null ? "" : s.getLanguageTag().isEmpty() ? s.getLocale() : s.getLanguageTag();
        return ULocale.addLikelySubtags(new ULocale(l)).getScript().equals("Arab");
    }
    /** As long as nothing is typed the row is for the keyboard's language: whether that is another one now. */
    private boolean shown;
    boolean changed() { return wanted.isEmpty() && arabic.getAsBoolean() != shown; }
    void find(String q) {
        wanted = q;
        Strip to = list;
        // of what is typed its letters decide
        boolean persian = q.isEmpty() ? shown = arabic.getAsBoolean() : q.codePoints().anyMatch(Styles::persian);
        deck.work.execute(() -> {
            if (q != wanted) return; // more was typed
            List<String[]> some = new ArrayList<>();
            List<String> lines = new ArrayList<>();
            String part = q.length() > SHOWN ? q.substring(0, q.offsetByCodePoints(0, q.codePointCount(0, SHOWN))) : q;
            List<String[]> order = new ArrayList<>(all());
            // those made for Persian after the ones used before
            if (persian) order.sort(Comparator.comparingInt(s -> used.contains(s[0]) ? 0 : PERSIAN.contains(s[1]) ? 1 : 2));
            for (String[] s : order) {
                String of = !q.isEmpty() ? part : persian ? "نیکی" : s[0], line = make(s, of);
                if (line.equals(of)) continue; // one for other letters
                some.add(s);
                lines.add(line);
            }
            deck.post(() -> { if (q == wanted) to.show(some.size(), i -> chip(some.get(i), lines.get(i)), ""); });
        });
    }
    private void type(String[] s) {
        if (wanted.isEmpty()) return;
        String text = make(s, wanted);
        deck.editor.found();
        deck.keys.type(text);
        deck.work.execute(() -> { all = null; used.remove(s[0]); used.add(0, s[0]); try { Files.write(last.toPath(), used); } catch (Exception e) { Log.e(Start.TAG, "style", e); } });
    }

    private View chip(String[] s, String line) {
        TextView t = deck.label(line, 18, deck.text);
        t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setMaxWidth(deck.dp(170));
        t.setPadding(deck.dp(12), 0, deck.dp(12), 0);
        t.setBackground(deck.face(deck.key, 10));
        t.setContentDescription(s[0]);
        t.setOnClickListener(v -> { Deck.tick(v); type(s); });
        return t;
    }
}
