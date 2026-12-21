package com.zapks.nass;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reading language, appearance, and the full traineddata language manager. */
public class LanguageActivity extends Activity {

    private static final String PREFS = "nass_stats";
    private static final String KEY = "lang";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<String, View> rows = new HashMap<>();
    private final Map<String, Boolean> downloading = new HashMap<>();

    private LinearLayout list;
    private volatile boolean cancelled;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_language);
        Ui.applyFonts(this, findViewById(android.R.id.content));
        BottomNav.bind(this, BottomNav.LANGUAGE);

        findViewById(R.id.lang_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.lang_option_ar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setLanguage("ara");
            }
        });
        findViewById(R.id.lang_option_en).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!LanguageStore.installed(LanguageActivity.this, "eng")) {
                    Toast.makeText(LanguageActivity.this, R.string.lang_need_english, Toast.LENGTH_LONG).show();
                    return;
                }
                setLanguage("eng");
            }
        });
        findViewById(R.id.lang_option_both).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!LanguageStore.installed(LanguageActivity.this, "eng")) {
                    Toast.makeText(LanguageActivity.this, R.string.lang_need_english, Toast.LENGTH_LONG).show();
                    return;
                }
                setLanguage("ara+eng");
            }
        });

        findViewById(R.id.appear_dark).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setAppearance(Appearance.DARK);
            }
        });
        findViewById(R.id.appear_light).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setAppearance(Appearance.LIGHT);
            }
        });
        findViewById(R.id.appear_auto).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setAppearance(Appearance.AUTO);
            }
        });

        list = findViewById(R.id.lang_list);
        paintChoices();
        buildList();
    }

    private void setLanguage(String value) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY, value).apply();
        paintChoices();
    }

    private void setAppearance(String mode) {
        getSharedPreferences(Appearance.PREFS, MODE_PRIVATE).edit().putString(Appearance.KEY, mode).apply();
        Intent restart = new Intent(this, SplashActivity.class);
        restart.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(restart);
        finish();
    }

    private void paintChoices() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String language = prefs.getString(KEY, "ara");
        mark(R.id.lang_option_ar, "ara".equals(language));
        mark(R.id.lang_option_en, "eng".equals(language));
        mark(R.id.lang_option_both, "ara+eng".equals(language));
        String mode = Appearance.current(this);
        mark(R.id.appear_dark, Appearance.DARK.equals(mode));
        mark(R.id.appear_light, Appearance.LIGHT.equals(mode));
        mark(R.id.appear_auto, Appearance.AUTO.equals(mode));
    }

    /** Radio mark plus a semibold label for the current choice. */
    private void mark(int rowId, boolean selected) {
        View dot = findViewById(rowId == R.id.lang_option_ar ? R.id.lang_option_ar_dot
                : rowId == R.id.lang_option_en ? R.id.lang_option_en_dot
                : rowId == R.id.lang_option_both ? R.id.lang_option_both_dot
                : rowId == R.id.appear_dark ? R.id.appear_dark_dot
                : rowId == R.id.appear_light ? R.id.appear_light_dot
                : R.id.appear_auto_dot);
        if (dot != null) {
            dot.setBackgroundResource(selected ? R.drawable.bg_radio_on : R.drawable.bg_radio);
        }
        View row = findViewById(rowId);
        if (row instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) row;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof TextView) {
                    TextView label = (TextView) child;
                    label.setTextColor(getResources().getColor(
                            selected ? R.color.text_primary : R.color.text_secondary));
                    label.setTypeface(selected ? Ui.bold(this) : Ui.regular(this));
                }
            }
        }
    }

    private void paint(TextView view, boolean selected) {
        if (view == null) {
            return;
        }
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(getResources().getDisplayMetrics().density * 12f);
        shape.setColor(selected ? getResources().getColor(R.color.accent_soft) : Color.TRANSPARENT);
        view.setBackground(shape);
        view.setTextColor(getResources().getColor(selected ? R.color.accent : R.color.text_primary));
        view.setTypeface(selected ? Ui.bold(this) : Ui.regular(this));
    }

    private void buildList() {
        list.removeAllViews();
        rows.clear();
        List<LanguageStore.Lang> catalog = LanguageStore.catalog(this);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < catalog.size(); i++) {
            final LanguageStore.Lang lang = catalog.get(i);
            View row = inflater.inflate(R.layout.item_language, list, false);
            TextView name = row.findViewById(R.id.lang_row_name);
            TextView meta = row.findViewById(R.id.lang_row_meta);
            TextView action = row.findViewById(R.id.lang_row_action);
            name.setText(lang.name.equals(lang.code) ? lang.code : lang.name + " · " + lang.code);
            rows.put(lang.code, row);
            list.addView(row);
            bindRow(lang, meta, action);
            action.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (Boolean.TRUE.equals(downloading.get(lang.code))) {
                        cancelled = true;
                        return;
                    }
                    if (LanguageStore.installed(LanguageActivity.this, lang.code)) {
                        LanguageStore.file(LanguageActivity.this, lang.code).delete();
                        Toast.makeText(LanguageActivity.this, R.string.lang_deleted, Toast.LENGTH_SHORT).show();
                        bindRow(lang, (TextView) v.getRootView().findViewById(R.id.lang_row_meta),
                                (TextView) v.getRootView().findViewById(R.id.lang_row_action));
                    } else {
                        startDownload(lang);
                    }
                }
            });
        }
    }

    private void bindRow(LanguageStore.Lang lang, TextView meta, TextView action) {
        View row = rows.get(lang.code);
        ProgressBar progress = row == null ? null : (ProgressBar) row.findViewById(R.id.lang_row_progress);
        boolean active = Boolean.TRUE.equals(downloading.get(lang.code));
        if (LanguageStore.BUNDLED.equals(lang.code)) {
            meta.setText(getString(R.string.lang_bundled) + " · " + LanguageStore.humanSize(lang.size));
            action.setVisibility(View.GONE);
            if (progress != null) {
                progress.setVisibility(View.GONE);
            }
            return;
        }
        if (active) {
            meta.setText(LanguageStore.humanSize(lang.size));
            action.setText(R.string.lang_cancel);
            action.setVisibility(View.VISIBLE);
            return;
        }
        boolean installed = LanguageStore.installed(this, lang.code);
        meta.setText(installed
                ? getString(R.string.lang_installed) + " · " + LanguageStore.humanSize(lang.size)
                : LanguageStore.humanSize(lang.size));
        action.setText(installed ? R.string.lang_delete : R.string.lang_download);
        action.setVisibility(View.VISIBLE);
        if (progress != null) {
            progress.setVisibility(View.GONE);
            progress.setProgress(0);
        }
    }

    private void startDownload(final LanguageStore.Lang lang) {
        cancelled = false;
        downloading.put(lang.code, true);
        final View row = rows.get(lang.code);
        final TextView meta = (TextView) row.findViewById(R.id.lang_row_meta);
        final TextView action = (TextView) row.findViewById(R.id.lang_row_action);
        final ProgressBar progress = (ProgressBar) row.findViewById(R.id.lang_row_progress);
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);
        meta.setText(getString(R.string.lang_download) + " · " + LanguageStore.humanSize(lang.size));
        action.setText(R.string.lang_cancel);
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                Exception failure = null;
                try {
                    ok = LanguageStore.download(LanguageActivity.this, lang.code,
                            new LanguageStore.Progress() {
                                @Override
                                public void onProgress(final long done, final long total) {
                                    ui.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            if (total > 0) {
                                                progress.setProgress((int) (done * 100 / total));
                                                meta.setText(LanguageStore.humanSize(done) + " / "
                                                        + LanguageStore.humanSize(total));
                                            }
                                        }
                                    });
                                }
                            },
                            new LanguageStore.Cancel() {
                                @Override
                                public boolean isCancelled() {
                                    return cancelled;
                                }
                            });
                } catch (Exception e) {
                    failure = e;
                }
                final boolean done = ok;
                final Exception error = failure;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        downloading.remove(lang.code);
                        bindRow(lang, meta, action);
                        if (!done && error != null) {
                            Toast.makeText(LanguageActivity.this, R.string.lang_failed, Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }
}
