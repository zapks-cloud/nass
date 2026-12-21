package com.zapks.nass;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Shared UI helpers: one typeface family for the whole app, Latin digits everywhere. */
public final class Ui {

    private static Typeface regular;
    private static Typeface semibold;

    private Ui() {
    }

    public static Typeface regular(Context context) {
        if (regular == null) {
            regular = Typeface.createFromAsset(context.getApplicationContext().getAssets(),
                    "fonts/IBMPlexSansArabic-Regular.ttf");
        }
        return regular;
    }

    public static Typeface semibold(Context context) {
        if (semibold == null) {
            semibold = Typeface.createFromAsset(context.getApplicationContext().getAssets(),
                    "fonts/IBMPlexSansArabic-SemiBold.ttf");
        }
        return semibold;
    }

    /** Walks the view tree and applies the app typeface. Views tagged "sb" get the semibold cut. */
    public static void applyFonts(Context context, View root) {
        if (root instanceof TextView) {
            TextView text = (TextView) root;
            boolean bold = "sb".equals(text.getTag());
            text.setTypeface(bold ? semibold(context) : regular(context));
            text.setAllCaps(false);
            text.setIncludeFontPadding(false);
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyFonts(context, group.getChildAt(i));
            }
        }
    }

    public static void show(View view) {
        if (view != null && view.getVisibility() != View.VISIBLE) {
            view.setVisibility(View.VISIBLE);
        }
    }

    public static void hide(View view) {
        if (view != null && view.getVisibility() != View.GONE) {
            view.setVisibility(View.GONE);
        }
    }
}
