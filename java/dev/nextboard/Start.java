package dev.nextboard;

import android.app.Activity;
import android.app.AppComponentFactory;
import android.app.Application;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Map;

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
        Handler main = new Handler(Looper.getMainLooper());
        File tries = new File(app.getFilesDir(), "nextboard.tries");
        String[] was = tries.exists() ? new String(Files.readAllBytes(tries.toPath())).split(" ") : new String[0];
        int n = was.length == 2 && was[0].equals(Build.ID) ? Integer.parseInt(was[1]) : 0;
        if (n >= TRIES) { Log.e(TAG, "stays off, the keyboard ended " + n + " times right after its start"); return; }
        app.getFilesDir().mkdirs();
        Files.write(tries.toPath(), (Build.ID + " " + (n + 1)).getBytes());
        if (n == 0) Fonts.use(app); // a font that ends the keyboard is not tried again right away
        main.postDelayed(tries::delete, 10_000);

        // Android asks this object for every service it makes, so we get the keyboard itself, also when it is made again
        Object thread = at.getDeclaredMethod("currentActivityThread").invoke(null);
        Object bound = Reflect.get(at, "mBoundApplication", thread);
        Object apk = Reflect.get(bound.getClass(), "info", bound);
        AppComponentFactory real = (AppComponentFactory) Reflect.get(apk.getClass(), "mAppComponentFactory", apk);
        Reflect.field(apk.getClass(), "mAppComponentFactory").set(apk, new Factory(real));
        // one that was there before us
        main.post(() -> {
            try {
                for (Object s : new ArrayList<>(((Map<?, ?>) Reflect.get(at, "mServices", thread)).values())) found(s);
            } catch (Throwable e) { Log.e(TAG, "services", e); }
        });
    }

    private static Object seen;
    /** On the main thread, after the keyboard's own onCreate. */
    private static void found(Object service) {
        if (!(service instanceof InputMethodService) || service == seen) return;
        seen = service;
        Deck.attach((InputMethodService) service);
    }

    private static final class Factory extends AppComponentFactory {
        private final AppComponentFactory real;
        Factory(AppComponentFactory real) { this.real = real; }
        @Override public Service instantiateService(ClassLoader l, String name, Intent i) throws InstantiationException, IllegalAccessException, ClassNotFoundException {
            Service s = real.instantiateService(l, name, i);
            new Handler(Looper.getMainLooper()).post(() -> found(s));
            return s;
        }
        @Override public Application instantiateApplication(ClassLoader l, String n) throws InstantiationException, IllegalAccessException, ClassNotFoundException { return real.instantiateApplication(l, n); }
        @Override public Activity instantiateActivity(ClassLoader l, String n, Intent i) throws InstantiationException, IllegalAccessException, ClassNotFoundException { return real.instantiateActivity(l, n, i); }
        @Override public BroadcastReceiver instantiateReceiver(ClassLoader l, String n, Intent i) throws InstantiationException, IllegalAccessException, ClassNotFoundException { return real.instantiateReceiver(l, n, i); }
        @Override public ContentProvider instantiateProvider(ClassLoader l, String n) throws InstantiationException, IllegalAccessException, ClassNotFoundException { return real.instantiateProvider(l, n); }
    }
}
