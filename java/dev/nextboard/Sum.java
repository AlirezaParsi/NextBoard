package dev.nextboard;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The sum right before the cursor, worked out: "12*8" is 96, also in Persian and Arabic digits, with × ÷ ( ) % ^ and "1,200". Null when there is none, or when it looks like a date, a phone number or a range. */
final class Sum {
    /** The most characters a sum may have. */
    static final int LONGEST = 100;
    private static final String DIGITS = "۰۱۲۳۴۵۶۷۸۹", ARABIC = "٠١٢٣٤٥٦٧٨٩";
    private static final Pattern TAIL = Pattern.compile("[0-9.,()+*/^%\\- ]*[0-9)%] ?=? ?$"), NUMBER = Pattern.compile("\\d[\\d,]*(?:\\.\\d+)?|\\.\\d+"), THOUSANDS = Pattern.compile("\\d{1,3}(,\\d{3})+(\\.\\d+)?"), ONCE = Pattern.compile("[^,]*,\\d+");
    /** Only minus or slash without a space may be a date, a range, a page or half a phone number. */
    private static final Pattern NO_SUM = Pattern.compile("0\\d+[-/].*|\\d+([-/])\\d+(\\1\\d+)+|\\d+/\\d+");

    /** What stands in the text, with its length, and what it makes. [ended]: with "=" behind it, so the result goes after it. */
    final String result;
    final int length;
    final boolean ended;
    private Sum(String result, int length, boolean ended) { this.result = result; this.length = length; this.ended = ended; }

    /** [before]: the text left of the cursor, or its end. */
    static Sum of(CharSequence before) {
        if (before == null) return null;
        String all = before.subSequence(Math.max(0, before.length() - LONGEST - 1), before.length()).toString(), s = plain(all);
        Matcher m = TAIL.matcher(s);
        if (!m.find()) return null;
        int from = m.start();
        while (from < s.length() && " ,".indexOf(s.charAt(from)) >= 0) from++;
        // cut off, or part of a word, a version or a name
        if (from == 0 && s.length() > LONGEST || from > 0 && from == m.start() && (Character.isLetterOrDigit(s.charAt(from - 1)) || "_@#$:\\".indexOf(s.charAt(from - 1)) >= 0)) return null;
        String sum = s.substring(from).trim();
        boolean ended = sum.endsWith("=");
        if (ended) sum = sum.substring(0, sum.length() - 1).trim();
        if (!ended && NO_SUM.matcher(sum).matches()) return null;
        try {
            Sum.Reader r = new Reader(sum);
            BigDecimal x = r.plus();
            r.space();
            if (r.at < sum.length() || r.signs == 0) return null;
            // whole numbers to the last digit, or not at all
            x = x.stripTrailingZeros();
            if (x.scale() > 0) x = x.round(new MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros();
            String out = x.toPlainString();
            if (out.length() > 20) return null;
            return new Sum(like(all.substring(from), out), all.length() - from, ended);
        } catch (ArithmeticException | NumberFormatException | IndexOutOfBoundsException e) { return null; } // through zero, or not finished
    }

    /** Every sign as a computer writes it, one for one, so that places stay the same. */
    private static String plain(String s) {
        StringBuilder b = new StringBuilder(s);
        for (int i = 0; i < b.length(); i++) {
            char c = b.charAt(i);
            int d = Math.max(DIGITS.indexOf(c), ARABIC.indexOf(c));
            b.setCharAt(i, d >= 0 ? (char) ('0' + d) : c == '×' || c == '∗' || c == '·' ? '*' : c == '÷' || c == '∕' ? '/' : c == '−' || c == '–' ? '-' : c == '٪' ? '%' : c == '٫' ? '.' : c == '٬' ? ',' : c == '\u00a0' || c == '\u202f' ? ' ' : c);
        }
        return b.toString();
    }
    /** In the digits the sum has. */
    private static String like(String sum, String out) {
        for (String d : new String[] { DIGITS, ARABIC }) if (sum.chars().anyMatch(c -> d.indexOf(c) >= 0)) {
            StringBuilder b = new StringBuilder();
            for (char c : out.toCharArray()) b.append(c == '.' ? '٫' : c == '-' ? c : d.charAt(c - '0'));
            return b.toString();
        }
        return out;
    }

    private static final class Reader {
        final String s;
        int at, signs;
        /** The last part was a percentage alone: "200 + 10%" is 220. */
        private boolean percent;
        Reader(String s) { this.s = s; }
        void space() { while (at < s.length() && s.charAt(at) == ' ') at++; }
        private boolean next(char c) { space(); if (at < s.length() && s.charAt(at) == c) { at++; return true; } return false; }
        BigDecimal plus() {
            BigDecimal x = times();
            for (;;) {
                boolean add = next('+');
                if (!add && !next('-')) return x;
                signs++;
                percent = false;
                BigDecimal y = times();
                if (percent) y = y.multiply(x);
                percent = false;
                x = add ? x.add(y) : x.subtract(y);
            }
        }
        private BigDecimal times() {
            BigDecimal x = power();
            for (;;) {
                boolean times = next('*');
                if (!times && !next('/')) return x;
                signs++;
                BigDecimal y = power();
                percent = false;
                x = times ? x.multiply(y) : x.divide(y, MathContext.DECIMAL128);
            }
        }
        private BigDecimal power() {
            BigDecimal x = one();
            if (!next('^')) return x;
            signs++;
            BigDecimal y = power();
            percent = false;
            if (Math.abs(y.doubleValue()) > 999) throw new ArithmeticException();
            try { int n = y.intValueExact(); return n >= 0 && x.precision() * n < 400 ? x.pow(n) : x.pow(n, MathContext.DECIMAL128); }
            catch (ArithmeticException e) { return new BigDecimal(Math.pow(x.doubleValue(), y.doubleValue()), MathContext.DECIMAL64); }
        }
        private BigDecimal one() {
            if (next('-')) return one().negate();
            BigDecimal x;
            if (next('(')) { x = plus(); if (!next(')')) throw new NumberFormatException(); percent = false; }
            else {
                Matcher m = NUMBER.matcher(s);
                space();
                if (!m.find(at) || m.start() != at) throw new NumberFormatException();
                at = m.end();
                String n = m.group();
                // "1,200" and "1,5": three digits behind each comma are thousands
                if (n.indexOf(',') >= 0) n = THOUSANDS.matcher(n).matches() ? n.replace(",", "") : ONCE.matcher(n).matches() ? n.replace(',', '.') : "";
                x = new BigDecimal(n);
            }
            if (next('%')) { signs++; percent = true; x = x.movePointLeft(2); }
            return x;
        }
    }
}
