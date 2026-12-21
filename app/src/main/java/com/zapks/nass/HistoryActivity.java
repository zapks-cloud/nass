package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zapks.nass.data.NassDatabase;
import com.zapks.nass.data.ScanRecord;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Local history: search, open and delete. Everything stays on the device. */
public class HistoryActivity extends Activity {

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    private LinearLayout list;
    private TextView empty;
    private String query = "";

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_history);
        Ui.applyFonts(this, findViewById(android.R.id.content));
        BottomNav.bind(this, BottomNav.HISTORY);

        list = findViewById(R.id.history_list);
        empty = findViewById(R.id.history_empty);
        EditText search = findViewById(R.id.history_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s == null ? "" : s.toString().trim();
                load();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        findViewById(R.id.history_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        worker.execute(new Runnable() {
            @Override
            public void run() {
                List<ScanRecord> records = query.isEmpty()
                        ? NassDatabase.get(HistoryActivity.this).scans().all()
                        : NassDatabase.get(HistoryActivity.this).scans().search(query);
                final List<ScanRecord> ready = records;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        render(ready);
                    }
                });
            }
        });
    }

    private void render(List<ScanRecord> records) {
        list.removeAllViews();
        if (records.isEmpty()) {
            Ui.show(empty);
            return;
        }
        Ui.hide(empty);
        SimpleDateFormat format = new SimpleDateFormat("d MMM · HH:mm", new Locale("ar"));
        for (final ScanRecord record : records) {
            View row = getLayoutInflater().inflate(R.layout.item_scan, list, false);
            TextView title = row.findViewById(R.id.item_title);
            TextView meta = row.findViewById(R.id.item_meta);
            String firstLine = record.text == null ? "" : record.text.trim();
            int newline = firstLine.indexOf('\n');
            if (newline > 0) {
                firstLine = firstLine.substring(0, newline);
            }
            title.setText(firstLine.isEmpty() ? getString(R.string.result_title_screen) : firstLine);
            meta.setText(String.format(Locale.US, "%s · %d", format.format(new Date(record.createdAt)), record.words));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(HistoryActivity.this, ResultActivity.class);
                    intent.putExtra(ResultActivity.EXTRA_TEXT, record.text);
                    startActivity(intent);
                }
            });
            row.findViewById(R.id.item_delete).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    delete(record.id);
                }
            });
            list.addView(row);
        }
    }

    private void delete(final long id) {
        worker.execute(new Runnable() {
            @Override
            public void run() {
                NassDatabase.get(HistoryActivity.this).scans().delete(id);
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        load();
                    }
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
