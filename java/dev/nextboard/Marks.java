package dev.nextboard;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bold, code, a list and the like in a text, by the signs of the app it is for. A second time takes them away again. What is selected stays selected; with nothing selected it is about the word or the line at the cursor. */
final class Marks {
    static final int GITHUB = 0, TELEGRAM = 1, WHATSAPP = 2, DISCORD = 3;
    static final int BOLD = 0, ITALIC = 1, UNDERLINE = 2, STRIKE = 3, SPOILER = 4, CODE = 5, LINK = 6, HEADING = 7, LIST = 8, NUMBERS = 9, TASKS = 10, QUOTE = 11, PLAIN = 12;
    /** From BOLD to SPOILER. The first is the one we write, the others mean the same there. */
    private static final String[][] SIGNS = { { "** __", "_ *", "", "~~", "" }, { "**", "__", "", "~~", "||" }, { "*", "_", "", "~", "" }, { "**", "* _", "__", "~~", "||" } };
    private static final String LETTER = "\\p{L}\\p{M}\\p{N}\\u200c";
    private static final String ITEM = "[-*+] (?:\\[[ xX]\\] )?|\\d{1,9}[.)] ";
    private static final Pattern CODES = Pattern.compile("(?<!`)(?<t>`+)(?!`)(?<in>.+?)(?<!`)\\k<t>(?!`)"),
        LINKS = Pattern.compile("(?<!!)\\[(?<in>[^\\[\\]\\n]*)\\]\\((?<to>(?:[^()\\n]|\\([^()\\n]*\\))*)\\)"),
        // what a line begins with: room, quotes, one of a list, a heading
        FRONT = Pattern.compile("(?<room>[ \\t]*)(?<quote>(?:> ?)*)(?<item>" + ITEM + ")?(?<head>#{1,6} )?"),
        KEPT = Pattern.compile("(?ms)^[ \\t]*(?<f>`{3,})[^`\\n]*\\n(?<all>.*?)\\n?^[ \\t]*\\k<f>`*[ \\t]*$|(?-s:" + CODES.pattern() + ")");

    final StringBuilder text;
    int from, to;
    private final int app;

    private Marks(String s, int from, int to, int app) { text = new StringBuilder(s); this.from = from; this.to = to; this.app = app; }

    /** Whether the app has a sign for it. */
    static boolean knows(int app, int what) { return what > SPOILER || !SIGNS[app][what].isEmpty(); }

    /** [link]: where a link goes. Null when we do not know: then the place for it is selected, and with "" it is empty and the cursor in it. */
    static Marks of(String s, int from, int to, int app, int what, String link) {
        Marks m = new Marks(s, from, to, app);
        if (what == CODE && s.substring(from, to).strip().indexOf('\n') >= 0) m.fence();
        else if (what <= CODE) m.mark(what);
        else if (what == LINK) m.link(link);
        else if (what == PLAIN) m.plain();
        else m.lines(what);
        return m;
    }
    /** A text as code, to be put where the cursor is. [start], [end]: nothing else stands before or behind it in its line. */
    static String code(String s, int app, boolean start, boolean end) {
        s = s.replaceAll("^(?:[ \\t]*\\r?\\n)+", "").stripTrailing();
        if (s.indexOf('\n') < 0) s = s.strip();
        if (s.isEmpty() || KEPT.matcher(s).matches()) return s;
        String now = of(s, 0, s.length(), app, CODE, null).text.toString();
        return s.indexOf('\n') < 0 ? now : (start ? "" : "\n") + now + (end ? "" : "\n");
    }

    // ---- in a line

    private String sign(int what) { return what == CODE ? "`" : SIGNS[app][what].split(" ")[0]; }
    private List<Pattern> patterns(int what) {
        if (what == CODE) return List.of(CODES);
        if (what == LINK) return List.of(LINKS);
        List<Pattern> l = new ArrayList<>();
        for (String s : SIGNS[app][what].split(" ")) l.add(pattern(s, strict(s)));
        return l;
    }
    /** Counts only around whole words: a_b_c is a name. */
    private boolean strict(String sign) { return sign.length() == 1 && (sign.equals("_") || app == WHATSAPP); }
    private static Pattern pattern(String sign, boolean strict) {
        String c = "\\" + sign.charAt(0);
        String more = "(?<in>" + c + "*[^\\s" + c + "].*?)"; // than the signs themselves
        if (sign.length() == 2) return Pattern.compile(c + c + more + "(?<=\\S)" + c + c);
        if (strict) return Pattern.compile("(?<![" + LETTER + c + "])" + c + "(?<in>[^\\s" + c + "].*?)(?<=[^\\s" + c + "])" + c + "(?![" + LETTER + c + "])");
        // one or three of them, two are another sign
        return Pattern.compile("(?<!" + c + ")" + c + "(?:(?=" + c + c + ")|(?!" + c + "))" + more + "(?<=\\S)(?:(?<=" + c + c + ")|(?<!" + c + "))" + c + "(?!" + c + ")");
    }

