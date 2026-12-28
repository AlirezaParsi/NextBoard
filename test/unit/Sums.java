package dev.nextboard;

/** Sums before the cursor, and what only looks like one. Run by test/texts.sh */
public final class Sums {
    private static int bad;
    static void is(String text, String result) {
        Sum s = Sum.of(text);
        String r = s == null ? null : s.result;
        if (!java.util.Objects.equals(r, result)) { bad++; System.out.println("BAD  " + text + " is " + r + " and not " + result); }
    }
    public static void main(String[] a) {
        is("12*8", "96"); is("I pay 12 * 8", "96"); is("12×8=", "96"); is("2+3*4", "14"); is("(2+3)*4", "20"); is("10/4=", "2.5"); is("10 / 4", "2.5"); is("100-30", "70"); is("1/3=", "0.333333333333");
        is("0.1+0.2", "0.3"); is("-5+2", "-3"); is("5*-2", "-10"); is("2^10", "1024"); is("2^0.5", "1.41421356237"); is("2^3^2", "512"); is("1,200*3", "3600"); is("1,5*2", "3"); is("1,234,567+1", "1234568"); is(".5*4", "2");
        is("200+10%", "220"); is("200-10%", "180"); is("200*10%", "20"); is("50%", "0.5"); is("80%*50", "40"); is("(100+20)*10%", "12"); is("100+20*10%", "102");
        is("۱۲*۸", "۹۶"); is("۱۰÷۴=", "۲٫۵"); is("قیمت ۱٬۲۰۰×۳", "۳۶۰۰"); is("٣+٤", "٧"); is("۵−۹", "-۴"); is("100000*100000", "10000000000"); is("999999999999*999", "998999999999001"); is("2^60", "1152921504606846976"); is("1/3*3", "1"); is("2^-1", "0.5"); is("4^0.5", "2"); is("2^100", null);
        is("\n5+5", "10"); is("total: 5+5", "10"); is("a 5+5 = ", "10");
        for (String no : new String[] { "", "12", "hello", "12*", "2026-12-28", "28/12/2026", "0912-345-6789", "0912-3456789", "12/5", "a1+1", "v1.2.3", "1.2.3", "5/0=", "5 5", "(2+3", "2+3)", "1,2,3+4", "9^999^9", "9^999", "=", "()", "x=5", "$5", "user@10-20", "10:30-11:30",
            "5".repeat(200) + "+1", "1+".repeat(200) + "1", "(".repeat(90) + "1" }) is(no, null);
        Sum s = Sum.of("I pay 12 * 8 ");
        if (s == null || s.length != 7 || s.ended) { bad++; System.out.println("BAD  the place of the sum: " + (s == null ? "none" : s.length + " " + s.ended)); }
        s = Sum.of("so 12*8=");
        if (s == null || s.length != 5 || !s.ended) { bad++; System.out.println("BAD  the place of the sum with ="); }
        java.util.Random r = new java.util.Random(1);
        String some = "0123456789.,()+-*/^%= ۵×÷a";
        long t = System.nanoTime();
        for (int i = 0; i < 100_000; i++) { StringBuilder b = new StringBuilder(); for (int n = r.nextInt(40); n > 0; n--) b.append(some.charAt(r.nextInt(some.length()))); Sum.of(b); }
        long us = (System.nanoTime() - t) / 100_000_000;
        System.out.println(us + " µs each");
        if (bad > 0 || us > 200) System.exit(1);
        System.out.println("good sums");
    }
}
