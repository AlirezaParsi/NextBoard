package dev.nextboard.test;
import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.webkit.*;
/** The module's page as a root manager shows it, with a root manager that only writes down what it is asked. */
public class Web extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView w = new WebView(this);
        w.getSettings().setJavaScriptEnabled(true);
        w.addJavascriptInterface(new Object() {
            @JavascriptInterface public void exec(String c, String o, String name) {
                Log.i("nbfield", "root: " + c);
                String out = c.endsWith(" get") ? "clips=100\\ngreek=0\\nemoji=Twemoji.ttf\\nphotos=1\\n" : c.endsWith(" files") ? "font /data/media/0/Download/Vazirmatn[wght].ttf\\nemoji /data/media/0/Download/Telegram/Twemoji.ttf\\nfont /data/media/0/Fonts/It is mine.otf\\n" : "";
                w.post(() -> w.evaluateJavascript(name + "(0, '" + out + "', '')", null));
            }
        }, "ksu");
        String l = getIntent().getStringExtra("lang");
        w.loadUrl("file:///android_asset/webroot/index.html" + (l == null ? "" : "?lang=" + l));
        w.setFitsSystemWindows(true);
        setContentView(w);
    }
}
