package dev.nextboard;

import android.inputmethodservice.InputMethodService;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.inputmethod.TextAttribute;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Computer keys, the edit page, and Ctrl, Alt, Shift and Win that also count for the keyboard's own letters. */
final class Keys {
    static final int CTRL = KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON, ALT = KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON,
        SHIFT = KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON, WIN = KeyEvent.META_META_ON | KeyEvent.META_META_LEFT_ON;
    static final int[] MODIFIERS = { CTRL, ALT, SHIFT, WIN };
    static String name(int m) { return m == CTRL ? "Ctrl" : m == ALT ? "Alt" : m == SHIFT ? "Shift" : "Win"; }

    private final Deck deck;
    private final InputMethodService ime;
    /** Good for one key, and those that stay until they are tapped again. */
    private int once, stay;
    /** The edit page: moving selects. */
    private boolean selecting;
    /** The keyboard may send the text of a key twice; until then what it says about the last one is dropped. */
    private long quiet;

    Keys(Deck d) { deck = d; ime = d.ime; }

    int meta() { return once | stay; }

    // ---- Ctrl and the like

    private void press(int m) {
        if ((stay & m) != 0) stay &= ~m;
        else if ((once & m) != 0) { once &= ~m; stay |= m; }
        else once |= m;
        changed();
    }
    void drop(int m) { once &= ~m; stay &= ~m; changed(); }
    void release() { if (meta() != 0) { once = stay = 0; changed(); } }
    private void used() { if (once != 0) { once = 0; changed(); } }

    private void changed() {
        deck.refreshBar();
        for (TextView t : lit) if (t != null) light(t);
        deck.removeCallbacks(watch);
        catchLetters();
    }
    // shortcut: looks every 300 ms while a modifier is on; ask the keyboard's own onStartInput when that is not enough
    private final Runnable watch = this::catchLetters;

    /** Put ourselves between the keyboard and the app while a modifier is on, and step out after it. */
    private void catchLetters() {
        try {
            InputConnection now = started(ime);
            if (meta() != 0) {
                if (now != null && !(now instanceof Between)) {
                    now.finishComposingText();
                    to(ime, new Between(now));
                    anew();
                }
                deck.postDelayed(watch, 300);
            } else if (now instanceof Between) {
                to(ime, ((Between) now).real);
                deck.postDelayed(this::anew, 60);
            }
        } catch (Throwable e) { Log.e(Start.TAG, "letters", e); }
    }
    /** The keyboard forgets the word it was in the middle of: the app never got the letters we took. */
    private void anew() {
        EditorInfo e = ime.getCurrentInputEditorInfo();
        if (e == null || !ime.isInputViewShown()) return;
        ime.onStartInput(e, true);
        ime.onStartInputView(e, true);
    }

    /** Letters and the key in their place on a computer, from Android's own layouts for those: Persian, what Arabic adds, Russian with Ukrainian and Belarusian, Hebrew, Greek, Georgian, Thai, Korean.
     *  shortcut: one key for each letter, so Bulgarian and Serbian, which have the Russian ones in other places, get the Russian places; look at the layout's language when somebody asks. */
    private static final String OTHER = "ضصثقفغعهخحجچشسیبلاتنمکگظطزرذدپو" +
        "يكئءؤىة" +
        "ёйцукенгшщзхъфывапролджэячсмитьбюїієў" +
        "קראטוןםפשדגכעיחלךףזסבהנמצתץ" +
        "ςερτυθιοπασδφγηξκλζχψωβνμ" +
        "ქწერტყუიოპასდფგჰჯკლზხცვბნმ" +
        "ๆไำพะรนยบลฟหกดเาสวงฃผปแอทมใฝ" +
        "ㅂㅈㄷㄱㅅㅛㅕㅑㅐㅔㅁㄴㅇㄹㅎㅗㅓㅏㅣㅋㅌㅊㅍㅠㅜㅡ",
        LATIN = "qwertyuiop[]asdfghjkl;'zxcvbnm," +
        "d;zxcnm" +
        "`qwertyuiop[]asdfghjkl;'zxcvbnm,.]s'o" +
        "ertyuiopasdfghjkl;zxcvbnm,." +
        "wertyuiopasdfghjklzxcvbnm" +
        "qwertyuiopasdfghjklzxcvbnm" +
        "qwertiop[]asdfgkl;'\\zxcvm,./" +
        "qwertyuiopasdfghjklzxcvbnm";
    static char onComputer(char c) {
        int n = OTHER.indexOf(Character.toLowerCase(c));
        if (n < 0) return c;
        return Character.isUpperCase(c) ? Character.toUpperCase(LATIN.charAt(n)) : LATIN.charAt(n);
    }

