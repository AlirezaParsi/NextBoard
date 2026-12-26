package dev.nextboard;

import android.inputmethodservice.AbstractInputMethodService;
import android.inputmethodservice.InputMethodService;
import android.os.Build.VERSION;
import android.util.Log;
import android.view.KeyEvent;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import java.util.function.BooleanSupplier;

/** Android's Back while one of our pages is open: one step back in them, not the end of the keyboard. It comes in one of two ways, the app in front decides which. */
final class Back {
    private final InputMethodService ime;
    private Object callback;
    private boolean on;

    /** [go]: did we have something to go back from? */
    Back(InputMethodService ime, BooleanSupplier go) {
        this.ime = ime;
        if (VERSION.SDK_INT >= 33) callback = (OnBackInvokedCallback) () -> { if (!go.getAsBoolean()) ime.requestHideSelf(0); };
        try {
            // as a key: the keyboard closes with its going up, but only when it hears here that this belongs to a press it saw go down
            Reflect.field(AbstractInputMethodService.class, "mDispatcherState").set(ime, new KeyEvent.DispatcherState() {
                @Override public void handleUpEvent(KeyEvent e) {
                    if (e.getKeyCode() != KeyEvent.KEYCODE_BACK || e.isCanceled() || !go.getAsBoolean()) super.handleUpEvent(e);
                    else reset();
                }
            });
        } catch (Throwable e) { Log.e(Start.TAG, "back", e); }
    }

    void listen(boolean now) {
        if (now == on || VERSION.SDK_INT < 33 || ime.getWindow() == null) return;
        on = now;
        OnBackInvokedDispatcher d = ime.getWindow().getOnBackInvokedDispatcher();
        if (now) d.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, (OnBackInvokedCallback) callback);
        else d.unregisterOnBackInvokedCallback((OnBackInvokedCallback) callback);
    }
}
