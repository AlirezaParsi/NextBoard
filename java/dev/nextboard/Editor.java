package dev.nextboard;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.text.LineBreaker;
import android.inputmethodservice.InputMethodService;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Layout;
import android.text.Selection;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.textclassifier.TextClassifier;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** A text above the keyboard, and the keyboard types into it instead of the app: one clip, or the word to search clips or symbols by or to see in other letters, with what was
 *  found below it. A long clip comes in parts: laying out a whole book, or a message made of thousands of odd characters, would hold up the keyboard. */
final class Editor {
    private static final int PART = 3000;
    /** Height of the line to type in, in dp. */
    private static final int LINE = 46;

    private final Deck deck;
    private final InputMethodService ime;
    private final List<String> parts = new ArrayList<>();
    private int at;
    private long id;
    /** The page whose things are searched, -1 while a clip is edited. */
    private int searched = -1, back;
    private String before;
    private boolean open;
    private PopupWindow window;
    private Field field;
    private TextView where, save;
    private View nav;

    Editor(Deck d) { deck = d; ime = d.ime; }

    void open(long clip, String text) {
        close();
        id = clip;
        before = text;
        parts.clear();
        parts.addAll(split(text));
        at = 0;
        open = true;
        attach();
    }
    /** [back]: the page to go to when nothing was chosen. */
    void search(int page, int back) {
        close();
        searched = page;
        this.back = back;
        // what is selected in the app is there already, and the chosen style takes its place
        InputConnection to = page == Deck.FONTS ? deck.keys.app() : null;
        CharSequence s = to == null ? null : to.getSelectedText(0);
        parts.add(s == null || s.length() > PART ? "" : s.toString());
        at = 0;
        open = true;
        attach();
    }
    boolean searches(int page) { return open && searched == page; }
    /** One of the found was tapped: it goes to the app. */
    void found() { if (searched >= 0) close(); }
    private void close() { detach(); open = false; searched = -1; parts.clear(); before = null; }

    /** Never through the middle of a character, and at the end of a line or a word where there is one. */
    static List<String> split(String s) {
        List<String> all = new ArrayList<>();
        for (int from = 0; from < s.length() || all.isEmpty(); ) {
            int end = Math.min(s.length(), from + PART);
            if (end < s.length()) {
                int half = from + PART / 2, line = end - 1, word = end - 1;
                while (line >= half && s.charAt(line) != '\n') line--;
                while (word >= half && s.charAt(word) != ' ') word--;
                if (line >= half) end = line + 1;
                else if (word >= half) end = word + 1;
                else { // nothing to break a line at is the hardest to lay out
                    end = from + PART / 3;
                    while (end > from + PART / 6 && joined(s, end)) end--;
                }
                if (Character.isLowSurrogate(s.charAt(end)) && end > from + 1) end--;
            }
            all.add(s.substring(from, end));
            from = end;
        }
        return all;
    }
    private static boolean joined(String s, int i) {
        int t = Character.getType(s.codePointAt(i));
        return Character.isLowSurrogate(s.charAt(i)) || s.charAt(i - 1) == '\u200d' || t == Character.NON_SPACING_MARK || t == Character.ENCLOSING_MARK || t == Character.COMBINING_SPACING_MARK || t == Character.FORMAT;
    }

    // ---- what is seen