    private final class Between extends InputConnectionWrapper {
        final InputConnection real;
        Between(InputConnection real) { super(real, true); this.real = real; }

        private boolean takes(CharSequence t) {
            if (SystemClock.uptimeMillis() < quiet) return true;
            String s = t == null ? "" : t.toString().trim();
            if (meta() == 0 || s.length() != 1) return false;
            // on a layout with other letters the key in the same place counts, as on a computer
            KeyEvent[] all = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(new char[] { onComputer(s.charAt(0)) });
            if (all == null) return false;
            chord(real, all);
            quiet = SystemClock.uptimeMillis() + 100;
            deck.post(Keys.this::used);
            return true;
        }
        @Override public boolean commitText(CharSequence t, int at) { return takes(t) || real.commitText(t, at); }
        @Override public boolean commitText(CharSequence t, int at, TextAttribute a) { return takes(t) || real.commitText(t, at, a); }
        @Override public boolean setComposingText(CharSequence t, int at) { return takes(t) || real.setComposingText(t, at); }
        @Override public boolean setComposingText(CharSequence t, int at, TextAttribute a) { return takes(t) || real.setComposingText(t, at, a); }
        @Override public boolean sendKeyEvent(KeyEvent e) {
            if (meta() == 0) return real.sendKeyEvent(e);
            boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
            if (down) hold(real, KeyEvent.ACTION_DOWN, meta());
            boolean ok = real.sendKeyEvent(event(e.getAction(), e.getKeyCode(), e.getMetaState() | meta()));
            if (!down) { hold(real, KeyEvent.ACTION_UP, meta()); deck.post(Keys.this::used); }
            return ok;
        }
    }

    // ---- who the keyboard types to

    static InputConnection started(InputMethodService ime) throws ReflectiveOperationException { return (InputConnection) Reflect.get(InputMethodService.class, "mStartedInputConnection", ime); }
    private static void to(InputMethodService ime, InputConnection c) throws ReflectiveOperationException { Reflect.field(InputMethodService.class, "mStartedInputConnection").set(ime, c); }
    static InputConnection unwrap(InputConnection c) { return c instanceof Between ? ((Between) c).real : c; }
    /** From now on it is this field, and the keyboard hears so. [same]: only what is known of it changed; if not, the one before ends first, else the keyboard keeps its shift. */
    static void start(InputMethodService ime, InputConnection c, EditorInfo e, boolean same) throws ReflectiveOperationException {
        if (!same) {
            if (ime.isInputViewShown()) ime.onFinishInputView(false);
            ime.onFinishInput();
        }
        to(ime, c);
        Reflect.field(InputMethodService.class, "mInputEditorInfo").set(ime, e);
        if (e == null) return;
        ime.onStartInput(e, same);
        if (ime.isInputViewShown()) ime.onStartInputView(e, same);
    }

    // ---- sending