    private void mark(int what) {
        if (from != to) {
            List<int[]> parts = parts();
            boolean all = !parts.isEmpty();
            for (int[] p : parts) all &= around(p[0], p[1], what) != null;
            for (int i = parts.size() - 1; i >= 0; i--) {
                int[] p = parts.get(i), m = around(p[0], p[1], what);
                if (all) off(m); else if (m == null) on(p[0], p[1], what, parts.size() == 1);
            }
            return;
        }
        int[] m = around(from, to, what), w = word(text, from, what == CODE);
        // right behind what another button did: this one is for the same word
        for (int other = BOLD; w == null && other < CODE; other++) if (knows(app, other)) { int[] o = around(from, to, other); if (o != null && o[3] == from) w = new int[] { o[0], o[3] }; }
        String sign = sign(what);
        int n = sign.length();
        if (m != null) off(m);
        else if (w != null) on(w[0], w[1], what, false);
        else if (pair(sign)) { put(from, from + n, ""); put(from - n, from, ""); }
        else { put(from, from, sign + sign); from = to -= n; }
    }
    /** The cursor is between two that have nothing in them yet. */
    private boolean pair(String sign) {
        int l = 0, r = 0;
        while (from - l > 0 && text.charAt(from - l - 1) == sign.charAt(0)) l++;
        while (from + r < text.length() && text.charAt(from + r) == sign.charAt(0)) r++;
        return sign.length() == 2 ? l >= 2 && r >= 2 : l % 2 == 1 && r % 2 == 1;
    }
    /** What is selected, line by line, without the room around it and what the line begins with. */
    private List<int[]> parts() {
        List<int[]> l = new ArrayList<>();
        for (int a = from; a <= to; a = end(a) + 1) {
            int s = a, e = Math.min(end(a), to);
            Matcher f = front(start(a));
            if (a <= f.end()) s = f.end();
            while (s < e && Character.isWhitespace(text.charAt(s))) s++;
            while (e > s && Character.isWhitespace(text.charAt(e - 1))) e--;
            if (s < e) l.add(new int[] { s, e });
        }
        return l;
    }
    /** The marked piece all of this is in: where it begins, what is in it, where it ends. */
    private int[] around(int s, int e, int what) {
        for (Pattern p : patterns(what)) for (int[] m : all(p, start(s), end(e))) if (m[0] <= s && e <= m[3]) return m;
        return null;
    }
    private List<int[]> all(Pattern p, int a, int b) {
        List<int[]> l = new ArrayList<>();
        Matcher m = p.matcher(text).region(a, b).useTransparentBounds(true);
        while (m.find()) {
            int room = p == CODES && m.group("t").length() > 1 && m.group("in").matches(" .+ ") ? 1 : 0;
            l.add(new int[] { m.start(), m.start("in") + room, m.end("in") - room, m.end() });
        }
        return l;
    }
    private void off(int[] m) { put(m[2], m[3], ""); put(m[0], m[1], ""); }
    /** [inner]: what was selected stays so without the signs, or else with them. */
    private void on(int s, int e, int what, boolean inner) {
        String open = sign(what), close = open;
        if (what == CODE) {
            int n = longest(s, e);
            if (n > 0) { open = "`".repeat(n + 1) + " "; close = " " + "`".repeat(n + 1); }
        } else {
            // one within the other would end it too early
            for (Pattern p : patterns(what)) {
                List<int[]> in = all(p, s, e);
                for (int i = in.size() - 1; i >= 0; i--) if (in.get(i)[0] >= s && in.get(i)[3] <= e) { int was = text.length(); off(in.get(i)); e += text.length() - was; }
            }
            if (strict(open) && (near(s - 1, open) || near(e, open))) {
                if (app == GITHUB) open = close = "*"; // the one that counts within a word
                else { while (letter(s - 1) && letter(s)) s--; while (letter(e - 1) && letter(e)) e++; }
            }
        }
        int begin = from, was = to;
        boolean some = from != to;
        put(e, e, close);
        if (inner && was == e) to = was;
        put(s, s, open);
        if (some && !inner && begin == s) from = begin;
    }
    private boolean near(int i, String sign) { return letter(i) || i >= 0 && i < text.length() && text.charAt(i) == sign.charAt(0); }
    private int longest(int s, int e) {
        int n = 0;
        for (int i = s, now = 0; i < e; i++) n = Math.max(n, now = text.charAt(i) == '`' ? now + 1 : 0);
        return n;
    }
    private boolean letter(int i) { return i >= 0 && i < text.length() && letter(text.charAt(i)); }
    private static boolean letter(char c) { return Character.isLetterOrDigit(c) || c == '\u200c' || Character.getType(c) == Character.NON_SPACING_MARK || Character.getType(c) == Character.COMBINING_SPACING_MARK; }

