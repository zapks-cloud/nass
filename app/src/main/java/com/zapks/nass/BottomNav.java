package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

/** One bottom bar, four top-level screens, active destination in amber. */
public final class BottomNav {

    public static final String HOME = "home";
    public static final String HISTORY = "history";
    public static final String LANGUAGE = "language";
    public static final String SETTINGS = "settings";

    private BottomNav() {
    }

    public static void bind(final Activity activity, String active) {
        View bar = activity.findViewById(R.id.nav_bar);
        if (bar == null) {
            return;
        }
        Ui.applyFonts(activity, bar);
        style(activity, R.id.nav_home, R.id.nav_home_label, R.id.nav_home_dot, HOME.equals(active));
        style(activity, R.id.nav_history, R.id.nav_history_label, R.id.nav_history_dot, HISTORY.equals(active));
        style(activity, R.id.nav_language, R.id.nav_language_label, R.id.nav_language_dot, LANGUAGE.equals(active));
        style(activity, R.id.nav_settings, R.id.nav_settings_label, R.id.nav_settings_dot, SETTINGS.equals(active));

        bar.findViewById(R.id.nav_home).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(activity, HOME, MainActivity.class);
            }
        });
        bar.findViewById(R.id.nav_history).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(activity, HISTORY, HistoryActivity.class);
            }
        });
        bar.findViewById(R.id.nav_language).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(activity, LANGUAGE, LanguageActivity.class);
            }
        });
        bar.findViewById(R.id.nav_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(activity, SETTINGS, SettingsActivity.class);
            }
        });
    }

    private static void style(Activity activity, int container, int label, int dot, boolean active) {
        TextView text = activity.findViewById(label);
        View marker = activity.findViewById(dot);
        if (text == null) {
            return;
        }
        text.setTextColor(activity.getResources().getColor(
                active ? R.color.accent : R.color.text_tertiary));
        text.setTypeface(active ? Ui.bold(activity) : Ui.regular(activity));
        text.setAlpha(active ? 1f : 0.72f);
        if (marker != null) {
            marker.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
        }
    }

    private static void open(Activity activity, String destination, Class<? extends Activity> target) {
        if (target.isInstance(activity)) {
            return;
        }
        Intent intent = new Intent(activity, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
    }
}
