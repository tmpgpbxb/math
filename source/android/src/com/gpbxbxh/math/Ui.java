package com.gpbxbxh.math;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * UI helpers — Duolingo-inspired theme (v3.0):
 * bright green primary, chunky 3D buttons, rounded cards, rounded typeface, playful accents.
 */
public final class Ui {
    public static final int PRIMARY = 0xFF58CC02;
    public static final int PRIMARY_DARK = 0xFF3F8F00;
    public static final int ON_PRIMARY = 0xFFFFFFFF;
    public static final int PRIMARY_CONTAINER = 0xFFD7FFB8;
    public static final int ON_PRIMARY_CONTAINER = 0xFF2E5A00;
    public static final int SECONDARY_CONTAINER = 0xFFDDF4FF;
    public static final int ON_SECONDARY_CONTAINER = 0xFF0A4A6B;
    public static final int TERTIARY_CONTAINER = 0xFFFFF1C2;
    public static final int ON_TERTIARY_CONTAINER = 0xFF6B4E00;
    public static final int SURFACE = 0xFFFFFFFF;
    public static final int SURFACE_CONTAINER = 0xFFF7F7F7;
    public static final int SURFACE_CONTAINER_HIGH = 0xFFEFEFEF;
    public static final int ON_SURFACE = 0xFF3C3C3C;
    public static final int ON_SURFACE_VARIANT = 0xFF777777;
    public static final int OUTLINE = 0xFFAFAFAF;
    public static final int OUTLINE_VARIANT = 0xFFE5E5E5;
    public static final int ERROR = 0xFFFF4B4B;
    public static final int ERROR_CONTAINER = 0xFFFFDFE0;
    public static final int SUCCESS = 0xFF3F8F00;
    public static final int SUCCESS_CONTAINER = 0xFFD7FFB8;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int BLUE = 0xFF1CB0F6;
    public static final int BLUE_T = 0xFF0A4A6B;
    public static final int GREEN_T = 0xFF2E5A00;
    public static final int YELLOW_T = 0xFF6B4E00;
    public static final int YELLOW = 0xFFFFC800;
    public static final int PURPLE = 0xFFCE82FF;
    public static final int ORANGE = 0xFFFF9600;
    public static final int RED = 0xFFFF4B4B;

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable round(int fill, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundStroke(int fill, int stroke, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(dp(c, 2), stroke);
        return d;
    }

    public static StateListDrawable pill(int fill, int fillPressed, int radiusDp, Context c) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, round(fillPressed, radiusDp, c));
        s.addState(new int[]{android.R.attr.state_focused}, round(fillPressed, radiusDp, c));
        s.addState(new int[]{}, round(fill, radiusDp, c));
        return s;
    }

    private static int darken(int color, float factor) {
        int r = (int) (Color.red(color) * factor);
        int g = (int) (Color.green(color) * factor);
        int b = (int) (Color.blue(color) * factor);
        return Color.rgb(Math.max(0, Math.min(255, r)), Math.max(0, Math.min(255, g)), Math.max(0, Math.min(255, b)));
    }

    /** Chunky "3D" button: face on a darker bottom lip (Duolingo-style). */
    private static Drawable btnBg(int fill, boolean pressed, Context c) {
        int dark = darken(fill, 0.74f);
        GradientDrawable shadow = round(dark, 16, c);
        GradientDrawable face = round(pressed ? dark : fill, 16, c);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{shadow, face});
        ld.setLayerInset(1, 0, pressed ? dp(c, 3) : 0, 0, pressed ? dp(c, 1) : dp(c, 4));
        return ld;
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        try {
            t.setTypeface(Typeface.create("sans-serif-rounded", bold ? Typeface.BOLD : Typeface.NORMAL));
        } catch (Exception e) {
            if (bold) t.setTypeface(t.getTypeface(), Typeface.BOLD);
        }
        return t;
    }

    public static TextView button(Context c, CharSequence s, int fill, int fillPressed, int textColor) {
        TextView t = text(c, s, 15, textColor, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 10), dp(c, 18), dp(c, 14));
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{android.R.attr.state_pressed}, btnBg(fill, true, c));
        st.addState(new int[]{}, btnBg(fill, false, c));
        t.setBackgroundDrawable(st);
        t.setClickable(true);
        return t;
    }

    public static LinearLayout card(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackgroundDrawable(roundStroke(WHITE, OUTLINE_VARIANT, 18, c));
        v.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        return v;
    }

    public static LinearLayout row(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return v;
    }

    public static int color(int hex) {
        return Color.rgb(Color.red(hex), Color.green(hex), Color.blue(hex));
    }
}