    /** To the app, past ourselves. */
    InputConnection app() { return unwrap(ime.getCurrentInputConnection()); }
    static KeyEvent event(int action, int code, int meta) {
        long t = SystemClock.uptimeMillis();
        return new KeyEvent(t, t, action, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE);
    }
    private void send(int code, int meta) {
        InputConnection c = app();
        if (c == null) return;
        c.finishComposingText();
        hold(c, KeyEvent.ACTION_DOWN, meta);
        c.sendKeyEvent(event(KeyEvent.ACTION_DOWN, code, meta));
        c.sendKeyEvent(event(KeyEvent.ACTION_UP, code, meta));
        hold(c, KeyEvent.ACTION_UP, meta);
    }
    /** The modifiers as keys of their own: Android's text fields select only while the Shift key itself is down. */
    private static void hold(InputConnection c, int action, int meta) {
        int[] codes = { KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_META_LEFT };
        for (int i = 0; i < codes.length; i++) if ((meta & MODIFIERS[i]) != 0) c.sendKeyEvent(event(action, codes[i], action == KeyEvent.ACTION_DOWN ? meta : 0));
    }
    /** A character's own key, with the modifiers that are on. */
    private void chord(InputConnection c, KeyEvent[] all) {
        hold(c, KeyEvent.ACTION_DOWN, meta());
        for (KeyEvent e : all) if (!KeyEvent.isModifierKey(e.getKeyCode())) c.sendKeyEvent(event(e.getAction(), e.getKeyCode(), e.getMetaState() | meta()));
        hold(c, KeyEvent.ACTION_UP, meta());
    }
    void erase() { send(KeyEvent.KEYCODE_DEL, 0); }
    void type(String s) {
        InputConnection c = app();
        if (c == null) return;
        KeyEvent[] all = meta() == 0 ? null : KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(s.toCharArray());
        if (all == null) c.commitText(s, 1);
        else chord(c, all);
        used();
    }
    void action(int id) {
        InputConnection c = app();
        if (c == null) return;
        if (id == android.R.id.paste && Terminal.is(ime.getCurrentInputEditorInfo())) Terminal.paste(c); else c.performContextMenuAction(id);
    }

    // ---- pages

    private final TextView[] lit = new TextView[MODIFIERS.length + 1];

    View keysPage() {
        LinearLayout p = page();
        row(p, k("Esc", KeyEvent.KEYCODE_ESCAPE), k("Tab", KeyEvent.KEYCODE_TAB), k("Enter", KeyEvent.KEYCODE_ENTER), k("Ins", KeyEvent.KEYCODE_INSERT),
            k("Del", KeyEvent.KEYCODE_FORWARD_DEL), k("Home", KeyEvent.KEYCODE_MOVE_HOME), k("End", KeyEvent.KEYCODE_MOVE_END));
        row(p, mod(0), mod(1), mod(2), mod(3), k("PgUp", KeyEvent.KEYCODE_PAGE_UP), k("↑", KeyEvent.KEYCODE_DPAD_UP), k("PgDn", KeyEvent.KEYCODE_PAGE_DOWN));
        row(p, c("/"), c("-"), c("|"), c("~"), k("←", KeyEvent.KEYCODE_DPAD_LEFT), k("↓", KeyEvent.KEYCODE_DPAD_DOWN), k("→", KeyEvent.KEYCODE_DPAD_RIGHT));
        for (int from = 1; from < 12; from += 6) {
            View[] f = new View[6];
            for (int i = 0; i < 6; i++) f[i] = k("F" + (from + i), KeyEvent.KEYCODE_F1 + from + i - 1);
            row(p, f);
        }
        return p;
    }

