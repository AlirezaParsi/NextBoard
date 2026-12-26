package dev.nextboard;

import android.graphics.Rect;

/** One thing the page Scan found. [at]: its place in the picture or on the screen, null for a code. */
final class Found {
    final String text;
    final Rect at;
    final boolean code;
    Found(String t, Rect r, boolean c) { text = t; at = r; code = c; }
}
