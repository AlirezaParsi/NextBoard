package dev.nextboard;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.graphics.fonts.FontStyle;
import android.graphics.text.TextRunShaper;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** The user's own letters and emoji, in the keyboard only. Every typeface Android gave this process gets them, in place, so it does not matter
 *  which one the keyboard asks for. What the user's files do not have comes from the phone's, as always. */
final class Fonts {
    private static final int[] WEIGHTS = { 400, 500, 700 };
    /** They own the native halves the phone's typefaces now use. */
    private static final List<Typeface> held = new ArrayList<>();

    /** Before the keyboard draws anything. */
    static void use(Context c) {
        FontFamily letters = own(new File(c.getFilesDir(), "nextboard.font")), emoji = own(new File(c.getFilesDir(), "nextboard.emoji"));
        if (letters == null && emoji == null) return;
        try {
            Map<Typeface, String> all = new IdentityHashMap<>();
            for (Typeface t : new Typeface[] { Typeface.DEFAULT, Typeface.DEFAULT_BOLD, Typeface.SANS_SERIF }) all.put(t, "sans-serif");
            for (Typeface t : (Typeface[]) Reflect.get(Typeface.class, "sDefaults", null)) if (t != null) all.put(t, "sans-serif");
            for (Object e : ((Map<?, ?>) Reflect.get(Typeface.class, "sSystemFontMap", null)).entrySet()) all.put((Typeface) ((Map.Entry<?, ?>) e).getValue(), (String) ((Map.Entry<?, ?>) e).getKey());
            Map<Typeface, Typeface> made = new IdentityHashMap<>();
            for (Map.Entry<Typeface, String> e : all.entrySet()) {
                Typeface t = e.getKey();
                String name = e.getValue();
                boolean plain = !name.contains("mono") && (!name.contains("serif") || name.startsWith("sans-serif"));
                if (emoji == null && !plain) continue;
                Typeface.CustomFallbackBuilder b = new Typeface.CustomFallbackBuilder(letters != null && plain ? letters : phones(t));
                if (emoji != null) b.addCustomFallback(emoji);
                made.put(t, b.setSystemFallback(name).setStyle(new FontStyle(t.getWeight(), t.isItalic() ? FontStyle.FONT_SLANT_ITALIC : FontStyle.FONT_SLANT_UPRIGHT)).build());
            }
            held.addAll(made.values());
            for (Map.Entry<Typeface, Typeface> e : made.entrySet()) {
                java.lang.reflect.Field f = Reflect.field(Typeface.class, "native_instance");
                f.setLong(e.getKey(), f.getLong(e.getValue()));
            }
            Method m = Typeface.class.getDeclaredMethod("setDefault", Typeface.class);
            m.setAccessible(true);
            m.invoke(null, Typeface.DEFAULT); // for text that names none
            Log.i(Start.TAG, "own fonts in " + made.size() + " typefaces");
        } catch (Throwable e) { Log.e(Start.TAG, "fonts", e); }
    }

    private static FontFamily own(File f) {
        if (!f.exists()) return null;
        try {
            if (!moving(f)) return new FontFamily.Builder(new Font.Builder(f).build()).build();
            List<Font> all = new ArrayList<>();
            for (int w : WEIGHTS) all.add(new Font.Builder(f).setWeight(w).setFontVariationSettings("'wght' " + w).build());
            return family(all);
        } catch (Exception e) { Log.e(Start.TAG, f.getName(), e); return null; }
    }
    /** One file with every weight in it has a table of that name. */
    private static boolean moving(File f) throws IOException {
        byte[] b = new byte[1024];
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) { r.read(b); }
        return new String(b, java.nio.charset.StandardCharsets.ISO_8859_1).contains("fvar");
    }
    /** The files this typeface draws its letters with, asked by drawing one. */
    private static FontFamily phones(Typeface t) {
        List<Font> all = new ArrayList<>();
        for (int w : WEIGHTS) {
            Paint p = new Paint();
            p.setTypeface(Typeface.create(t, w, t.isItalic()));
            all.add(TextRunShaper.shapeTextRun("a", 0, 1, 0, 1, 0, 0, false, p).getFont(0));
        }
        return family(all);
    }
    private static FontFamily family(List<Font> all) {
        FontFamily.Builder b = new FontFamily.Builder(all.get(0));
        for (Font f : all.subList(1, all.size())) try { b.addFont(f); } catch (IllegalArgumentException e) { } // that weight is in it: the phone has one file for both
        return b.build();
    }
}
