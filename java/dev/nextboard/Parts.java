package dev.nextboard;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What one may want out of a longer text without the rest of it: links, email addresses, and numbers like a phone's, a card's or a code. */
final class Parts {
    static final int LINK = 1, NUMBER = 2, MAIL = 3;
    /** How much of a text is looked at, and the most that is kept of one: a log may have thousands of numbers. */
    static final int FAR = 100_000, MOST = 200;
    private static final String D = "[0-9۰-۹٠-٩]", END = "[^\\s<>\"«»“”؟،؛、。，]";
    // Android's \w and \b know all letters, so what is meant is written out
    private static final Pattern MAILS = Pattern.compile("[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]{1,63}(?:\\.[A-Za-z0-9-]{1,63})+"),
        // without http only names that are surely an address: "read.me" and "main.rs" are files
        LINKS = Pattern.compile("(?i:https?://|www\\.)" + END + "{2,2000}|(?<![A-Za-z0-9@._/-])(?:[A-Za-z0-9-]{1,63}\\.){1,4}(?i:com|org|net|edu|gov|io|me|ir|app|dev|gg|be|ly|co|ai|to|tv|ru|de|uk|fr|es|it|tr|in|br|xyz|info|shop|site|online)(?![A-Za-z0-9._@-])(?:/" + END + "{0,2000})?"),
        // an IBAN; then groups with a space between, as cards and phone numbers have them; then one run, with signs inside
        NUMBERS = Pattern.compile("(?<![A-Za-z0-9])[A-Z]{2}" + D + "{2}(?: ?" + D + "{4}){3,7}(?: ?" + D + "{1,4})?(?![A-Za-z0-9])"
            + "|(?<![\\p{L}0-9_.])(?:[+(]{1,2})?" + D + "{1,4}\\)?(?:[ -]" + D + "{2,4}){2,7}(?![\\p{L}0-9_])"
            + "|(?<![\\p{L}0-9_.])[+(]{0,2}" + D + "+(?:[-.,/)(٬٫]{1,2}" + D + "+)*(?![\\p{L}0-9_])");

    final int kind;
    final String text;
    private Parts(int kind, String text) { this.kind = kind; this.text = text; }

    static List<Parts> of(String s) {
        if (s.length() > FAR) s = s.substring(0, FAR);
        List<Parts> all = new ArrayList<>();
        // what is found is taken out: the numbers in a link are no numbers
        StringBuilder left = new StringBuilder(s);
        find(all, left, MAILS, MAIL);
        find(all, left, LINKS, LINK);
        find(all, left, NUMBERS, NUMBER);
        return all;
    }
    private static void find(List<Parts> all, StringBuilder left, Pattern p, int kind) {
        Set<String> had = new LinkedHashSet<>();
        Matcher m = p.matcher(left.toString());
        while (m.find()) {
            String s = kind == LINK ? trim(m.group()) : m.group();
            for (int i = m.start(); i < m.end(); i++) left.setCharAt(i, ' ');
            if (kind == NUMBER && s.chars().filter(Character::isDigit).count() < 4) continue;
            if (had.size() < MOST) had.add(s);
        }
        for (String s : had) all.add(new Parts(kind, s));
    }
    /** The end of the sentence is no part of the link, nor is the bracket it stands in. */
    private static String trim(String s) {
        for (int end = s.length(); ; end--) {
            char c = s.charAt(end - 1);
            if (".,;:!?'*_…".indexOf(c) < 0 && !(c == ')' && more(s, end, ')', '(')) && !(c == ']' && more(s, end, ']', '['))) return s.substring(0, end);
        }
    }
    private static boolean more(String s, int end, char close, char open) {
        int n = 0;
        for (int i = 0; i < end; i++) n += s.charAt(i) == close ? 1 : s.charAt(i) == open ? -1 : 0;
        return n > 0;
    }
}
