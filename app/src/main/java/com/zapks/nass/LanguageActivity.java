package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;

/** Language choice, plus importing the English model from a file the user already has. */
public class LanguageActivity extends Activity {

    private static final int REQUEST_MODEL = 3001;
    private static final String PREFS = "nass_stats";
    private static final String KEY = "lang";

    private final Handler ui = new Handler(Looper.getMainLooper());

    private TextView optionAr;
    private TextView optionEn;
    private TextView optionBoth;
    private TextView englishNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_language);
        Ui.applyFonts(this, findViewById(android.R.id.content));

        optionAr = findViewById(R.id.lang_option_ar);
        optionEn = findViewById(R.id.lang_option_en);
        optionBoth = findViewById(R.id.lang_option_both);
        englishNote = findViewById(R.id.lang_english_note);

        optionAr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choose(OcrEngine.LANG_ARABIC);
            }
        });
        optionEn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choose(OcrEngine.LANG_ENGLISH);
            }
        });
        optionBoth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choose(OcrEngine.LANG_BOTH);
            }
        });
        findViewById(R.id.lang_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.lang_import).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                startActivityForResult(intent, REQUEST_MODEL);
            }
        });
        refresh();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_MODEL || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    InputStream in = getContentResolver().openInputStream(uri);
                    TessDataInstaller.installEnglish(LanguageActivity.this, in);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(LanguageActivity.this, R.string.lang_imported, Toast.LENGTH_LONG).show();
                            refresh();
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(LanguageActivity.this, R.string.lang_import_failed, Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void choose(String code) {
        if (!OcrEngine.LANG_ARABIC.equals(code) && !TessDataInstaller.hasEnglish(this)) {
            Toast.makeText(this, R.string.lang_needs_model, Toast.LENGTH_LONG).show();
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit().putString(KEY, code).apply();
        refresh();
    }

    private void refresh() {
        String current = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY, OcrEngine.LANG_ARABIC);
        boolean english = TessDataInstaller.hasEnglish(this);
        mark(optionAr, OcrEngine.LANG_ARABIC.equals(current));
        mark(optionEn, OcrEngine.LANG_ENGLISH.equals(current));
        mark(optionBoth, OcrEngine.LANG_BOTH.equals(current));
        optionEn.setAlpha(english ? 1f : 0.4f);
        optionBoth.setAlpha(english ? 1f : 0.4f);
        englishNote.setText(english ? R.string.lang_english_ready : R.string.lang_english_missing);
    }

    private void mark(TextView view, boolean selected) {
        view.setText(selected ? R.string.lang_selected : R.string.lang_not_selected);
    }
}
