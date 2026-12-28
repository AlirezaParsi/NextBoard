public class Probe {
    public static void main(String[] a) throws Exception {
        System.load(a[0]);
        Thread.sleep(300);
        boolean on = false;
        for (Thread t : Thread.getAllStackTraces().keySet()) on |= t.getName().equals("nextboard");
        System.out.println(on ? "the panel's thread runs" : "THE PANEL DID NOT START");
        boolean good = on;
        // for test/open.sh: the places the start code opens, and the names the panel looks for, each in one of these
        String[] in = { "android.app.ActivityThread", "android.app.ActivityThread$H", "android.os.Handler", "android.graphics.Typeface", "android.inputmethodservice.AbstractInputMethodService",
            "android.inputmethodservice.InputMethodService", "com.android.internal.inputmethod.IInputMethod$StartInputParams" };
        for (int i = 2; i < a.length; i++) {
            boolean seen = false, asked = false;
            for (String c : in) if (has(Class.forName(c), a[i])) {
                seen = true;
                for (String o : a[1].split(" ")) asked |= ("L" + c.replace('.', '/') + ";").startsWith(o);
            }
            System.out.println((!seen ? "CLOSED       " : !asked ? "NOT ASKED FOR " : "open         ") + a[i]);
            good &= seen && asked;
        }
        System.exit(good ? 0 : 1);
    }
    static boolean has(Class<?> c, String name) {
        for (java.lang.reflect.Field f : c.getDeclaredFields()) if (f.getName().equals(name)) return true;
        for (java.lang.reflect.Method m : c.getDeclaredMethods()) if (m.getName().equals(name)) return true;
        return false;
    }
}
