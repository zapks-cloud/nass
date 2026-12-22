package com.zapks.nass;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.zapks.nass.data.NassDatabase;
import com.zapks.nass.data.ScanRecord;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Result screen: editable text with copy, share and save as a text file. */
public class ResultActivity extends Activity {

    public static final String EXTRA_TEXT = "text";
    public static final String EXTRA_DETECTED = "detected";
    public static final String EXTRA_NOTICE = "notice";

    private EditText text;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_result);
        Ui.applyFonts(this, findViewById(android.R.id.content));

        text = findViewById(R.id.result_edit);
        String incoming = getIntent().getStringExtra(EXTRA_TEXT);
        if (incoming != null) {
            text.setText(incoming);
        }
        TextView counter = findViewById(R.id.result_count);
        TextView detected = findViewById(R.id.result_detected);
        if (detected != null) {
            String label = getIntent().getStringExtra(EXTRA_DETECTED);
            String notice = getIntent().getStringExtra(EXTRA_NOTICE);
            if (label != null && !label.isEmpty()) {
                detected.setText(getString(R.string.result_detected, label)
                        + (notice == null || notice.isEmpty() ? "" : "\n" + notice));
                detected.setVisibility(View.VISIBLE);
            }
        }
        counter.setText(String.format(Locale.US, "%d", incoming == null ? 0 : incoming.length()));

        if (incoming != null && !incoming.isEmpty()) {
            final String stored = incoming;
            final int words = TextNormalizer.countWords(stored);
            worker.execute(new Runnable() {
                @Override
                public void run() {
                    NassDatabase.get(ResultActivity.this).scans().insert(
                            new ScanRecord(System.currentTimeMillis(), stored, words,
                                    getSharedPreferences("nass_stats", MODE_PRIVATE)
                                            .getString("lang", OcrEngine.LANG_ARABIC)));
                }
            });
        }

        findViewById(R.id.result_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.result_copy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy();
            }
        });
        findViewById(R.id.result_share).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                share();
            }
        });
        findViewById(R.id.result_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
    }

    private String current() {
        return text.getText() == null ? "" : text.getText().toString();
    }

    private void copy() {
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager != null) {
            manager.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), current()));
            Toast.makeText(this, R.string.result_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void share() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, current());
        startActivity(Intent.createChooser(intent, getString(R.string.result_share)));
    }

    private void save() {
        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            if (dir == null) {
                dir = getFilesDir();
            }
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IllegalStateException("no directory");
            }
            File out = new File(dir, "nass-" + System.currentTimeMillis() + ".txt");
            FileOutputStream stream = new FileOutputStream(out);
            stream.write(current().getBytes("UTF-8"));
            stream.close();
            Toast.makeText(this, getString(R.string.result_saved) + "\n" + out.getName(),
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_generic, Toast.LENGTH_LONG).show();
        }
    }
}