    View editPage() {
        selecting = false;
        LinearLayout p = page();
        row(p, e("Select all", "انتخاب همه", () -> action(android.R.id.selectAll)), e("Cut", "برش", () -> { action(android.R.id.cut); select(false); }),
            e("Copy", "کپی", () -> { action(android.R.id.copy); select(false); }), e("Paste", "چسباندن", () -> { action(android.R.id.paste); select(false); }));
        row(p, m("Word ←", "کلمه ←", KeyEvent.KEYCODE_DPAD_LEFT, CTRL), m("↑", "↑", KeyEvent.KEYCODE_DPAD_UP, 0), m("Word →", "کلمه →", KeyEvent.KEYCODE_DPAD_RIGHT, CTRL),
            e("Undo", "واگرد", () -> action(android.R.id.undo)));
        TextView s = key(Deck.say("Select", "انتخاب"), deck.special, false, () -> select(!selecting));
        lit[MODIFIERS.length] = s;
        row(p, m("←", "←", KeyEvent.KEYCODE_DPAD_LEFT, 0), s, m("→", "→", KeyEvent.KEYCODE_DPAD_RIGHT, 0), e("Redo", "ازنو", () -> action(android.R.id.redo)));
        TextView erase = key(Sign.BACK, deck.special, true, () -> { send(KeyEvent.KEYCODE_DEL, 0); select(false); });
        erase.setContentDescription(Deck.say("Delete", "پاک کردن"));
        row(p, m("Line start", "اول خط", KeyEvent.KEYCODE_MOVE_HOME, 0), m("↓", "↓", KeyEvent.KEYCODE_DPAD_DOWN, 0), m("Line end", "آخر خط", KeyEvent.KEYCODE_MOVE_END, 0), erase);
        return p;
    }
    private void select(boolean on) { selecting = on; light(lit[MODIFIERS.length]); }

    private LinearLayout page() { LinearLayout p = new LinearLayout(deck.getContext()); p.setOrientation(LinearLayout.VERTICAL); p.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); return p; }
    private void row(LinearLayout page, View... keys) {
        LinearLayout r = new LinearLayout(deck.getContext());
        for (View k : keys) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            p.setMargins(deck.dp(2), deck.dp(2.5f), deck.dp(2), deck.dp(2.5f));
            r.addView(k, p);
        }
        page.addView(r, new LinearLayout.LayoutParams(-1, 0, 1));
    }
    private View k(String s, int code) { return key(s, deck.key, true, () -> { send(code, meta()); used(); }); }
    private View c(String s) { return key(s, deck.key, true, () -> type(s)); }
    private View e(String en, String fa, Runnable r) { return key(Deck.say(en, fa), deck.special, false, r); }
    private View m(String en, String fa, int code, int meta) { return key(Deck.say(en, fa), deck.key, true, () -> send(code, meta | (selecting ? SHIFT : 0))); }
    private View mod(int i) {
        TextView t = lit[i] = key(name(MODIFIERS[i]), deck.special, false, () -> press(MODIFIERS[i]));
        light(t);
        return t;
    }
    /** A modifier that stays has a line under its name. */
    private void light(TextView t) {
        if (t == null) return;
        int i = 0;
        while (lit[i] != t) i++;
        boolean select = i == MODIFIERS.length, on = select ? selecting : (meta() & MODIFIERS[i]) != 0;
        t.setBackground(deck.face(on ? deck.accent : deck.special, 8));
        t.setTextColor(on ? deck.onAccent : deck.text);
        t.setPaintFlags(!select && (stay & MODIFIERS[i]) != 0 ? t.getPaintFlags() | 8 : t.getPaintFlags() & ~8);
        t.setSelected(on);
    }

    TextView key(String s, int fill, boolean repeats, Runnable go) {
        TextView t = deck.label(s, s.length() == 1 ? 20 : 14, deck.text);
        t.setBackground(deck.face(fill, 8));
        t.setOnClickListener(v -> go.run()); // for TalkBack; a finger goes the way below
        Runnable again = new Runnable() { @Override public void run() { if (t.isPressed() && t.isShown()) { go.run(); t.postDelayed(this, 50); } } };
        t.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: v.setPressed(true); Deck.tick(v); go.run(); if (repeats) v.postDelayed(again, 400); break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: v.setPressed(false); v.removeCallbacks(again);
            }
            return true;
        });
        return t;
    }
}
