package dev.nextboard;

import java.util.Random;

/** What the buttons of Format make of a text. ‹ and › stand around what is selected, ¦ is the cursor. Run by test/texts.sh. */
public final class Formats {
    private static int bad, good;
    private static String link;
    private static String at(Marks m) { StringBuilder b = new StringBuilder(m.text); if (m.from == m.to) return b.insert(m.from, "¦").toString(); return b.insert(m.to, "›").insert(m.from, "‹").toString(); }
    private static Marks press(int app, int what, String s) {
        int c = s.indexOf('¦'), f = s.indexOf('‹'), t = s.indexOf('›') - 1;
        return Marks.of(s.replaceAll("[¦‹›]", ""), c < 0 ? f : c, c < 0 ? t : c, app, what, link);
    }
    static void is(int app, int what, String s, String want) {
        String got;
        try { got = at(press(app, what, s)); } catch (Exception e) { got = e + " " + e.getStackTrace()[0]; }
        if (got.equals(want)) good++; else { bad++; System.out.println("BAD  " + app + " " + what + " " + s.replace("\n", "/") + "\n  is   " + got.replace("\n", "/") + "\n  not  " + want.replace("\n", "/")); }
    }
    /** And the second time as it was. */
    static void both(int app, int what, String s, String want) { is(app, what, s, want); is(app, what, want, s); }
    static void same(String what, Object got, Object want) { if (got.equals(want)) good++; else { bad++; System.out.println("BAD  " + what + "\n  is   " + got + "\n  not  " + want); } }

