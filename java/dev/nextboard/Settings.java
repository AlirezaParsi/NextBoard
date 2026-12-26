package dev.nextboard;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/** What the user chose on the module's page (module/webroot, written by module/settings.sh): "greek=0" or "clips=100", a line each. What is not named is as we made it. */
final class Settings {
    static File file(Context c) { return new File(c.getFilesDir(), "nextboard.conf"); }
    static Map<String, String> read(Context c) {
        Map<String, String> all = new HashMap<>();
        try {
            File f = file(c);
            if (f.exists()) for (String l : Files.readAllLines(f.toPath())) {
                int i = l.indexOf('=');
                if (i > 0) all.put(l.substring(0, i), l.substring(i + 1).trim());
            }
        } catch (Exception e) { Log.e(Start.TAG, "settings", e); }
        return all;
    }
}