    /** The one at the cursor, null when there is none. [all]: up to the next space, as for a path or a command. */
    static int[] word(CharSequence t, int at, boolean all) {
        int s = at, e = at;
        while (s > 0 && in(t.charAt(s - 1), all)) s--;
        while (e < t.length() && in(t.charAt(e), all)) e++;
        // what belongs to the sentence and not to the word
        String open = all ? "([{\"'«“‘" : "'’-", close = all ? ".,;:!?،؛؟\"'»”’" : "'’-";
        while (s < e && open.indexOf(t.charAt(s)) >= 0) s++;
        while (e > s && close.indexOf(t.charAt(e - 1)) >= 0) e--;
        while (all && e > s && ")]}".indexOf(t.charAt(e - 1)) >= 0 && t.subSequence(s, e).chars().noneMatch(c -> "([{".indexOf(c) >= 0)) e--;
        return s == e ? null : new int[] { s, e };
    }
    private static boolean in(char c, boolean all) { return all ? !Character.isWhitespace(c) && c != '`' : letter(c) || "'’-".indexOf(c) >= 0; }

    private void link(String url) {
        int[] m = around(from, to, LINK);
        boolean some = from != to;
        if (m != null) {
            String in = text.substring(m[1], m[2]);
            put(m[0], m[3], in);
            to = m[0] + in.length();
            from = some ? m[0] : to;
            return;
        }
        int s = from, e = to;
        if (!some) {
            int[] w = word(text, from, true);
            if (w == null || !address(text.substring(w[0], w[1]))) w = word(text, from, false);
            if (w != null) { s = w[0]; e = w[1]; }
        }
        while (s < e && Character.isWhitespace(text.charAt(s))) s++;
        while (e > s && Character.isWhitespace(text.charAt(e - 1))) e--;
        String in = text.substring(s, e), where = url == null ? "url" : closed(url);
        if (in.isEmpty() || address(in)) { put(s, e, "[](" + (in.isEmpty() ? where : closed(in)) + ")"); from = to = s + 1; return; }
        put(s, e, "[" + in + "](" + where + ")");
        to = s + in.length() + 3 + where.length();
        from = to;
        if (url != null && !url.isEmpty()) from = ++to; else from -= where.length();
    }
    static boolean address(String s) { return s.matches("(?i)https?://\\S+"); }
    /** One of these in it would end the link. */
    private static String closed(String url) { return url.replace("(", "%28").replace(")", "%29"); }

    // ---- whole lines

    private int start(int i) { while (i > 0 && text.charAt(i - 1) != '\n') i--; return i; }
    private int end(int i) { while (i < text.length() && text.charAt(i) != '\n') i++; return i; }
    private boolean blank(int line) { return text.substring(line, end(line)).isBlank(); }
    private Matcher front(int line) { Matcher m = FRONT.matcher(text.toString()).region(line, end(line)); m.lookingAt(); return m; }
    private static boolean has(Matcher f, int what) {
        String i = f.group("item");
        return what == QUOTE ? !f.group("quote").isEmpty() : i != null && (what == NUMBERS ? Character.isDigit(i.charAt(0)) : !Character.isDigit(i.charAt(0)) && (i.length() > 2) == (what == TASKS));
    }

