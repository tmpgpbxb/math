package com.gpbxbxh.math;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small UI helpers: M3-ish colours and shapes, all API 14 safe. */
public final class Ui {
    public static final int PRIMARY = 0xFF005FB8;
    public static final int ON_PRIMARY = 0xFFFFFFFF;
    public static final int PRIMARY_CONTAINER = 0xFFD8E2FF;
    public static final int ON_PRIMARY_CONTAINER = 0xFF001B3B;
    public static final int SECONDARY_CONTAINER = 0xFFD8E2F7;
    public static final int ON_SECONDARY_CONTAINER = 0xFF111C2C;
    public static final int TERTIARY_CONTAINER = 0xFFF3DAFF;
    public static final int ON_TERTIARY_CONTAINER = 0xFF251431;
    public static final int SURFACE = 0xFFFAFBFF;
    public static final int SURFACE_CONTAINER = 0xFFEDF1F9;
    public static final int SURFACE_CONTAINER_HIGH = 0xFFE7EBF4;
    public static final int ON_SURFACE = 0xFF1A1C20;
    public static final int ON_SURFACE_VARIANT = 0xFF43474E;
    public static final int OUTLINE = 0xFF73777F;
    public static final int OUTLINE_VARIANT = 0xFFC3C7CF;
    public static final int ERROR = 0xFFBA1A1A;
    public static final int ERROR_CONTAINER = 0xFFFFDAD6;
    public static final int SUCCESS = 0xFF2E7D32;
    public static final int SUCCESS_CONTAINER = 0xFFD7F5D9;
    public static final int WHITE = 0xFFFFFFFF;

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
        d.setStroke(dp(c, 1), stroke);
        return d;
    }

    public static StateListDrawable pill(int fill, int fillPressed, int radiusDp, Context c) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, round(fillPressed, radiusDp, c));
        s.addState(new int[]{android.R.attr.state_focused}, round(fillPressed, radiusDp, c));
        s.addState(new int[]{}, round(fill, radiusDp, c));
        return s;
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(t.getTypeface(), Typeface.BOLD);
        return t;
    }

    public static TextView button(Context c, CharSequence s, int fill, int fillPressed, int textColor) {
        TextView t = text(c, s, 14, textColor, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        t.setBackgroundDrawable(pill(fill, fillPressed, 24, c));
        t.setClickable(true);
        return t;
    }

    public static LinearLayout card(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackgroundDrawable(roundStroke(WHITE, OUTLINE_VARIANT, 16, c));
        v.setElevation(dp(c, 2));
        int p = dp(c, 16);
        v.setPadding(p, p, p, p);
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