    public static void main(String[] a) {
        int G = Marks.GITHUB, T = Marks.TELEGRAM, W = Marks.WHATSAPP, D = Marks.DISCORD;
        // each app's own sign, on and off
        both(G, Marks.BOLD, "a ‹big› one", "a **‹big›** one"); both(T, Marks.BOLD, "a ‹big› one", "a **‹big›** one"); both(W, Marks.BOLD, "a ‹big› one", "a *‹big›* one"); both(D, Marks.BOLD, "a ‹big› one", "a **‹big›** one");
        both(G, Marks.ITALIC, "a ‹big› one", "a _‹big›_ one"); both(T, Marks.ITALIC, "a ‹big› one", "a __‹big›__ one"); both(W, Marks.ITALIC, "a ‹big› one", "a _‹big›_ one"); both(D, Marks.ITALIC, "a ‹big› one", "a *‹big›* one");
        both(D, Marks.UNDERLINE, "a ‹big› one", "a __‹big›__ one"); both(G, Marks.STRIKE, "‹old›", "~~‹old›~~"); both(W, Marks.STRIKE, "‹old›", "~‹old›~"); both(T, Marks.SPOILER, "‹he dies›", "||‹he dies›||");
        // one in the other
        is(G, Marks.ITALIC, "**‹big›**", "**_‹big›_**"); is(G, Marks.BOLD, "**_‹big›_**", "_‹big›_"); is(D, Marks.ITALIC, "**‹big›**", "***‹big›***"); is(D, Marks.BOLD, "***‹big›***", "*‹big›*"); is(D, Marks.ITALIC, "***‹big›***", "**‹big›**");
        is(G, Marks.BOLD, "‹a **b** c›", "**‹a b c›**"); is(G, Marks.ITALIC, "*‹big›*", "‹big›"); is(G, Marks.BOLD, "__‹big›__", "‹big›");
        is(G, Marks.BOLD, "**a** ‹b› **c**", "**a** **‹b›** **c**");
        // the room around it stays out, or it would not count
        is(G, Marks.BOLD, "a‹ big ›one", "a‹ **big** ›one"); is(G, Marks.BOLD, "a‹ **big** ›one", "a‹ big ›one");
        // nothing selected: the word, and one goes on writing behind it
        is(G, Marks.BOLD, "say hello¦", "say **hello**¦"); is(G, Marks.BOLD, "say **hello**¦", "say hello¦"); is(G, Marks.BOLD, "say he¦llo, you", "say **he¦llo**, you"); is(G, Marks.BOLD, "say **two wo¦rds** now", "say two wo¦rds now");
        is(W, Marks.BOLD, "می‌خواهم¦ بروم", "*می‌خواهم*¦ بروم"); is(G, Marks.BOLD, "it's¦", "**it's**¦");
        both(G, Marks.BOLD, "a ¦", "a **¦**"); both(D, Marks.ITALIC, "**¦**", "***¦***"); both(G, Marks.CODE, "¦", "`¦`"); both(W, Marks.STRIKE, "a ¦ b", "a ~¦~ b");
        is(G, Marks.ITALIC, "say **hello**¦", "say _**hello**_¦"); is(G, Marks.ITALIC, "say _**hello**_¦", "say **hello**¦"); is(W, Marks.STRIKE, "*a* *b*¦", "*a* ~*b*~¦"); is(G, Marks.PLAIN, "- ## a¦", "- a¦");
        // part of a word
        both(G, Marks.ITALIC, "un‹believ›able", "un*‹believ›*able"); is(W, Marks.BOLD, "un‹believ›able", "*un‹believ›able*");
        is(G, Marks.ITALIC, "a_‹b›_c", "a_*‹b›*_c");
        // several lines: each its own, behind what the line begins with
        both(G, Marks.BOLD, "‹- one\n- two\n\n1. three›", "‹- **one**\n- **two**\n\n1. **three**›"); is(G, Marks.BOLD, "‹- **one**\n- two›", "‹- **one**\n- **two**›"); is(T, Marks.BOLD, "‹a\nb›", "‹**a**\n**b**›");
        // code
        both(G, Marks.CODE, "run ‹ls -l› now", "run `‹ls -l›` now"); is(G, Marks.CODE, "run git-status¦.", "run `git-status`¦."); is(G, Marks.CODE, "(see /sdcard/a.txt¦)", "(see `/sdcard/a.txt`¦)"); is(G, Marks.CODE, "call foo()¦", "call `foo()`¦");
        both(G, Marks.CODE, "a ‹x`y› b", "a `` ‹x`y› `` b");
        both(G, Marks.CODE, "‹ls\ncd /›", "```\n‹ls\ncd /›\n```"); is(G, Marks.CODE, "‹```sh\nls\ncd /\n```›", "‹ls\ncd /›"); is(G, Marks.CODE, "do ‹ls\ncd› now", "do \n```\n‹ls\ncd›\n```\n now");
        is(G, Marks.CODE, "x\n  ‹if a:\n    b\n›y", "x\n```\n‹  if a:\n    b›\n```\ny"); is(G, Marks.CODE, "‹```\na\n```\nb›", "````\n‹```\na\n```\nb›\n````"); is(D, Marks.CODE, "‹\n\nls\ncd\n›", "\n\n```\n‹ls\ncd›\n```\n");
        // lines
        both(G, Marks.QUOTE, "‹one\n\ntwo›", "‹> one\n> \n> two›"); both(W, Marks.QUOTE, "‹one\n\ntwo›", "‹> one\n\n> two›"); is(G, Marks.QUOTE, "on¦e\ntwo", "> on¦e\n\ntwo"); is(D, Marks.QUOTE, "on¦e\ntwo", "> on¦e\ntwo");
        both(G, Marks.LIST, "‹one\ntwo›", "‹- one\n- two›"); is(G, Marks.NUMBERS, "‹- one\n\n- two›", "‹1. one\n\n2. two›"); is(G, Marks.TASKS, "‹1. one\n2. two›", "‹- [ ] one\n- [ ] two›"); is(G, Marks.TASKS, "- [x] one¦", "one¦"); is(G, Marks.LIST, "- [ ] one¦", "- one¦");
        is(G, Marks.LIST, "  one¦", "  - one¦"); both(G, Marks.LIST, "¦", "- ¦"); is(G, Marks.LIST, "a\n¦\n- b", "a\n- ¦\n- b"); is(G, Marks.LIST, "‹one\n›two", "‹- one›\n\ntwo"); is(G, Marks.LIST, "> one¦", "> - one¦");
        is(G, Marks.HEADING, "Ti¦tle\ntext", "# Ti¦tle\ntext"); is(G, Marks.HEADING, "# Ti¦tle", "## Ti¦tle"); is(G, Marks.HEADING, "## Ti¦tle", "### Ti¦tle"); is(G, Marks.HEADING, "### Ti¦tle", "Ti¦tle");
        // a link: the one that was copied last, or the place for it is selected
        is(G, Marks.LINK, "see ‹the page› now", "see [the page](‹url›) now"); is(G, Marks.LINK, "https://a.b/c_(d)¦", "[¦](https://a.b/c_%28d%29)");
        link = "https://a.b/c_(d)"; is(G, Marks.LINK, "see ‹the page› now", "see [the page](https://a.b/c_%28d%29)¦ now"); is(G, Marks.LINK, "see page¦", "see [page](https://a.b/c_%28d%29)¦"); is(G, Marks.LINK, "¦", "[¦](https://a.b/c_%28d%29)");
        is(G, Marks.LINK, "see [the ¦page](https://a.b/c_(d)) now", "see the page¦ now"); is(G, Marks.LINK, "[‹the page›](x)", "‹the page›");
        // plain, whatever app it came from
        is(W, Marks.PLAIN, "‹## Title\n> **Big** and *small* and ~~old~~, `a * b * c`\n- [Docs](https://a.b)\n- a_b_c, 2 * 3 * 4, a || b || c›", "‹Title\nBig and small and old, a * b * c\n- Docs (https://a.b)\n- a_b_c, 2 * 3 * 4, a || b || c›");
        is(G, Marks.PLAIN, "‹```sh\n# **x**\nls\n```\n***a***›", "‹# **x**\nls\na›"); is(G, Marks.PLAIN, "one\n**two** th¦ree\n**four**", "one\ntwo three¦\n**four**");
        // a clip as code
        same("a command", Marks.code("  ls -l\n", G, false, false), "`ls -l`"); same("lines", Marks.code("\n  if a:\n    b\n\n", T, false, false), "\n```\n  if a:\n    b\n```\n"); same("lines alone", Marks.code("a\nb", T, true, true), "```\na\nb\n```");
        same("is code already", Marks.code("```\na\nb\n```", G, true, true), "```\na\nb\n```"); same("nothing", Marks.code(" \n ", G, true, true), "");

        // any text, any place: no letter is lost, none is new, and the places are in it
        Random r = new Random(5);
        String[] bits = { "a", "bc", " ", "\n", "*", "**", "_", "__", "`", "```", "> ", "- ", "1. ", "# ", "~", "~~", "||", "سلام", "\u200c", "😀", "- [ ] ", "[x](y)", "\\", "$1" };
        int worst = 0;
        for (int i = 0; i < 60000; i++) {
            StringBuilder b = new StringBuilder();
            for (int n = r.nextInt(14); n >= 0; n--) b.append(bits[r.nextInt(bits.length)]);
            String s = b.toString();
            int f = s.offsetByCodePoints(0, r.nextInt(s.codePointCount(0, s.length()) + 1)), t = r.nextInt(3) == 0 ? f : s.offsetByCodePoints(0, r.nextInt(s.codePointCount(0, s.length()) + 1)), app = r.nextInt(4), what = r.nextInt(12);
            if (f > t) { int x = f; f = t; t = x; }
            if (!Marks.knows(app, what) || what == Marks.LINK) continue;
            String how = app + " " + what + " " + f + "-" + t + " " + s.replace("\n", "/");
            try {
                Marks m = Marks.of(s, f, t, app, what, null);
                String now = m.text.toString();
                if (m.from < 0 || m.from > m.to || m.to > now.length()) { worst++; System.out.println("BAD  places " + how); }
                String signs = "[\\s*_`~|>#+.\\d\\[\\]-]";
                if (!now.replaceAll(signs, "").equals(s.replaceAll(signs, ""))) { worst++; System.out.println("BAD  letters " + how + "\n  is   " + now.replace("\n", "/")); }
            } catch (Exception e) { worst++; System.out.println("BAD  " + how + " " + e + " " + e.getStackTrace()[0]); }
            if (worst > 5) break;
        }
        bad += worst;
        System.out.println(bad == 0 ? "good  formats, " + good : "BAD  " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
