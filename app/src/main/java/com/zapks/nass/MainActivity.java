package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Phase one: pick a picture from the gallery, read its Arabic text on the device,
 * show the text here so it can be inspected and copied.
 */
public class MainActivity extends Activity {

    private static final int REQUEST_PICK = 1001;
    private static final int OCR_MAX_SIDE = 2200;
    private static final int THUMB_PX = 160;
    private static final String STATE_RESULT = "state_result";
    private static final String STATE_THUMB = "state_thumb";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private TextView pickButton;
    private TextView statusText;
    private ProgressBar statusProgress;
    private View statusCard;
    private View resultCard;
    private View errorCard;
    private TextView resultText;
    private TextView resultCounter;
    private TextView statusDetail;
    private TextView errorText;
    private ImageView resultThumb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_main);
        Ui.applyFonts(this, findViewById(R.id.main_root));

        pickButton = findViewById(R.id.btn_pick);
        statusCard = findViewById(R.id.status_card);
        statusText = findViewById(R.id.status_text);
        statusDetail = findViewById(R.id.status_detail);
        statusProgress = findViewById(R.id.status_progress);
        resultCard = findViewById(R.id.result_card);
        resultText = findViewById(R.id.result_text);
        resultCounter = findViewById(R.id.result_counter);
        errorCard = findViewById(R.id.error_card);
        errorText = findViewById(R.id.error_text);
        resultThumb = findViewById(R.id.result_thumb);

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

        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(STATE_RESULT);
            String thumb = savedInstanceState.getString(STATE_THUMB);
            if (saved != null && !saved.isEmpty()) {
                showResult(saved);
                if (thumb != null) {
                    setThumbnail(Uri.parse(thumb));
                }
            }
        }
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
        if (uri == null) {
            return;
        }
        startExtraction(uri);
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
                        raw = OcrEngine.recognize(getFilesDir(), tessdata, bitmap, OcrEngine.LANG_ARABIC);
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
