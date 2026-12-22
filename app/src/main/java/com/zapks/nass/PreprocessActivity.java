package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Optional clean-up before reading, then the extraction itself. */
public class PreprocessActivity extends Activity {

    private static final int OCR_MAX_SIDE = 2400;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    private ImageView preview;
    private TextView chipGray;
    private TextView chipContrast;
    private TextView chipDeskew;
    private TextView chipUpscale;
    private TextView extract;
    private TextView status;
    private View statusRow;

    private Bitmap original;
    private Bitmap working;
    private File source;
    private boolean gray;
    private boolean contrast;
    private boolean deskew;
    private boolean upscale;
    private int generation;
    private volatile boolean cancelled;

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_preprocess);
        Ui.applyFonts(this, findViewById(android.R.id.content));

        preview = findViewById(R.id.prep_preview);
        chipGray = findViewById(R.id.prep_gray);
        chipContrast = findViewById(R.id.prep_contrast);
        chipDeskew = findViewById(R.id.prep_deskew);
        chipUpscale = findViewById(R.id.prep_upscale);
        extract = findViewById(R.id.prep_extract);
        status = findViewById(R.id.prep_status);
        statusRow = findViewById(R.id.prep_status_row);

        String path = getIntent().getStringExtra(CropActivity.EXTRA_PATH);
        if (path == null) {
            finish();
            return;
        }
        source = new File(path);
        try {
            original = ImageLoader.loadFile(this, source, OCR_MAX_SIDE);
        } catch (Exception e) {
            original = null;
        }
        if (original == null) {
            Toast.makeText(this, R.string.error_decode, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        working = original;
        preview.setImageBitmap(working);

        chipGray.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                gray = !gray;
                apply();
            }
        });
        chipContrast.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                contrast = !contrast;
                apply();
            }
        });
        chipDeskew.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deskew = !deskew;
                apply();
            }
        });
        chipUpscale.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                upscale = !upscale;
                apply();
            }
        });
        findViewById(R.id.prep_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.prep_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelled = true;
                extract.setEnabled(true);
                extract.setAlpha(1f);
                Ui.hide(statusRow);
                Ui.hide(statusRow);
                Toast.makeText(PreprocessActivity.this, R.string.prep_cancelled, Toast.LENGTH_SHORT).show();
            }
        });
        extract.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                extractText();
            }
        });
    }

    private void apply() {
        chipGray.setBackgroundResource(gray ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
        chipGray.setTextColor(getColor(gray ? R.color.on_accent : R.color.accent));
        chipContrast.setBackgroundResource(contrast ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
        chipContrast.setTextColor(getColor(contrast ? R.color.on_accent : R.color.accent));
        chipDeskew.setBackgroundResource(deskew ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
        chipDeskew.setTextColor(getColor(deskew ? R.color.on_accent : R.color.accent));
        chipUpscale.setBackgroundResource(upscale ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
        chipUpscale.setTextColor(getColor(upscale ? R.color.on_accent : R.color.accent));

        final int token = ++generation;
        final boolean wantGray = gray;
        final boolean wantContrast = contrast;
        final boolean wantDeskew = deskew;
        final boolean wantUpscale = upscale;
        Ui.show(statusRow);
        status.setText(R.string.prep_working);
        worker.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap result = original;
                if (wantGray) {
                    result = ImageOps.grayscale(result);
                }
                if (wantContrast) {
                    result = ImageOps.contrast(result, 1.35f);
                }
                if (wantDeskew) {
                    result = ImageOps.deskew(result);
                }
                if (wantUpscale) {
                    result = ImageOps.upscaleIfSmall(result, 1600);
                }
                final Bitmap ready = result;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (token != generation) {
                            return;
                        }
                        Ui.hide(statusRow);
                        working = ready;
                        preview.setImageBitmap(ready);
                    }
                });
            }
        });
    }

    private String language() {
        return getSharedPreferences("nass_stats", MODE_PRIVATE).getString("lang", OcrEngine.LANG_ARABIC);
    }

    private void extractText() {
        String primary = language().split("\\+")[0];
        if (!LanguageStore.installed(this, primary)) {
            askOnline(primary);
            return;
        }
        cancelled = false;
        Ui.show(statusRow);
        extract.setEnabled(false);
        extract.setAlpha(0.5f);
        Ui.show(statusRow);
        status.setText(R.string.status_reading);
        final Bitmap input = working;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final File tessdata = TessDataInstaller.ensure(PreprocessActivity.this);
                    final AutoLanguage.Result auto =
                            AutoLanguage.recognize(PreprocessActivity.this, tessdata, input, language());
                    final String text = TextNormalizer.clean(auto.text);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (cancelled) {
                                return;
                            }
                            Ui.hide(statusRow);
                            if (text.isEmpty()) {
                                extract.setEnabled(true);
                                extract.setAlpha(1f);
                                Ui.hide(statusRow);
                                Toast.makeText(PreprocessActivity.this, R.string.error_no_text, Toast.LENGTH_LONG).show();
                                return;
                            }
                            Intent intent = new Intent(PreprocessActivity.this, ResultActivity.class);
                            intent.putExtra(ResultActivity.EXTRA_TEXT, text);
                            intent.putExtra(ResultActivity.EXTRA_DETECTED, auto.label);
                            startActivity(intent);
                            finish();
                        }
                    });
                } catch (final Throwable error) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            extract.setEnabled(true);
                            extract.setAlpha(1f);
                            Ui.hide(statusRow);
                            Toast.makeText(PreprocessActivity.this, R.string.error_generic, Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
    /** The selected model is not on the device: say plainly what an upload means, then do it. */
    private void askOnline(final String language) {
        String name = AutoLanguage.displayName(this, language);
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.online_title)
                .setMessage(getString(R.string.online_message, name))
                .setPositiveButton(R.string.online_confirm, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        runOnline();
                    }
                })
                .setNeutralButton(R.string.online_download, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        startActivity(new Intent(PreprocessActivity.this, LanguageActivity.class));
                    }
                })
                .setNegativeButton(R.string.online_cancel, null)
                .show();
    }

    private void runOnline() {
        final Bitmap input = working;
        if (input == null) {
            return;
        }
        Ui.show(statusRow);
        status.setText(R.string.online_working);
        extract.setEnabled(false);
        extract.setAlpha(0.5f);
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final OnlineOcr.Result result = OnlineOcr.recognize(input);
                    final String text = TextNormalizer.clean(result.text);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Ui.hide(statusRow);
                            extract.setEnabled(true);
                            extract.setAlpha(1f);
                            if (text.isEmpty()) {
                                Toast.makeText(PreprocessActivity.this, R.string.error_no_text,
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            Intent intent = new Intent(PreprocessActivity.this, ResultActivity.class);
                            intent.putExtra(ResultActivity.EXTRA_TEXT, text);
                            intent.putExtra(ResultActivity.EXTRA_DETECTED,
                                    getString(R.string.result_online_label));
                            intent.putExtra(ResultActivity.EXTRA_NOTICE, result.notice);
                            startActivity(intent);
                            finish();
                        }
                    });
                } catch (final Throwable error) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Ui.hide(statusRow);
                            extract.setEnabled(true);
                            extract.setAlpha(1f);
                            Toast.makeText(PreprocessActivity.this, R.string.online_failed,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        });
    }
}
