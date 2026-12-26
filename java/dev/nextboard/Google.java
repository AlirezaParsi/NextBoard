package dev.nextboard;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Google's readers for text (Latin letters only) and codes, on the phone itself: the ones behind Gboard's own "Scan text". Play services loads them into the app that asks.
 *  The calls are those of Google's public libraries play-services-mlkit-text-recognition and -barcode-scanning, without their many classes and their statistics. Not for the main thread. */
final class Google {
    private static final String GMS = "com.google.android.gms", LOADER = GMS + ".dynamite.IDynamiteLoader", READER = "com.google.mlkit.vision.";
    private final Context app;
    private IBinder text, codes;
    Google(Context c) { app = c; }

    /** Not on the phone yet; Play services was asked to fetch it. */
    static final class Missing extends Exception { }

    /** The codes, then what an app says is there, then what else can be read in the picture. */
    List<Found> all(Bitmap b, List<Found> known) throws Exception {
        List<Found> all = new ArrayList<>(codes(b, 4));
        all.addAll(known);
        for (Found f : text(b)) {
            boolean has = false;
            // the app's own words are right in every language
            for (Found k : known) has |= f.at != null && k.at.contains(f.at.centerX(), f.at.centerY());
            if (!has) all.add(f);
        }
        return all;
    }
    List<Found> text(Bitmap b) throws Exception {
        if (text == null) text = reader("ocr", ".vision.text.mlkit.TextRecognizerCreator", "text.aidls.ITextRecognizer", p -> { });
        List<Found> all = new ArrayList<>();
        Parcel p = read(text, "text.aidls.ITextRecognizer", b);
        if (p.readInt() != 0) parts(p, n -> { if (n == 2) each(p, all, false); });
        p.recycle();
        return all;
    }
    /** [most]: how many times larger to look again while nothing is found. Under three dots of the picture for one of a dense code are too few for the reader. */
    List<Found> codes(Bitmap b, int most) throws Exception {
        List<Found> f = codes(b);
        for (int k = 2; k <= most && f.isEmpty() && (long) b.getWidth() * b.getHeight() * k * k < 9_000_000; k++) f = codes(Bitmap.createScaledBitmap(b, b.getWidth() * k, b.getHeight() * k, true));
        return f;
    }
    List<Found> codes(Bitmap b) throws Exception {
        if (codes == null) codes = reader("barcode", ".vision.barcode.mlkit.BarcodeScannerCreator", "barcode.aidls.IBarcodeScanner", p -> numbers(p, 0, 0)); // 0: every kind
        List<Found> all = new ArrayList<>();
        Parcel p = read(codes, "barcode.aidls.IBarcodeScanner", b);
        each(p, all, true);
        p.recycle();
        return all;
    }

    private IBinder reader(String module, String maker, String name, Consumer<Parcel> options) throws Exception {
        IBinder loader = (IBinder) app.createPackageContext(GMS, Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY).getClassLoader().loadClass(GMS + ".chimera.container.DynamiteLoaderImpl").newInstance();
        String id = GMS + ".vision." + module;
        Parcel p = call(loader, LOADER, 5, q -> { q.writeStrongBinder(new Box(app)); q.writeString(id); q.writeInt(1); });
        int version = p.readInt();
        p.recycle();
        if (version <= 0) {
            app.sendBroadcast(new Intent(GMS + ".vision.DEPENDENCY").setClassName(GMS, GMS + ".vision.DependencyBroadcastReceiverProxy")
                .putExtra(GMS + ".vision.DEPENDENCIES", module + ",tflite_dynamite").putExtra("requester_app_package", app.getPackageName()));
            throw new Missing();
        }
        p = call(loader, LOADER, 4, q -> { q.writeStrongBinder(new Box(app)); q.writeString(id); q.writeInt(version); });
        Context its = (Context) open(p.readStrongBinder());
        p.recycle();
        if (its == null) throw new Missing();
        IBinder make = (IBinder) its.getClassLoader().loadClass(GMS + maker).newInstance();
        p = call(make, READER + name + "Creator", 1, q -> { q.writeStrongBinder(new Box(app)); options.accept(q); });
        IBinder reader = p.readStrongBinder();
        p.recycle();
        call(reader, READER + name, 1, q -> { }).recycle();
        return reader;
    }
    private static Parcel read(IBinder reader, String name, Bitmap b) throws RemoteException {
        return call(reader, READER + name, 3, q -> { q.writeStrongBinder(new Box(b)); numbers(q, -1, b.getWidth(), b.getHeight(), 0); }); // -1: a Bitmap, 0: upright
    }
    private static Parcel call(IBinder to, String name, int what, Consumer<Parcel> with) throws RemoteException {
        Parcel in = Parcel.obtain(), out = Parcel.obtain();
        in.writeInterfaceToken(name);
        with.accept(in);
        to.transact(what, in, out, 0);
        in.recycle();
        out.readException();
        return out;
    }

    /** An object on its way through a Parcel within one process. The other side takes it out of the only field, so there must be no second one. */
    private static final class Box extends Binder implements IInterface {
        private final Object it;
        Box(Object o) { it = o; attachInterface(this, GMS + ".dynamic.IObjectWrapper"); }
        @Override public IBinder asBinder() { return this; }
    }
    private static Object open(IBinder b) throws IllegalAccessException {
        if (b != null) for (Field f : b.getClass().getDeclaredFields()) if (!f.isSynthetic() && !Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); return f.get(b); }
        return null;
    }

    // ---- how Google writes objects: before each part its number and size

    private static void numbers(Parcel p, int... all) {
        p.writeInt(1); // there is one
        p.writeInt(0xffff0000 | 20293);
        p.writeInt(all.length * 8);
        for (int i = 0; i < all.length; i++) { p.writeInt(4 << 16 | i + 1); p.writeInt(all[i]); }
    }
    private static int size(Parcel p, int head) { return head >>> 16 == 0xffff ? p.readInt() : head >>> 16; }
    private static void parts(Parcel p, IntConsumer part) {
        int size = size(p, p.readInt()), end = p.dataPosition() + size;
        while (p.dataPosition() < end) {
            int head = p.readInt(), n = size(p, head), next = p.dataPosition() + n;
            if (n < 0 || next > end) throw new IllegalStateException("not what Google's readers wrote until now");
            part.accept(head & 0xffff);
            p.setDataPosition(next);
        }
    }
    /** A list of codes: their text is part 3, or as people read it part 2. Or one of paragraphs: 1, and their place 2. */
    private static void each(Parcel p, List<Found> to, boolean codes) {
        for (int n = p.readInt(); n > 0; n--) {
            if (p.readInt() == 0) continue;
            String[] s = new String[4];
            Rect[] at = new Rect[1];
            parts(p, i -> { if (i == (codes ? 2 : 1) || codes && i == 3) s[i] = p.readString(); else if (!codes && i == 2) at[0] = Rect.CREATOR.createFromParcel(p); });
            String t = s[3] != null ? s[3] : s[2] != null ? s[2] : s[1];
            if (t != null && !t.trim().isEmpty()) to.add(new Found(t, at[0], codes));
        }
    }
}
