package fr.bloquepub.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shared native UI styling. No retained Activity, bitmap, dependency or polling. */
final class BrandUi {
    private BrandUi() {}
    static int dp(Context c, int value) { return Math.round(value * c.getResources().getDisplayMetrics().density); }
    static LinearLayout content(ScrollView scroll) {
        Context c = scroll.getContext();
        scroll.setFillViewport(true);
        scroll.setId(R.id.ui_scroll);
        scroll.setBackgroundColor(c.getColor(R.color.pepouze_background));
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int width = c.getResources().getConfiguration().screenWidthDp;
        int pad = dp(c, width > 0 && width < 360 ? 12 : 16);
        l.setPadding(pad, pad, pad, pad);
        // Configuration changes recreate both activities. On wide screens keep a readable column.
        scroll.addView(l, new FrameLayout.LayoutParams(width >= 720 ? dp(c, 680) : -1, -2, Gravity.CENTER_HORIZONTAL));
        return l;
    }
    static void heading(TextView v) {
        v.setTypeface(v.getTypeface(), Typeface.BOLD);
        v.setGravity(Gravity.START);
        if (Build.VERSION.SDK_INT >= 28) v.setAccessibilityHeading(true);
    }
    static TextView heading(LinearLayout parent, int label) {
        Context c = parent.getContext();
        TextView v = new TextView(c);
        v.setText(label); v.setTextSize(20); v.setTextColor(c.getColor(R.color.pepouze_onsurface));
        v.setPadding(0, dp(c, 12), 0, dp(c, 4)); heading(v);
        parent.addView(v, new LinearLayout.LayoutParams(-1, -2));
        return v;
    }
    static GradientDrawable shape(Context c, int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c.getColor(color)); d.setCornerRadius(dp(c, radius)); return d;
    }
    static Button button(LinearLayout parent, String label, Runnable action, int icon, boolean primary) {
        Context c = parent.getContext(); Button b = new Button(c);
        int fg = primary ? R.color.pepouze_onprimary : R.color.pepouze_onsurface;
        int bg = primary ? R.color.pepouze_primary : R.color.pepouze_surface;
        int radius = primary ? 24 : 16;
        b.setText(label); b.setTextSize(16); b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); b.setLetterSpacing(0f);
        b.setSingleLine(false); b.setMaxLines(Integer.MAX_VALUE); b.setMinHeight(dp(c, 48)); b.setMinimumHeight(dp(c, 48));
        b.setGravity(Gravity.CENTER_VERTICAL | (primary ? Gravity.CENTER_HORIZONTAL : Gravity.START));
        b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},
                new int[]{c.getColor(R.color.pepouze_onsurfacevariant), c.getColor(fg)}));
        b.setBackgroundTintList(null); b.setStateListAnimator(null);
        StateListDrawable states = new StateListDrawable();
        GradientDrawable disabled = shape(c, R.color.pepouze_background, radius);
        disabled.setStroke(dp(c, 1), c.getColor(R.color.pepouze_onsurfacevariant));
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);
        GradientDrawable focused = shape(c, bg, radius);
        focused.setStroke(dp(c, 3), c.getColor(fg));
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        GradientDrawable normal = shape(c, bg, radius);
        if (!primary) normal.setStroke(dp(c, 1), c.getColor(R.color.pepouze_outline));
        states.addState(new int[]{}, normal);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf((c.getColor(fg) & 0x00ffffff) | 0x20000000), states, null));
        b.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        if (icon != 0) { b.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0); b.setCompoundDrawablePadding(dp(c, 12)); b.setCompoundDrawableTintList(b.getTextColors()); }
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(c, 8); parent.addView(b, lp);
        return b;
    }
    /** A native button exposes an optional group without adding a screen or a gesture-only control. */
    static final class Section {
        final LinearLayout body;
        private final Button control;
        private final int title;
        private boolean expanded;
        Section(LinearLayout parent, int title, int icon) {
            Context c = parent.getContext();
            this.title = title;
            control = button(parent, c.getString(R.string.ui_expand, c.getString(title)),
                    () -> setExpanded(!expanded), icon, false);
            body = new LinearLayout(c);
            body.setOrientation(LinearLayout.VERTICAL);
            parent.addView(body, new LinearLayout.LayoutParams(-1, -2));
            setExpanded(false);
        }
        boolean isExpanded() { return expanded; }
        void setExpanded(boolean value) {
            expanded = value;
            body.setVisibility(value ? View.VISIBLE : View.GONE);
            Context c = control.getContext();
            control.setText(c.getString(value ? R.string.ui_collapse : R.string.ui_expand, c.getString(title)));
        }
    }

}