    /** The keyboard is there (again): show the text above it. */
    void attach() {
        if (!open || window != null || deck.getWindowToken() == null) return;
        LinearLayout all = new LinearLayout(deck.getContext());
        all.setOrientation(LinearLayout.VERTICAL);
        all.setBackgroundColor(deck.base);
        LinearLayout top = new LinearLayout(deck.getContext());
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(deck.dp(6), 0, deck.dp(6), 0);
        field = new Field(deck.getContext());
        if (searched >= 0) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, deck.dp(36), 1);
            p.setMarginStart(deck.dp(2));
            top.addView(field, p);
            TextView x = button(Sign.CLOSE, 0, deck.dim, this::cancel);
            x.setContentDescription(Deck.say("Close", "بستن"));
            top.addView(x);
            all.addView(top, new LinearLayout.LayoutParams(-1, deck.dp(LINE)));
            all.addView(searched == 0 ? deck.clips.results() : searched == Deck.FONTS ? deck.styles.results() : deck.symbols.results(), new LinearLayout.LayoutParams(-1, 0, 1));
        } else {
            top.addView(button(Deck.say("Cancel", "انصراف"), 0, deck.dim, this::cancel));
            LinearLayout n = new LinearLayout(deck.getContext());
            n.setGravity(Gravity.CENTER);
            n.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            n.addView(button("‹", 0, deck.text, () -> go(at - 1)));
            n.addView(where = deck.label("", 13, deck.dim));
            n.addView(button("›", 0, deck.text, () -> go(at + 1)));
            top.addView(nav = n, new LinearLayout.LayoutParams(0, -1, 1));
            top.addView(save = button(Deck.say("Save", "ذخیره"), deck.accent, deck.onAccent, this::save));
            all.addView(top, new LinearLayout.LayoutParams(-1, deck.dp(48)));
            all.addView(field, new LinearLayout.LayoutParams(-1, 0, 1));
        }
        View line = new View(deck.getContext());
        line.setBackgroundColor(deck.key);
        all.addView(line, new LinearLayout.LayoutParams(-1, deck.dp(1)));
        window = new PopupWindow(all, 1, 1, false);
        window.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        window.setAnimationStyle(0);
        load(0);
        place(deck.place());
        connect();
        deck.changed();
    }
    void detach() {
        if (window == null) return;
        parts.set(at, field.getText().toString());
        disconnect();
        window.dismiss();
        window = null;
        field = null;
        if (searched >= 0) open = false; // a search is over when the keyboard goes away
        deck.changed();
    }

    private Rect last;
    /** Stay right above the keyboard, whatever height that has now. */
    void place(Rect keyboard) {
        if (window == null || keyboard == null) return;
        WindowInsets w = deck.getRootWindowInsets();
        int free = keyboard.top - (w == null ? 0 : w.getInsets(WindowInsets.Type.statusBars() | WindowInsets.Type.displayCutout()).top);
        Rect r = new Rect(keyboard.left, keyboard.top - Math.min(free, deck.dp(searched < 0 ? 260 : LINE + 1 + (searched == 0 ? 62 : 48))), keyboard.right, keyboard.top);
        if (window.isShowing() && r.equals(last)) return;
        last = r;
        if (window.isShowing()) { window.update(r.left, r.top, r.width(), r.height()); return; }
        window.setWidth(r.width());
        window.setHeight(r.height());
        window.showAtLocation(deck, Gravity.TOP | Gravity.LEFT, r.left, r.top);
        field.requestFocus();
        Selection.setSelection(field.getText(), parts.size() == 1 ? field.length() : 0); // to add to a short one, to read a long one
    }

    private TextView button(String s, int fill, int color, Runnable go) {
        TextView t = deck.label(s, s.length() == 1 ? 22 : 14, color);
        t.setPadding(deck.dp(16), 0, deck.dp(16), 0);
        t.setBackground(deck.face(fill, 16));
        t.setOnClickListener(v -> { Deck.tick(v); go.run(); });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, deck.dp(34));
        t.setLayoutParams(p);
        return t;
    }

    private void go(int n) {
        if (n < 0 || n >= parts.size()) return;
        parts.set(at, field.getText().toString());
        at = n;
        load(0);
        told();
    }
    private boolean loading;
    private void load(int cursor) {
        loading = true;
        field.setText(parts.get(at));
        Selection.setSelection(field.getText(), Math.min(cursor, field.length()));
        loading = false;
        if (searched >= 0) { look(); return; }
        nav.setVisibility(parts.size() > 1 ? View.VISIBLE : View.INVISIBLE);
        where.setText(String.format(java.util.Locale.getDefault(), "%d / %d", at + 1, parts.size()));
    }

    boolean shown() { return window != null; }
    /** From a search, or a clip without changes, to the page before. With changes the keyboard closes, and they are there again with it. */
    boolean back() {
        parts.set(at, field.getText().toString());
        if (searched < 0 && !String.join("", parts).equals(before)) return false;
        cancel();
        return true;
    }
    private void cancel() { int to = searched < 0 ? 0 : back; close(); deck.show(to); }
    private void look() {
        String q = field.getText().toString().trim();
        if (searched == 0) deck.clips.find(q); else if (searched == Deck.FONTS) deck.styles.find(q); else deck.symbols.find(q);
    }
    private void save() {
        parts.set(at, field.getText().toString());
        String now = String.join("", parts);
        if (now.trim().isEmpty()) return; // to have it gone there is Delete
        if (!now.equals(before)) deck.clips.update(id, now);
        cancel();
    }

    /** The text itself. Only what it needs: no spelling marks, no looking for addresses in it, and the simple way to break lines. */
    @SuppressLint("ViewConstructor")
    private final class Field extends EditText {
        Field(Context c) {
            super(c);
            setBackground(null);
            setTextColor(deck.text);
            setTextSize(16);
            setPadding(deck.dp(16), deck.dp(4), deck.dp(16), deck.dp(8));
            setGravity(Gravity.TOP | Gravity.START);
            setTextDirection(TEXT_DIRECTION_FIRST_STRONG);
            setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            setImeOptions(EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_ENTER_ACTION);
            setShowSoftInputOnFocus(false);
            setBreakStrategy(LineBreaker.BREAK_STRATEGY_SIMPLE);
            setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
            setTextClassifier(TextClassifier.NO_OP);
            setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            setVerticalScrollBarEnabled(true);
            if (searched >= 0) {
                setInputType(InputType.TYPE_CLASS_TEXT | (searched == Deck.FONTS ? InputType.TYPE_TEXT_FLAG_CAP_SENTENCES : 0));
                setImeOptions((searched == Deck.FONTS ? EditorInfo.IME_ACTION_NONE : EditorInfo.IME_ACTION_SEARCH) | EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
                setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                setPadding(deck.dp(14), 0, deck.dp(14), 0);
                GradientDrawable d = new GradientDrawable();
                d.setColor(deck.key);
                d.setCornerRadius(deck.dp(18));
                setBackground(d);
                setHint(searched == 0 ? Deck.say("Search clips", "جستجوی کلیپ‌ها") : searched == Deck.FONTS ? Deck.say("Type, then tap a style", "بنویسید و یک مدل را بزنید") : Deck.say("Search symbols", "جستجوی نمادها"));
                setHintTextColor(deck.dim);
                setOnEditorActionListener((v, what, e) -> true); // it searches with every letter
            }
            setFilters(new InputFilter[] { this::fits });
            addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable s) { told(); if (searched >= 0) { if (!loading) look(); } else save.setAlpha(parts.size() == 1 && s.toString().trim().isEmpty() ? 0.4f : 1); }
            });
        }
        /** Something long is pasted into this part: more parts instead. */
        private CharSequence fits(CharSequence s, int from, int to, android.text.Spanned d, int a, int b) {
            if (loading || d.length() - (b - a) + to - from <= 2 * PART) return null;
            String head = d.subSequence(0, a).toString() + s.subSequence(from, to), all = head + d.subSequence(b, d.length());
            post(() -> {
                if (field != this) return;
                List<String> more = split(all);
                parts.remove(at);
                parts.addAll(at, more);
                int left = head.length();
                while (left > parts.get(at).length()) left -= parts.get(at++).length();
                load(left);
                told();
            });
            return d.subSequence(a, b);
        }
        @Override public boolean isSuggestionsEnabled() { return false; }
        @Override protected void onSelectionChanged(int a, int b) { super.onSelectionChanged(a, b); told(); }
    }

    // ---- the keyboard types into it

    private InputConnection mine, app;
    private EditorInfo appInfo;

    private void connect() {
        try {
            deck.keys.release();
            EditorInfo e = new EditorInfo();
            InputConnection to = field.onCreateInputConnection(e);
            Field f = field;
            // the keyboard may ask from any thread, a view answers on one only, and gets no keys while its window has no focus
            mine = (InputConnection) Proxy.newProxyInstance(Editor.class.getClassLoader(), new Class<?>[] { InputConnection.class }, (me, m, a) -> {
                switch (m.getName()) {
                    case "equals": return me == a[0];
                    case "hashCode": return System.identityHashCode(me);
                    case "toString": return Start.TAG;
                }
                FutureTask<Object> t = new FutureTask<>(() -> {
                    if (m.getName().equals("sendKeyEvent")) return key(f, (KeyEvent) a[0]);
                    try { return m.invoke(to, a); } catch (InvocationTargetException x) { throw (Exception) x.getCause(); }
                });
                if (Looper.myLooper() == Looper.getMainLooper()) t.run(); else f.post(t);
                try { return t.get(2, TimeUnit.SECONDS); } catch (Exception x) {
                    Log.w(Start.TAG, m.getName(), x);
                    return m.getReturnType() == boolean.class ? (Object) false : m.getReturnType() == int.class ? (Object) 0 : null;
                }
            });
            info = e;
            take();
        } catch (Throwable x) { Log.e(Start.TAG, "editor", x); }
    }
    private EditorInfo info;
    private static boolean key(View f, KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.isCtrlPressed() && !KeyEvent.isModifierKey(e.getKeyCode()) && f.dispatchKeyShortcutEvent(e)) return true;
        return f.dispatchKeyEvent(e);
    }
    // shortcut: looks every 300 ms whether the app started its own typing anew; ask the keyboard's own onStartInput when that is not enough
    private final Runnable take = this::take;
    private void take() {
        if (mine == null) return;
        try {
            InputConnection now = Keys.unwrap(Keys.started(ime));
            if (now != mine) {
                app = now;
                appInfo = ime.getCurrentInputEditorInfo();
                info.packageName = appInfo == null ? ime.getPackageName() : appInfo.packageName;
                info.initialSelStart = a = field.getSelectionStart();
                info.initialSelEnd = b = field.getSelectionEnd();
                info.initialCapsMode = mine.getCursorCapsMode(info.inputType);
                Keys.start(ime, mine, info, false);
            }
        } catch (Throwable x) { Log.e(Start.TAG, "editor", x); }
        if (searched == Deck.FONTS && deck.styles.changed()) look(); // the globe key was tapped
        deck.removeCallbacks(take);
        deck.postDelayed(take, 300);
    }
    private void disconnect() {
        InputConnection was = mine;
        mine = null;
        deck.removeCallbacks(take);
        try {
            deck.keys.release();
            if (was != null && Keys.unwrap(Keys.started(ime)) == was) Keys.start(ime, app, appInfo, false);
        } catch (Throwable x) { Log.e(Start.TAG, "editor", x); }
        app = null;
        appInfo = null;
    }

    private int a, b;
    private boolean telling;
    /** The keyboard has to know where the cursor is, and which word it is still building. */
    private void told() {
        if (telling || mine == null) return;
        telling = true;
        deck.post(() -> {
            telling = false;
            if (mine == null || field == null) return;
            Editable t = field.getText();
            int c = field.getSelectionStart(), d = field.getSelectionEnd();
            ime.onUpdateSelection(a, b, c, d, BaseInputConnection.getComposingSpanStart(t), BaseInputConnection.getComposingSpanEnd(t));
            a = c;
            b = d;
        });
    }
}
