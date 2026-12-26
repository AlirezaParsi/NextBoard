package dev.nextboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** Questions to the module's root half (module/service.sh), through two pipes in the keyboard's private folder. One at a time, not on the main thread. */
final class Root {
    /** Nobody listens: the module is new and the phone was not started again since. */
    static final class Away extends IOException { }
    static final class Answer { final List<Found> texts = new ArrayList<>(); Bitmap picture; }

    static Answer ask(Context c, String what) throws Exception {
        FileDescriptor to, from = Os.open(open(c, "nextboard.told"), OsConstants.O_RDONLY | OsConstants.O_NONBLOCK, 0);
        try {
            try { to = Os.open(open(c, "nextboard.ask"), OsConstants.O_WRONLY | OsConstants.O_NONBLOCK, 0); } catch (ErrnoException e) { throw new Away(); }
            String id = String.format("%016x", new java.util.Random().nextLong());
            try { Os.write(to, ByteBuffer.wrap((id + " " + what + "\n").getBytes())); } finally { Os.close(to); }
            DataInputStream in = new DataInputStream(new BufferedInputStream(new Pipe(from), 1 << 16));
            // before it may be the rest of an answer nobody waited for
            for (int same = 0; same < 16; ) { int b = in.readUnsignedByte(); same = b == id.charAt(same) ? same + 1 : b == id.charAt(0) ? 1 : 0; }
            Answer a = new Answer();
            for (int kind; (kind = in.readByte()) != 'E'; ) {
                if (kind == 'T') {
                    Rect r = new Rect(in.readInt(), in.readInt(), in.readInt(), in.readInt());
                    a.texts.add(new Found(new String(bytes(in, in.readInt()), "UTF-8"), r, false));
                } else {
                    int w = in.readInt(), h = in.readInt();
                    a.picture = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    a.picture.copyPixelsFromBuffer(ByteBuffer.wrap(bytes(in, w * h * 4)));
                }
            }
            return a;
        } finally { Os.close(from); }
    }
    private static String open(Context c, String name) throws Away {
        File f = new File(c.getFilesDir(), name);
        if (!f.exists()) throw new Away();
        return f.getPath();
    }
    private static byte[] bytes(DataInputStream in, int n) throws IOException {
        if (n < 0 || n > 1 << 27) throw new IOException("size " + n);
        byte[] b = new byte[n];
        in.readFully(b);
        return b;
    }

    /** Waits for what comes, ten seconds in all. */
    private static final class Pipe extends InputStream {
        private final FileDescriptor from;
        private final long end = SystemClock.uptimeMillis() + 10_000;
        Pipe(FileDescriptor f) { from = f; }
        @Override public int read() throws IOException { byte[] one = new byte[1]; return read(one, 0, 1) < 0 ? -1 : one[0] & 255; }
        @Override public int read(byte[] b, int at, int most) throws IOException {
            while (true) {
                try {
                    StructPollfd p = new StructPollfd();
                    p.fd = from;
                    p.events = (short) OsConstants.POLLIN;
                    int left = (int) (end - SystemClock.uptimeMillis());
                    if (left <= 0 || Os.poll(new StructPollfd[] { p }, left) == 0) throw new IOException("no answer");
                    int n = Os.read(from, b, at, most);
                    return n == 0 ? -1 : n;
                } catch (ErrnoException e) { if (e.errno != OsConstants.EAGAIN && e.errno != OsConstants.EINTR) throw new IOException(e); }
            }
        }
    }
}