    private void lines(int what) {
        int a = start(from), b = end(to > from && text.charAt(to - 1) == '\n' ? to - 1 : to);
        boolean some = from != to, all = true;
        List<Integer> lines = new ArrayList<>();
        for (int i = a; i <= b; i = end(i) + 1) lines.add(i);
        int n = 0, level = -1;
        for (int i : lines) if (!blank(i) || lines.size() == 1) {
            Matcher f = front(i);
            all &= has(f, what);
            if (level < 0) level = f.group("head") == null ? 0 : f.group("head").length() - 1;
            n++;
        }
        String head = level >= 3 ? "" : "#".repeat(level + 1) + " "; // once more is a smaller one, after the third there is none
        int was = text.length();
        for (int k = lines.size() - 1; k >= 0; k--) {
            int i = lines.get(k);
            Matcher f = front(i);
            if (blank(i) && lines.size() > 1) {
                if (what == QUOTE && !all && app != WHATSAPP) put(i, i, "> "); // or it would be two quotes
                continue;
            }
            int item = f.end("quote"), after = f.group("item") == null ? item : f.end("item");
            if (what == HEADING) put(after, f.end(), head);
            else if (what == QUOTE) { if (!all) put(i, i, "> "); else put(f.start("quote"), f.start("quote") + (f.group("quote").startsWith("> ") ? 2 : 1), ""); }
            else put(item, after, all ? "" : what == LIST ? "- " : what == TASKS ? "- [ ] " : n-- + ". ");
        }
        b += text.length() - was;
        if (some) { from = a; to = b; }
        // there the next line would still belong to it
        if (app == GITHUB && what != HEADING && !all && b < text.length() && !blank(b + 1)) {
            Matcher f = front(b + 1);
            if (what == QUOTE ? f.group("quote").isEmpty() : f.group("item") == null) text.insert(b, "\n");
        }
    }

    /** Several lines of code. */
    private void fence() {
        int s = from, e = to;
        while (Character.isWhitespace(text.charAt(e - 1))) e--;
        while (blank(s)) s = end(s) + 1;
        if (text.substring(start(s), s).isBlank()) s = start(s);
        if (blankTo(e)) e = end(e);
        int first = end(s), last = start(e);
        if (opens(s) && closes(last) && first < last) { // both selected too
            put(last - 1, e, "");
            e = last - 1;
            if (first == last - 1) { put(s, first, ""); from = to = s; return; }
            put(s, first + 1, "");
            from = s; to = e - (first + 1 - s);
            return;
        }
        if (s > 0 && s == start(s) && opens(start(s - 1)) && e == end(e) && e < text.length() && closes(e + 1)) {
            int before = start(s - 1);
            put(e, end(e + 1), "");
            put(before, s, "");
            from = before; to = before + e - s;
            return;
        }
        String f = "`".repeat(app == GITHUB ? Math.max(3, longest(s, e) + 1) : 3), open = (s == start(s) ? "" : "\n") + f + "\n";
        text.insert(e, "\n" + f + (e == end(e) ? "" : "\n"));
        text.insert(s, open);
        from = s + open.length(); to = from + e - s;
    }
    private boolean blankTo(int i) { return text.substring(i, end(i)).isBlank(); }
    private boolean opens(int line) { return text.substring(line, end(line)).matches("[ \\t]*`{3,}[^`]*"); }
    private boolean closes(int line) { return text.substring(line, end(line)).matches("[ \\t]*`{3,}[ \\t]*"); }

    /** No signs of any app any more, only what they stood around. Lists stay, they read well as they are, and what is code is not touched. */
    private void plain() {
        boolean some = from != to;
        if (!some) { from = start(from); to = end(to); }
        String now = plain(text.substring(from, to));
        text.replace(from, to, now);
        to = from + now.length();
        if (!some) from = to;
    }
    static String plain(String s) {
        List<String> kept = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        Matcher m = KEPT.matcher(s = s.replace("\ufdd0", ""));
        while (m.find()) {
            String in = m.group("all") != null ? m.group("all") : m.group("in");
            kept.add(m.group("all") == null && m.group("t").length() > 1 && in.matches(" .+ ") ? in.substring(1, in.length() - 1) : in);
            m.appendReplacement(b, "\ufdd0");
        }
        s = m.appendTail(b).toString();
        s = LINKS.matcher(s).replaceAll(l -> Matcher.quoteReplacement(l.group(1).isBlank() || l.group(1).equals(l.group(2)) ? l.group(2) : l.group(1) + " (" + l.group(2) + ")"));
        for (String was = ""; !was.equals(s); ) {
            was = s;
            for (String sign : new String[] { "**", "__", "~~", "||", "*", "_", "~" }) s = pattern(sign, "_~".contains(sign)).matcher(s).replaceAll("${in}");
        }
        s = s.replaceAll("(?m)^([ \\t]*)(?:> ?)+", "$1").replaceAll("(?m)^([ \\t]*(?:" + ITEM + ")?)#{1,6} +", "$1");
        for (String k : kept) s = s.replaceFirst("\ufdd0", Matcher.quoteReplacement(k));
        return s;
    }

    /** In place of a..b. What is selected goes with its text. */
    private void put(int a, int b, String s) {
        text.replace(a, b, s);
        from = moved(from, a, b, s.length());
        to = moved(to, a, b, s.length());
    }
    private static int moved(int i, int a, int b, int n) { return i >= b ? i + n - (b - a) : i > a ? Math.min(i, a + n) : i; }
}
