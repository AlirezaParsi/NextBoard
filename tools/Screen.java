import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;

/** A second display nobody sees, to try the keyboard while the phone is in use. As root, by app_process.
 *  Prints its number. A line on stdin is a file to save a picture to, the end of stdin closes it. */
public class Screen {
    public static void main(String[] a) throws Exception {
        int w = 1080, h = Integer.parseInt(a[0]), dpi = 440;
        android.os.Looper.prepareMainLooper();
        Class<?> at = Class.forName("android.app.ActivityThread");
        Context c = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        ImageReader r = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3);
        // public, own content, touch, trusted, its own group, always unlocked, its own focus: the real screen keeps its own
        int flags = 1 | 1 << 3 | 1 << 6 | 1 << 8 | 1 << 10 | 1 << 11 | 1 << 12 | 1 << 14;
        VirtualDisplay d = c.getSystemService(DisplayManager.class).createVirtualDisplay("kbtest", w, h, dpi, r.getSurface(), flags);
        int id = d.getDisplay().getDisplayId();
        Object wm = Class.forName("android.view.WindowManagerGlobal").getMethod("getWindowManagerService").invoke(null);
        Class.forName("android.view.IWindowManager").getMethod("setDisplayImePolicy", int.class, int.class).invoke(wm, id, 0);
        System.out.println("display " + id);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        Bitmap last = null;
        for (String path; (path = in.readLine()) != null; ) {
            Image i = r.acquireLatestImage();
            if (i != null) {
                Image.Plane p = i.getPlanes()[0];
                last = Bitmap.createBitmap(p.getRowStride() / 4, h, Bitmap.Config.ARGB_8888);
                last.copyPixelsFromBuffer(p.getBuffer());
                i.close();
            }
            if (last != null) try (FileOutputStream o = new FileOutputStream(path)) {
                last.compress(Bitmap.CompressFormat.PNG, 100, o);
            }
            System.out.println(last == null ? "nothing yet" : "saved " + path);
        }
        d.release();
        System.exit(0);
    }
}
