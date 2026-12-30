package org.oriel.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** The parts that the home screen is made of. Sizes are in dp, on a grid of 4. */
final class Ui {
    final Context ctx;
    private final float dp;

    Ui(Context ctx) {
        this.ctx = ctx;
        dp = ctx.getResources().getDisplayMetrics().density;
    }

    int dp(float v) {
        return Math.round(v * dp);
    }

    int colour(int id) {
        return ctx.getColor(id);
    }

    static int levelColour(String level) {
        switch (level) {
            case "error": return R.color.error;
            case "warning": return R.color.warning;
            case "ok": return R.color.good;
            default: return R.color.faint;
        }
    }

    static int levelIcon(String level) {
        switch (level) {
            case "error": return R.drawable.ic_level_error;
            case "warning": return R.drawable.ic_level_warning;
            case "ok": return R.drawable.ic_level_ok;
            default: return R.drawable.ic_level_info;
        }
    }

    // ---- Text ----

    TextView text(CharSequence s, float size, int colour) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(colour(colour));
        t.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        return t;
    }

    TextView strong(CharSequence s, float size, int colour) {
        TextView t = text(s, size, colour);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    /** What a group of cards is about. */
    TextView heading(int s) {
        TextView t = strong(ctx.getString(s), 14, R.color.faint);
        t.setPadding(dp(4), dp(24), dp(4), dp(8));
        t.setAccessibilityHeading(true);
        return t;
    }

    // ---- Boxes ----

    LinearLayout column() {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(ctx);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout card() {
        LinearLayout l = column();
        GradientDrawable g = new GradientDrawable();
        g.setColor(colour(R.color.card));
        g.setCornerRadius(dp(8));
        g.setStroke(Math.max(1, dp(1)), colour(R.color.card_line));
        l.setBackground(g);
        l.setClipToOutline(true);
        return l;
    }

    View line() {
        View v = new View(ctx);
        v.setBackgroundColor(colour(R.color.card_line));
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        return v;
    }

    static LinearLayout.LayoutParams grow() {
        return new LinearLayout.LayoutParams(0, -2, 1);
    }

    LinearLayout.LayoutParams wide(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        return p;
    }

    /** What a finger leaves. */
    Drawable touched(Drawable on, float radius) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFF000000);
        mask.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(colour(R.color.touched)), on, mask);
    }

    // ---- Controls ----

    enum Kind { MAIN, OTHER, QUIET }

    TextView button(CharSequence s, Kind kind, Runnable does) {
        TextView b = strong(s, 15, kind == Kind.MAIN ? R.color.on_accent : kind == Kind.OTHER ? R.color.ink : R.color.accent);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setPadding(dp(kind == Kind.QUIET ? 12 : 20), dp(8), dp(kind == Kind.QUIET ? 12 : 20), dp(8));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(6));
        g.setColor(kind == Kind.MAIN ? colour(R.color.accent) : kind == Kind.OTHER ? colour(R.color.button) : 0);
        b.setBackground(touched(g, 6));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(v -> does.run());
        b.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Button");
            }
        });
        return b;
    }

    ImageView icon(int drawable, int colour, int size) {
        ImageView v = new ImageView(ctx);
        v.setImageDrawable(ctx.getDrawable(drawable).mutate());
        if (colour != 0) v.setImageTintList(ColorStateList.valueOf(colour(colour)));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return v;
    }

    /** A line of a card: a picture, what it is, more about it, and what is at its end. `does` may be null. */
    LinearLayout item(View picture, CharSequence title, CharSequence about, View end, Runnable does) {
        LinearLayout l = row();
        l.setMinimumHeight(dp(60));
        l.setPadding(dp(16), dp(10), dp(16), dp(10));
        if (picture != null) {
            LinearLayout.LayoutParams p = picture.getLayoutParams() instanceof LinearLayout.LayoutParams
                    ? (LinearLayout.LayoutParams) picture.getLayoutParams() : new LinearLayout.LayoutParams(dp(24), dp(24));
            p.setMarginEnd(dp(16));
            l.addView(picture, p);
        }
        LinearLayout words = column();
        words.addView(text(title, 15, R.color.ink));
        if (about != null && about.length() > 0) {
            TextView more = text(about, 13, R.color.faint);
            more.setPadding(0, dp(2), 0, 0);
            words.addView(more);
        }
        l.addView(words, grow());
        if (end != null) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.setMarginStart(dp(12));
            l.addView(end, p);
        }
        if (does != null) {
            l.setBackground(touched(null, 0));
            l.setFocusable(true);
            l.setOnClickListener(v -> does.run());
        }
        return l;
    }

    interface Turned {
        void to(boolean on);
    }

    /** A line with a switch; the whole line turns it. */
    LinearLayout toggle(int icon, int title, int about, boolean on, Turned does) {
        Switch s = new Switch(ctx);
        s.setChecked(on);
        s.setClickable(false);
        s.setFocusable(false);
        s.setBackground(null);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[] {colour(R.color.accent), colour(R.color.faint)}));
        s.setTrackTintList(new ColorStateList(states, new int[] {colour(R.color.accent), colour(R.color.faint)}));  // Android draws it thinner
        LinearLayout l = item(icon(icon, R.color.ink, 22), ctx.getString(title), about == 0 ? null : ctx.getString(about), s, null);
        l.setBackground(touched(null, 0));
        l.setFocusable(true);
        l.setOnClickListener(v -> {
            s.toggle();
            does.to(s.isChecked());
        });
        l.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Switch");
                info.setCheckable(true);
                info.setChecked(s.isChecked());
            }
        });
        return l;
    }

    interface Chosen {
        void at(int i);
    }

    /** A few choices beside each other, one of which counts. */
    LinearLayout segments(int[] names, int now, Chosen does) {
        LinearLayout all = row();
        GradientDrawable g = new GradientDrawable();
        g.setColor(colour(R.color.button));
        g.setCornerRadius(dp(8));
        all.setBackground(g);
        all.setPadding(dp(3), dp(3), dp(3), dp(3));
        for (int i = 0; i < names.length; i++) {
            final int at = i;
            TextView t = strong(ctx.getString(names[i]), 14, i == now ? R.color.ink : R.color.faint);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(dp(42));
            t.setMaxLines(2);
            t.setEllipsize(TextUtils.TruncateAt.END);
            GradientDrawable own = new GradientDrawable();
            own.setCornerRadius(dp(6));
            own.setColor(i == now ? colour(R.color.card) : 0);
            t.setBackground(touched(own, 6));
            t.setSelected(i == now);
            t.setFocusable(true);
            t.setOnClickListener(v -> does.at(at));
            all.addView(t, grow());
        }
        return all;
    }

    /** Takes the place of what was in there, and comes in softly. */
    static void change(ViewGroup in, View to) {
        in.removeAllViews();
        in.addView(to);
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) return;
        to.setAlpha(0);
        to.setTranslationY(in.getResources().getDisplayMetrics().density * 12);
        to.animate().alpha(1).translationY(0).setDuration(220).setInterpolator(new android.view.animation.PathInterpolator(0, 0, 0, 1)).start();
    }
}
