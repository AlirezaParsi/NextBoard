package dev.nextboard.test;
import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.util.Log;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.TextView;
/** Takes text the way Termux does: no text field, letters go out when they are committed, a deletion is so many backspaces, and nobody can ask it for its text.
 *  Letters are there at once, but every key, also those backspaces, goes through Android's queue and comes after what waits there already. */
public class Term extends Activity {
    public static final class Shell extends BaseInputConnection {
        private final StringBuilder text = new StringBuilder();
        private int at;
        private final TextView shown;
        private final View view;
        public Shell(View v) { super(v, true); view = v; shown = v instanceof TextView ? (TextView) v : null; }
        private void out(CharSequence s) {
            for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\n') { text.setLength(at = 0); note("Enter"); } else if (s.charAt(i) == 127) back(); else if (s.charAt(i) == 5) at = text.length(); else if (s.charAt(i) == 21) { text.delete(0, at); at = 0; } else text.insert(at++, s.charAt(i));
            note("text");
        }
        public String said = "";
        private void note(String what) { said = what; if (shown != null) { Log.i("nbfield", what + " [" + this + "]"); shown.setText("$ " + text); } }
        @Override public boolean finishComposingText() { super.finishComposingText(); Editable e = getEditable(); out(e); e.clear(); return true; }
        @Override public boolean commitText(CharSequence s, int n) { super.commitText(s, n); Editable e = getEditable(); out(e); e.clear(); return true; }
        @Override public boolean deleteSurroundingText(int left, int right) { for (int i = 0; i < left; i++) sendKeyEvent(new KeyEvent(0, KeyEvent.KEYCODE_DEL)); return super.deleteSurroundingText(left, right); }
        // what Termux leaves to Android, and Android does nothing
        @Override public boolean performContextMenuAction(int id) { Log.i("nbfield", "menu " + (id == android.R.id.paste ? "paste" : id == android.R.id.pasteAsPlainText ? "paste as plain text" : "" + id)); return super.performContextMenuAction(id); }
        @Override public boolean commitContent(InputContentInfo c, int flags, Bundle b) { Log.i("nbfield", "content " + c.getDescription()); return super.commitContent(c, flags, b); }
        private void back() { int n = at > 0 ? at - text.offsetByCodePoints(at, -1) : 0; text.delete(at - n, at); at -= n; }
        @Override public boolean sendKeyEvent(KeyEvent e) { if (e.getAction() == KeyEvent.ACTION_DOWN) view.post(() -> key(e)); return true; }
        private void key(KeyEvent e) {
            if (e.isCtrlPressed() && e.isAltPressed() && e.getUnicodeChar(0) == 'v') {
                android.content.ClipData c = view.getContext().getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
                String s = c == null ? "" : String.valueOf(c.getItemAt(0).getText());
                text.insert(at, s); at += s.length();
                note("paste");
                return;
            }
            switch (e.getKeyCode()) {
                case KeyEvent.KEYCODE_DEL: back(); break;
                case KeyEvent.KEYCODE_ENTER: out("\n"); return;
                case KeyEvent.KEYCODE_MOVE_HOME: at = 0; break;
                case KeyEvent.KEYCODE_MOVE_END: at = text.length(); break;
                case KeyEvent.KEYCODE_FORWARD_DEL: if (at < text.length()) text.delete(at, text.offsetByCodePoints(at, 1)); break;
                case KeyEvent.KEYCODE_DPAD_LEFT: if (at > 0) at = text.offsetByCodePoints(at, -1); break;
                case KeyEvent.KEYCODE_DPAD_RIGHT: if (at < text.length()) at = text.offsetByCodePoints(at, 1); break;
                default: if (!e.isCtrlPressed() && e.getUnicodeChar() > 0) out(new String(Character.toChars(e.getUnicodeChar())));
            }
            note((e.isCtrlPressed() ? "Ctrl " : e.isShiftPressed() ? "Shift " : "") + KeyEvent.keyCodeToString(e.getKeyCode()));
        }
        public void clear() { text.setLength(at = 0); }
        @Override public String toString() { return text.substring(0, at) + "|" + text.substring(at); }
    }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView t = new TextView(this) {
            @Override public boolean onCheckIsTextEditor() { return true; }
            @Override public InputConnection onCreateInputConnection(EditorInfo e) { e.inputType = 0; e.imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN; return new Shell(this); }
        };
        t.setFitsSystemWindows(true);
        t.setFocusableInTouchMode(true);
        t.setTextSize(20);
        t.setOnClickListener(v -> getSystemService(InputMethodManager.class).showSoftInput(v, 0));
        setContentView(t);
        t.requestFocus();
    }
}
