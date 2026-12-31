package io.github.nemesis720.latch;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Colours and a few view helpers. */
final class Ui {
    static final int BG = 0xFF0D1417, CARD = 0xFF182226, TEXT = 0xFFE4EAE6, DIM = 0xFF9AA8A6, ACCENT = 0xFFB8C77A, WARN = 0xFFE8B27A;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static Drawable box(Context c, int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    static Drawable tappable(Context c, int color, float radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), box(c, color, radius), null);
    }

    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        return t;
    }

    static TextView button(Context c, String s, boolean strong) {
        TextView t = text(c, s, 16, strong ? BG : ACCENT);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 48));
        t.setPadding(dp(c, 24), dp(c, 10), dp(c, 24), dp(c, 10));
        t.setBackground(tappable(c, strong ? ACCENT : 0xFF223036, 24));
        return t;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams wide(Context c, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(c, top);
        return p;
    }
}
