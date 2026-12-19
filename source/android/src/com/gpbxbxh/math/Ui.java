package com.gpbxbxh.math;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Material 3 theme + small UI helpers (v3.1).
 *
 * Color roles follow a green-seeded M3 tonal scheme: primary #386A20, primaryContainer #B8F397,
 * secondaryContainer #D9E7CB, tertiaryContainer #BBEBEC, surface #F9FAF5, surfaceContainer
 * #EDEEE9, outlineVariant #C3C8BB ... Gamification (learning path, streak/XP, G mascot) stays,
 * but components follow M3: pill buttons with ripple, 16dp cards with 1dp outline, 24dp
 * Material icons (vector drawables, never emoji), 48dp touch targets, M3 navigation bar.
 */
public final class Ui {
    // M3 color roles (green seed)
    public static final int PRIMARY = 0xFF386A20;
    public static final int ON_PRIMARY = 0xFFFFFFFF;
    public static final int PRIMARY_CONTAINER = 0xFFB8F397;
    public static final int ON_PRIMARY_CONTAINER = 0xFF042100;
    public static final int SECONDARY = 0xFF55624C;
    public static final int ON_SECONDARY = 0xFFFFFFFF;
    public static final int SECONDARY_CONTAINER = 0xFFD9E7CB;
    public static final int ON_SECONDARY_CONTAINER = 0xFF131F0D;
    public static final int TERTIARY = 0xFF386667;
    public static final int ON_TERTIARY = 0xFFFFFFFF;
    public static final int TERTIARY_CONTAINER = 0xFFBBEBEC;
    public static final int ON_TERTIARY_CONTAINER = 0xFF002020;
    public static final int SURFACE = 0xFFF9FAF5;
    public static final int SURFACE_CONTAINER_LOWEST = 0xFFFFFFFF;
    public static final int SURFACE_CONTAINER_LOW = 0xFFF3F4EF;
    public static final int SURFACE_CONTAINER = 0xFFEDEEE9;
    public static final int SURFACE_CONTAINER_HIGH = 0xFFE7E8E3;
    public static final int SURFACE_CONTAINER_HIGHEST = 0xFFE2E3DE;
    public static final int SURFACE_VARIANT = 0xFFE2E3DE;
    public static final int ON_SURFACE = 0xFF1A1C18;
    public static final int ON_SURFACE_VARIANT = 0xFF43483E;
    public static final int OUTLINE = 0xFF74796D;
    public static final int OUTLINE_VARIANT = 0xFFC3C8BB;
    public static final int ERROR = 0xFFBA1A1A;
    public static final int ON_ERROR = 0xFFFFFFFF;
    public static final int ERROR_CONTAINER = 0xFFFFDAD6;
    public static final int ON_ERROR_CONTAINER = 0xFF410002;
    public static final int SUCCESS = 0xFF386A20;
    public static final int SUCCESS_CONTAINER = 0xFFB8F397;
    public static final int WHITE = 0xFFFFFFFF;
    // accent / compatibility aliases
    public static final int PRIMARY_DARK = 0xFF2E5A00;
    public static final int GREEN_DARK = 0xFF2E5A00;
    public static final int GREEN_T = 0xFF042100;
    public static final int BLUE = 0xFF00658F;
    public static final int BLUE_T = 0xFF004E6E;
    public static final int BLUE_L = 0xFFD9E7CB;
    public static final int YELLOW = 0xFF7D5700;
    public static final int YELLOW_T = 0xFF5C4000;
    public static final int YELLOW_L = 0xFFBBEBEC;
    public static final int PURPLE = 0xFF6B5778;
    public static final int ORANGE = 0xFF8B5000;
    public static final int RED = 0xFFBA1A1A;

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
        d.setStroke(Math.max(1, dp(c, 1)), stroke);
        return d;
    }

    public static StateListDrawable pill(int fill, int fillPressed, int radiusDp, Context c) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, round(fillPressed, radiusDp, c));
        s.addState(new int[]{android.R.attr.state_focused}, round(fillPressed, radiusDp, c));
        s.addState(new int[]{}, round(fill, radiusDp, c));
        return s;
    }

    /** Ripple over a rounded fill (M3 interactive surface). */
    public static Drawable ripple(int fill, float radiusDp, Context c) {
        return new RippleDrawable(ColorStateList.valueOf(0x33000000), round(fill, radiusDp, c), null);
    }

    public static Drawable rippleStroke(int fill, int stroke, float radiusDp, Context c) {
        return new RippleDrawable(ColorStateList.valueOf(0x22000000), roundStroke(fill, stroke, radiusDp, c), null);
    }

    public static Drawable rippleOnly(float radiusDp, Context c) {
        return new RippleDrawable(ColorStateList.valueOf(0x22000000), null, round(0xFFFFFFFF, radiusDp, c));
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    /** M3 filled button: pill (20dp), 40dp height, label 14sp, ripple. */
    public static TextView button(Context c, CharSequence s, int fill, int fillPressed, int textColor) {
        TextView t = text(c, s, 14, textColor, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 22), dp(c, 10), dp(c, 22), dp(c, 10));
        t.setBackgroundDrawable(ripple(fill, 20, c));
        t.setClickable(true);
        t.setMinHeight(dp(c, 40));
        return t;
    }

    /** M3 filled tonal button (secondaryContainer / onSecondaryContainer). */
    public static TextView tonalButton(Context c, CharSequence s, int bg, int fg) {
        return button(c, s, bg, bg, fg);
    }

    /** M3 outlined button (transparent surface, 1dp outline). */
    public static TextView outlinedButton(Context c, CharSequence s, int fg) {
        TextView t = text(c, s, 14, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 22), dp(c, 10), dp(c, 22), dp(c, 10));
        t.setBackgroundDrawable(rippleStroke(SURFACE, OUTLINE, 20, c));
        t.setClickable(true);
        t.setMinHeight(dp(c, 40));
        return t;
    }

    /** M3 filled card: 16dp radius, 1dp outlineVariant, 16dp padding, white surface. */
    public static LinearLayout card(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackgroundDrawable(roundStroke(SURFACE_CONTAINER_LOWEST, OUTLINE_VARIANT, 16, c));
        int p = dp(c, 16);
        v.setPadding(p, p, p, p);
        return v;
    }

    /** Tonal card on surfaceContainer (for hero / grouped blocks). */
    public static LinearLayout tonalCard(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackgroundDrawable(round(SURFACE_CONTAINER, 24, c));
        int p = dp(c, 20);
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

    /** Material icon (vector drawable) tinted with a color role. */
    public static ImageView icon(Context c, int resId, int tintColor, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(resId);
        iv.setColorFilter(tintColor);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int s = dp(c, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return iv;
    }

    /** 48dp touch-target icon button with ripple; icon 24dp. */
    public static ImageView iconButton(Context c, int resId, int tintColor) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(resId);
        iv.setColorFilter(tintColor);
        iv.setScaleType(ImageView.ScaleType.CENTER);
        int s = dp(c, 48);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        iv.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        iv.setBackgroundDrawable(rippleOnly(24, c));
        iv.setClickable(true);
        return iv;
    }

    /** App G logo (transparent PNG). */
    public static ImageView logo(Context c, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(R.drawable.g_logo);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int s = dp(c, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return iv;
    }

    public static int color(int hex) {
        return Color.rgb(Color.red(hex), Color.green(hex), Color.blue(hex));
    }
}
