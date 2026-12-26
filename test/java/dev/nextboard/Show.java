package dev.nextboard;

import android.app.Activity;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Something to read: two codes and text in a picture, and an app's own words, also Persian, with a password that must stay out. */
public class Show extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setFitsSystemWindows(true);
        TextView t = new TextView(this);
        t.setText("شماره‌ی سفارش: ۴۵۱۲");
        t.setTextSize(20);
        EditText p = new EditText(this);
        p.setInputType(129);
        p.setText("hunter2");
        ImageView v = new ImageView(this);
        v.setImageBitmap(Reads.picture(this));
        l.addView(t);
        l.addView(p);
        l.addView(v, new LinearLayout.LayoutParams(-1, -2));
        setContentView(l);
    }
}
