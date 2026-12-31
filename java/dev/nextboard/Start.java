package dev.nextboard;

import android.app.Application;
import android.inputmethodservice.AbstractInputMethodService;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserManager;
import android.provider.Settings;
import android.util.Log;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The way from "Gboard's process starts" to "our panel sits on Gboard's window". */
public final class Start {
    static final String TAG = "nextboard";
    /** Starts in a row that did not live for ten seconds: then Gboard runs without us, the user must never lose the keyboard. */
    private static final int TRIES = 3;

    /** Called by the native part (zygisk/src/lib.rs) before any of Gboard's code. */
    public static void begin() {
        Thread t = new Thread(() -> { try { waitForApp(); } catch (Throwable e) { Log.e(TAG, "start", e); } }, TAG);
        t.setDaemon(true);
        t.start();
    }

    private static void waitForApp() throws Exception {
        Class<?> at = Class.forName("android.app.ActivityThread");
        Application app = null;
        for (int i = 0; app == null; i++) {
            if (i > 12000) return;
            Thread.sleep(5);
            app = (Application) at.getDeclaredMethod("currentApplication").invoke(null);
        }
        // Android may start the keyboard before the first unlock after a restart of the phone. Its folder is closed until then, with the fonts, clips and settings,
        // and that same process lives on after it: it has to start once more, now with all of it
        UserManager user = app.getSystemService(UserManager.class);
        if (!user.isUserUnlocked()) {
            Log.i(TAG, "the phone is locked, waits");
            do Thread.sleep(500); while (!user.isUserUnlocked());
            Log.i(TAG, "unlocked, once more");
            Process.killProcess(Process.myPid());
            return;
        }
        app.getFilesDir().mkdirs();
        // for module/service.sh: a keyboard that is not named here started without us
        Files.write(new File(app.getFilesDir(), "nextboard.in").toPath(), (Process.myPid() + " " + Settings.Global.getString(app.getContentResolver(), Settings.Global.BOOT_COUNT)).getBytes());
        Handler main = new Handler(Looper.getMainLooper());
        File tries = new File(app.getFilesDir(), "nextboard.tries");
        String[] was = tries.exists() ? new String(Files.readAllBytes(tries.toPath())).split(" ") : new String[0];
        int n = was.length == 2 && was[0].equals(Build.ID) ? Integer.parseInt(was[1]) : 0;
        if (n >= TRIES) { Log.e(TAG, "stays off, the keyboard ended " + n + " times right after its start"); return; }
        Files.write(tries.toPath(), (Build.ID + " " + (n + 1)).getBytes());
        if (n == 0) Fonts.use(app); // a font that ends the keyboard is not tried again right away
        main.postDelayed(tries::delete, 10_000);

        // Every service of this process begins as a message to Android's own handler, so we get the keyboard itself, also when it is made again: after another keyboard was on, or when it moves to another screen.
        // The object that makes them (AppComponentFactory) is no place for us, Android puts a new one there when the look of the phone changes.
        Object thread = at.getDeclaredMethod("currentActivityThread").invoke(null);
        Runnable look = () -> {
            try {
                for (Object s : new ArrayList<>(((Map<?, ?>) Reflect.get(at, "mServices", thread)).values())) if (s instanceof InputMethodService && SEEN.add(s)) Deck.attach((InputMethodService) s);
            } catch (Throwable e) { Log.e(TAG, "services", e); }
        };
        Object android = Reflect.get(at, "mH", thread);
        int create = Reflect.field(android.getClass(), "CREATE_SERVICE").getInt(null);
        Handler.Callback between = between(at, thread, android);
        Field listener = Reflect.field(Handler.class, "mCallback");
        Handler.Callback before = (Handler.Callback) listener.get(android);
        listener.set(android, (Handler.Callback) m -> {
            if (m.what == create) main.post(look); // after its onCreate
            between.handleMessage(m);
            return before != null && before.handleMessage(m);
        });
        main.post(look); // one that was there before us
    }

    /** Android asks the service once, when it binds it, for whom to talk to. If we are too late for that, or the phone does not let us, Terminal.look does it:
     *  then Termux jumps when the keyboard opens, and that must never cost the user all the rest. */
    static Handler.Callback between(Class<?> at, Object thread, Object android) {
        try {
            int bind = Reflect.field(android.getClass(), "BIND_SERVICE").getInt(null);
            Field method = Reflect.field(AbstractInputMethodService.class, "mInputMethod");
            return m -> {
                if (m.what == bind) try {
                    for (Object s : ((Map<?, ?>) Reflect.get(at, "mServices", thread)).values()) if (s instanceof InputMethodService && method.get(s) == null)
                        method.set(s, Terminal.between((InputMethodService) s, ((InputMethodService) s).onCreateInputMethodInterface()));
                } catch (Throwable e) { Log.e(TAG, "between", e); }
                return false;
            };
        } catch (Throwable e) { Log.w(TAG, "between", e); return m -> false; }
    }

    /** The keyboards that have our panel. Only on the main thread. */
    private static final Set<Object> SEEN = Collections.newSetFromMap(new WeakHashMap<>());
}
