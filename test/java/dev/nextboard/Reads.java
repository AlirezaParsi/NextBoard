package dev.nextboard;

import android.app.Instrumentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import java.util.List;

/** Google's readers, on pictures with known content. Run by test/reads.sh */
public class Reads extends Instrumentation {
    private Bundle args;
    @Override public void onCreate(Bundle b) { args = b; start(); }
    private void say(String s) { Bundle b = new Bundle(); b.putString("stream", s + "\n"); sendStatus(0, b); }
    private void check(String what, Object is, Object want) { say((is.equals(want) ? "good " : "BAD  ") + what + ": " + is); }
    private static List<String> texts(List<Found> l) { return l.stream().map(f -> f.text).collect(java.util.stream.Collectors.toList()); }
    static Bitmap picture(Context c) {
        Bitmap b = Bitmap.createBitmap(1080, 1400, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(b);
        k.drawColor(Color.WHITE);
        for (String[] s : new String[][] { { "qr", "80" }, { "ean", "560" } }) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            k.drawBitmap(BitmapFactory.decodeResource(c.getResources(), c.getResources().getIdentifier(s[0], "drawable", c.getPackageName()), o), Integer.parseInt(s[1]), 80, null);
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(52);
        k.drawText("Table 12 is ready", 80, 700, p);
        k.drawText("Call 0912 345 6789", 80, 1100, p);
        return b;
    }
    @Override public void onStart() {
        try {
            Google g = new Google(getTargetContext());
            // any picture: only how much is found at which size, not what
            if (args.containsKey("file")) {
                Bitmap f = BitmapFactory.decodeFile(args.getString("file"));
                say(f.getWidth() + "x" + f.getHeight());
                for (int k = 1; k <= 6; k++) { long t = SystemClock.uptimeMillis(); StringBuilder l = new StringBuilder(); for (Found c : g.codes(k == 1 ? f : Bitmap.createScaledBitmap(f, f.getWidth() * k, f.getHeight() * k, true))) l.append(" ").append(c.text.length()); say("codes at x" + k + ":" + l + ", " + (SystemClock.uptimeMillis() - t) + " ms"); }
                StringBuilder l = new StringBuilder(); for (Found c : g.all(f, List.of())) l.append(c.code ? " code " : " text ").append(c.text.length());
                say("on the page:" + l);
                finish(0, new Bundle());
                return;
            }
            Bitmap b = picture(getTargetContext());
            for (int i = 0; i < 2; i++) {
                long t = SystemClock.uptimeMillis();
                List<String> codes = texts(g.codes(b));
                long u = SystemClock.uptimeMillis();
                List<Found> found = g.text(b);
                List<String> text = texts(found);
                say((i == 0 ? "first time" : "again") + ": codes " + (u - t) + " ms, text " + (SystemClock.uptimeMillis() - u) + " ms");
                if (i == 0) continue;
                check("both codes, one with Persian in it", new java.util.TreeSet<>(codes), new java.util.TreeSet<>(List.of("https://example.org/سلام?a=1", "4006381333931")));
                check("the lines of text", text, List.of("Table 12 is ready", "Call 0912 345 6789"));
                check("an app's own words instead of what is read at their place", texts(g.all(b, List.of(new Found("میز ۱۲", new android.graphics.Rect(0, 600, 1080, 750), false)))).subList(2, 4), List.of("میز ۱۲", "Call 0912 345 6789"));
                check("where they stand", found.get(0).at.contains(300, 690) && !found.get(0).at.contains(300, 1090) && found.get(1).at.contains(300, 1090), true);
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            Bitmap dense = BitmapFactory.decodeResource(getTargetContext().getResources(), getTargetContext().getResources().getIdentifier("dense", "drawable", getTargetContext().getPackageName()), o);
            check("a dense code with under two dots for each of its own, " + dense.getWidth() + "x" + dense.getHeight() + ": nothing as it is", g.codes(dense).size(), 0);
            List<Found> page = g.all(dense, List.of());
            check("all of it on the page, and nothing else", page.size() + " with " + page.get(0).text.length(), "1 with 494");
            Bitmap none = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888);
            check("an empty picture has nothing", g.codes(none).size() + g.text(none).size(), 0);
        } catch (Throwable e) { Log.e("nbstand", "ended", e); say("BAD ended: " + e); }
        finish(0, new Bundle());
    }
}
