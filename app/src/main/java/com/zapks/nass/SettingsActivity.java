package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Settings: languages, appearance, updates, and what this build is. */
public class SettingsActivity extends Activity {

    private static final int REQUEST_APK = 4001;

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_settings);
        Ui.applyFonts(this, findViewById(android.R.id.content));
        BottomNav.bind(this, BottomNav.SETTINGS);

        findViewById(R.id.settings_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.settings_language).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, LanguageActivity.class));
            }
        });
        findViewById(R.id.settings_online).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new android.app.AlertDialog.Builder(SettingsActivity.this)
                        .setTitle(R.string.settings_online)
                        .setMessage(R.string.settings_online_message)
                        .setPositiveButton(R.string.settings_online_languages,
                                new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface dialog, int which) {
                                        startActivity(new Intent(SettingsActivity.this, LanguageActivity.class));
                                    }
                                })
                        .setNegativeButton(R.string.update_close, null)
                        .show();
            }
        });
        findViewById(R.id.settings_update).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkUpdate();
            }
        });
        TextView version = findViewById(R.id.about_version);
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = android.os.Build.VERSION.SDK_INT >= 28
                    ? info.getLongVersionCode()
                    : (long) info.versionCode;
            version.setText(getString(R.string.about_version, info.versionName, code));
        } catch (Exception e) {
            version.setText(R.string.app_name);
        }
    }

    /** Asks GitHub for the newest published release, then offers the download or a local file. */
    private void checkUpdate() {
        Toast.makeText(this, R.string.update_checking, Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String tag = null;
                String apk = null;
                try {
                    java.net.HttpURLConnection connection =
                            (java.net.HttpURLConnection) new java.net.URL(
                                    "https://api.github.com/repos/zapks-cloud/nass/releases/latest")
                                    .openConnection();
                    connection.setConnectTimeout(12_000);
                    connection.setReadTimeout(12_000);
                    connection.setRequestProperty("Accept", "application/vnd.github+json");
                    java.io.InputStream in = connection.getInputStream();
                    java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[16 * 1024];
                    int read;
                    while ((read = in.read(chunk)) != -1) {
                        buffer.write(chunk, 0, read);
                    }
                    in.close();
                    connection.disconnect();
                    org.json.JSONObject json =
                            new org.json.JSONObject(new String(buffer.toByteArray(), "UTF-8"));
                    tag = json.optString("tag_name", null);
                    org.json.JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            org.json.JSONObject asset = assets.getJSONObject(i);
                            String name = asset.optString("name", "");
                            if (name.endsWith(".apk")) {
                                apk = asset.optString("browser_download_url", null);
                                break;
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // Offline or GitHub unreachable: the local file route stays available.
                }
                final String latest = tag;
                final String download = apk;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        showUpdate(latest, download);
                    }
                });
            }
        }).start();
    }

    private void showUpdate(String latest, String download) {
        String mine = "";
        try {
            mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            mine = "";
        }
        String message;
        if (latest == null) {
            message = getString(R.string.update_offline);
        } else {
            String clean = latest.startsWith("v") ? latest.substring(1) : latest;
            message = clean.equals(mine)
                    ? getString(R.string.update_latest, mine)
                    : getString(R.string.update_available, clean, mine);
        }
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(R.string.settings_update);
        builder.setMessage(message + "\n\n" + getString(R.string.update_note));
        if (download != null) {
            builder.setPositiveButton(R.string.update_download, new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialog, int which) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(download)));
                }
            });
        }
        builder.setNeutralButton(R.string.update_from_file, new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                pickApk();
            }
        });
        builder.setNegativeButton(R.string.update_close, null);
        builder.show();
    }

    private void pickApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        startActivityForResult(intent, REQUEST_APK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_APK || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        try {
            Uri uri = data.getData();
            File target = new File(getCacheDir(), "update.apk");
            InputStream in = getContentResolver().openInputStream(uri);
            FileOutputStream out = new FileOutputStream(target);
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.close();
            in.close();
            if (target.length() < 100_000L) {
                Toast.makeText(this, R.string.update_bad_file, Toast.LENGTH_LONG).show();
                return;
            }
            Uri apk = FileProvider.getUriForFile(this, getPackageName() + ".files", target);
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(apk, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(install);
        } catch (Exception e) {
            Toast.makeText(this, R.string.update_no_installer, Toast.LENGTH_LONG).show();
        }
    }
}
