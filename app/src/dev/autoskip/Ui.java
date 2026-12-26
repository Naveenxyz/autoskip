package dev.autoskip;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Colours and the few custom views the settings screen is made of. */
final class Ui {
    static final int TEXT = 0xFFF4F2EC, MUTED = 0xFFA9ADC8, INK = 0xFF14172E, INK_MUTED = 0xFF565B7A,
        ACCENT = 0xFFFF8A3D, PANEL = 0xFF272C50, TRACK = 0xFF454B75;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView text(Context c, String s, float sp, int color, String family) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        return t;
    }

    /** A focusable line with a title, a detail and room for something at either end. Turns light when focused. */
    static class Row extends LinearLayout {
        final TextView title, detail;
        private final GradientDrawable bg = new GradientDrawable();
        private boolean selected;

        Row(Context c, View start, String name, String about, View end) {
            super(c);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(c, 16), 0, dp(c, 16), 0);
            setFocusable(true);
            setClickable(true);
            setDefaultFocusHighlightEnabled(false);
            bg.setCornerRadius(dp(c, 10));
            setBackground(bg);
            title = text(c, name, 17, TEXT, "sans-serif-medium");
            detail = text(c, about, 13, MUTED, "sans-serif");
            detail.setVisibility(about == null ? GONE : VISIBLE);
            LinearLayout words = new LinearLayout(c);
            words.setOrientation(VERTICAL);
            words.addView(title);
            words.addView(detail);
            if (start != null) {
                LayoutParams p = new LayoutParams(dp(c, 34), dp(c, 34));
                p.rightMargin = dp(c, 14);
                addView(start, p);
            }
            addView(words, new LayoutParams(0, -2, 1));
            if (end != null) addView(end, new LayoutParams(dp(c, 46), dp(c, 26)));
            paint();
        }

        void setCurrent(boolean on) { selected = on; paint(); }

        void setDetail(String s) { detail.setText(s); detail.setVisibility(VISIBLE); }

        @Override protected void onFocusChanged(boolean f, int dir, android.graphics.Rect r) {
            super.onFocusChanged(f, dir, r);
            paint();
            animate().scaleX(f ? 1.02f : 1).scaleY(f ? 1.02f : 1).setDuration(120);
        }

        void paint() {
            boolean f = isFocused();
            bg.setColor(f ? TEXT : selected ? PANEL : 0);
            title.setTextColor(f ? INK : TEXT);
            detail.setTextColor(f ? INK_MUTED : MUTED);
        }
    }

    static final class ToggleRow extends Row {
        private final Knob knob;

        ToggleRow(Context c, String name, String about, Knob knob) {
            super(c, null, name, about, knob);
            this.knob = knob;
        }

        void setOn(boolean on, boolean animate) { knob.set(on, animate); }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo n) {
            super.onInitializeAccessibilityNodeInfo(n);
            n.setClassName("android.widget.Switch");
            n.setCheckable(true);
            n.setChecked(knob.on);
        }
    }

    /** The switch itself. */
    static final class Knob extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float at;
        boolean on;

        Knob(Context c) { super(c); }

        void set(boolean v, boolean animate) {
            on = v;
            float to = v ? 1 : 0;
            if (!animate) { at = to; invalidate(); return; }
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(at, to);
            a.addUpdateListener(x -> { at = (float) x.getAnimatedValue(); invalidate(); });
            a.setDuration(140).start();
        }

        @Override protected void onDraw(Canvas c) {
            float h = getHeight(), w = getWidth(), r = h / 2, gap = h * .14f;
            paint.setColor((int) new android.animation.ArgbEvaluator().evaluate(at, TRACK, ACCENT));
            c.drawRoundRect(0, 0, w, h, r, r, paint);
            paint.setColor(0xFFFFFFFF);
            c.drawCircle(r + (w - h) * at, r, r - gap, paint);
        }
    }

    /** One episode drawn as a bar. Skipped parts drop to an outline, watched parts stay solid. */
    static final class Timeline extends View {
        private static final String[] NAMES = {"Recap", "Opening", "Episode", "Ending", "Preview"};
        private static final float[] SIZE = {13, 15, 42, 15, 15};
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG),
            label = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean[] cut = new boolean[NAMES.length];

        Timeline(Context c) {
            super(c);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(dp(c, 1.5f));
            line.setColor(ACCENT);
            line.setPathEffect(new android.graphics.DashPathEffect(new float[]{dp(c, 5), dp(c, 4)}, 0));
            label.setTextSize(13 * getResources().getDisplayMetrics().scaledDensity);
        }

        /** Same order as Rules.Kind; the episode itself sits in the middle and is never cut. */
        void set(boolean[] kinds) {
            StringBuilder said = new StringBuilder();
            for (int i = 0, k = 0; i < cut.length; i++) {
                cut[i] = i != 2 && kinds[k++];
                if (cut[i]) said.append(said.length() == 0 ? "Skips: " : ", ").append(NAMES[i]);
            }
            setContentDescription(said.length() == 0 ? "Skips nothing" : said);
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float gap = dp(getContext(), 5), bar = dp(getContext(), 30), r = dp(getContext(), 6), x = 1;
            float unit = (getWidth() - 2 - gap * (SIZE.length - 1)) / 100f;
            for (int i = 0; i < SIZE.length; i++) {
                float w = SIZE[i] * unit;
                if (cut[i]) c.drawRoundRect(x, 2, x + w, bar, r, r, line);
                else {
                    fill.setColor(i == 2 ? TEXT : MUTED);
                    c.drawRoundRect(x, 2, x + w, bar, r, r, fill);
                }
                label.setColor(cut[i] ? ACCENT : MUTED);
                c.drawText(NAMES[i], x, bar + dp(getContext(), 19), label);
                x += w + gap;
            }
        }
    }

    private Ui() {}
}
