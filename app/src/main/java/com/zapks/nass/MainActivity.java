package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Home screen: one primary action, live counters, the last extraction.
 * Phase one wires the gallery path; the camera and the other tabs are still to come.
 */
public class MainActivity extends Activity {

    private static final int REQUEST_PICK = 1001;
    private static final int OCR_MAX_SIDE = 2200;
    private static final int THUMB_PX = 160;
    private static final String PREFS = "nass_stats";
    private static final String STATE_RESULT = "state_result";
    private static final String PREFS_LANG = "lang";
    public static final String EXTRA_RESULT_TEXT = "result_text";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private TextView pickButton;
    private TextView cameraButton;
    private TextView statusText;
    private TextView statusDetail;
    private ProgressBar statusProgress;
    private View statusCard;
    private View resultCard;
    private View errorCard;
    private View emptyCard;
    private TextView resultText;
    private TextView resultCounter;
    private TextView errorText;
    private TextView statScans;
    private TextView statWords;
    private TextView statNetwork;
    private ImageView resultThumb;

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_main);
        Ui.applyFonts(this, findViewById(android.R.id.content));
        BottomNav.bind(this, BottomNav.HOME);

        pickButton = findViewById(R.id.btn_pick);
        cameraButton = findViewById(R.id.btn_camera);
        statusCard = findViewById(R.id.status_card);
        statusText = findViewById(R.id.status_text);
        statusDetail = findViewById(R.id.status_detail);
        statusProgress = findViewById(R.id.status_progress);
        resultCard = findViewById(R.id.result_card);
        resultText = findViewById(R.id.result_text);
        resultCounter = findViewById(R.id.result_counter);
        errorCard = findViewById(R.id.error_card);
        errorText = findViewById(R.id.error_text);
        emptyCard = findViewById(R.id.empty_card);
        resultThumb = findViewById(R.id.result_thumb);
        statScans = findViewById(R.id.stat_scans);
        statWords = findViewById(R.id.stat_words);
        statNetwork = findViewById(R.id.stat_network);

        cameraButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CameraActivity.class));
            }
        });
        findViewById(R.id.lang_chip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LanguageActivity.class));
            }
        });
        findViewById(R.id.link_all).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            }
        });
        findViewById(R.id.nav_history).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            }
        });
        findViewById(R.id.nav_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        findViewById(R.id.nav_language).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LanguageActivity.class));
            }
        });
        pickButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        });
        findViewById(R.id.btn_retry).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        });

        TextView footer = findViewById(R.id.footer);
        try {
            String version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            footer.setText(getString(R.string.footer, version));
        } catch (Exception ignored) {
            footer.setText(R.string.app_name);
        }

        refreshStats();
        refreshLanguageChip();
        handleShare(getIntent());
        handleResult(getIntent());
        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(STATE_RESULT);
            if (saved != null && !saved.isEmpty()) {
                showResult(saved);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStats();
        refreshLanguageChip();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleShare(intent);
        handleResult(intent);
    }

    private void handleShare(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) {
            return;
        }
        android.net.Uri shared = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (shared == null) {
            return;
        }
        try {
            File target = new File(getCacheDir(), "shared_" + System.currentTimeMillis() + ".jpg");
            InputStream in = getContentResolver().openInputStream(shared);
            java.io.FileOutputStream out = new java.io.FileOutputStream(target);
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.close();
            in.close();
            Intent crop = new Intent(this, CropActivity.class);
            crop.putExtra(CropActivity.EXTRA_PATH, target.getAbsolutePath());
            startActivity(crop);
        } catch (Exception e) {
            showError(getString(R.string.error_decode));
        }
    }

    private void handleResult(Intent intent) {
        if (intent == null) {
            return;
        }
        String text = intent.getStringExtra(EXTRA_RESULT_TEXT);
        if (text == null || text.isEmpty()) {
            return;
        }
        intent.removeExtra(EXTRA_RESULT_TEXT);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int words = TextNormalizer.countWords(text);
        prefs.edit()
                .putInt("scans", prefs.getInt("scans", 0) + 1)
                .putInt("words", prefs.getInt("words", 0) + words)
                .apply();
        refreshStats();
        showResult(text);
    }

    private void refreshLanguageChip() {
        TextView chip = findViewById(R.id.lang_chip);
        chip.setText(languageLabel(currentLanguage()));
    }

    private String languageLabel(String code) {
        if (OcrEngine.LANG_ENGLISH.equals(code)) {
            return getString(R.string.lang_en);
        }
        if (OcrEngine.LANG_BOTH.equals(code)) {
            return getString(R.string.lang_both);
        }
        return getString(R.string.lang_ar);
    }

    private String currentLanguage() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREFS_LANG, OcrEngine.LANG_ARABIC);
    }

    private void refreshStats() {
        statNetwork.setText(String.format(Locale.US, "%d", 0));
        worker.execute(new Runnable() {
            @Override
            public void run() {
                final int scans = com.zapks.nass.data.NassDatabase.get(MainActivity.this).scans().count();
                final int words = com.zapks.nass.data.NassDatabase.get(MainActivity.this).scans().totalWords();
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        statScans.setText(String.format(Locale.US, "%d", scans));
                        statWords.setText(String.format(Locale.US, "%d", words));
                        if (scans > 0) {
                            Ui.hide(emptyCard);
                        } else {
                            Ui.show(emptyCard);
                        }
                    }
                });
            }
        });
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (intent.resolveActivity(getPackageManager()) == null) {
            intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        try {
            startActivityForResult(intent, REQUEST_PICK);
        } catch (Exception e) {
            showError(getString(R.string.error_picker));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK || resultCode != RESULT_OK || data == null) {
            return;
        }
        Uri uri = data.getData();
        if (uri != null) {
            startExtraction(uri);
        }
    }

    private void startExtraction(final Uri uri) {
        Ui.hide(errorCard);
        Ui.hide(resultCard);
        Ui.show(statusCard);
        statusProgress.setVisibility(View.VISIBLE);
        statusText.setText(R.string.status_preparing);
        statusDetail.setText(R.string.status_preparing_detail);
        pickButton.setEnabled(false);
        pickButton.setAlpha(0.55f);
        setThumbnail(uri);

        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final File tessdata = TessDataInstaller.ensure(MainActivity.this);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            statusText.setText(R.string.status_reading);
                            statusDetail.setText(R.string.status_reading_detail);
                        }
                    });
                    Bitmap bitmap = ImageLoader.load(MainActivity.this, uri, OCR_MAX_SIDE);
                    if (bitmap == null) {
                        throw new IllegalStateException(getString(R.string.error_decode));
                    }
                    String raw;
                    try {
                        raw = OcrEngine.recognize(getFilesDir(), tessdata, bitmap, currentLanguage());
                    } finally {
                        bitmap.recycle();
                    }
                    final String text = TextNormalizer.clean(raw);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            onExtracted(text);
                        }
                    });
                } catch (final Throwable error) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            onFailed(error);
                        }
                    });
                }
            }
        });
    }

    private void onExtracted(String text) {
        setBusy(false);
        if (text.isEmpty()) {
            Ui.hide(resultCard);
            showError(getString(R.string.error_no_text));
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int words = TextNormalizer.countWords(text);
        prefs.edit()
                .putInt("scans", prefs.getInt("scans", 0) + 1)
                .putInt("words", prefs.getInt("words", 0) + words)
                .apply();
        refreshStats();
        showResult(text);
    }

    private void onFailed(Throwable error) {
        setBusy(false);
        String message = error.getMessage();
        if (message == null || message.isEmpty()) {
            message = getString(R.string.error_generic);
        }
        showError(message);
    }

    private void showResult(String text) {
        Ui.hide(statusCard);
        Ui.hide(errorCard);
        Ui.show(resultCard);
        resultText.setText(text);
        resultCounter.setText(getString(R.string.result_counter,
                text.length(), TextNormalizer.countWords(text)));
    }

    private void showError(String message) {
        Ui.hide(statusCard);
        Ui.hide(resultCard);
        Ui.show(errorCard);
        errorText.setText(message);
    }

    private void setBusy(boolean busy) {
        Ui.hide(statusCard);
        pickButton.setEnabled(!busy);
        pickButton.setAlpha(busy ? 0.55f : 1f);
    }

    private void setThumbnail(final Uri uri) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                Bitmap thumb = decodeThumb(uri);
                if (thumb != null) {
                    resultThumb.setImageBitmap(thumb);
                }
            }
        });
    }

    private Bitmap decodeThumb(Uri uri) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        InputStream probe = null;
        try {
            probe = getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(probe, null, bounds);
        } catch (Exception e) {
            return null;
        } finally {
            closeQuietly(probe);
        }
        if (bounds.outWidth <= 0) {
            return null;
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= THUMB_PX) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        InputStream in = null;
        try {
            in = getContentResolver().openInputStream(uri);
            return BitmapFactory.decodeStream(in, null, options);
        } catch (Exception e) {
            return null;
        } finally {
            closeQuietly(in);
        }
    }

    private void closeQuietly(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        CharSequence text = resultText.getText();
        if (text != null && text.length() > 0) {
            outState.putString(STATE_RESULT, text.toString());
        }
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
