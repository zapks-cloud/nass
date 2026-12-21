package com.zapks.nass;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** The traineddata catalogue and the on-device language files. */
public final class LanguageStore {

    /** Pinned source: tesseract-ocr/tessdata_best, Apache License 2.0. */
    public static final String SOURCE_BASE =
            "https://raw.githubusercontent.com/tesseract-ocr/tessdata_best/main/";
    public static final String BUNDLED = "ara";

    public static final class Lang {
        public final String code;
        public final String name;
        public final long size;

        Lang(String code, String name, long size) {
            this.code = code;
            this.name = name;
            this.size = size;
        }
    }

    private LanguageStore() {
    }

    public static File dir(Context context) {
        File dir = new File(context.getApplicationContext().getFilesDir(), "tessdata");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File file(Context context, String code) {
        return new File(dir(context), code + ".traineddata");
    }

    public static boolean installed(Context context, String code) {
        File file = file(context, code);
        return file.exists() && file.length() > 100_000L;
    }

    public static List<Lang> catalog(Context context) {
        List<Lang> list = new ArrayList<>();
        try {
            InputStream in = context.getAssets().open("languages.json");
            byte[] buffer = new byte[(int) in.available()];
            int read = 0;
            while (read < buffer.length) {
                int step = in.read(buffer, read, buffer.length - read);
                if (step < 0) {
                    break;
                }
                read += step;
            }
            in.close();
            JSONArray array = new JSONArray(new String(buffer, 0, read, "UTF-8"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject row = array.getJSONObject(i);
                list.add(new Lang(row.getString("code"), row.getString("name"), row.getLong("size")));
            }
        } catch (Exception ignored) {
            // A broken catalogue leaves the bundled language usable.
        }
        return list;
    }

    public static String humanSize(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        return Math.max(1, Math.round(bytes / 1024.0)) + " KB";
    }

    /** Downloads one language into the app's tessdata directory. Returns false when cancelled. */
    public static boolean download(Context context, String code, Progress progress, Cancel cancel)
            throws Exception {
        File target = file(context, code);
        File temp = new File(dir(context), code + ".part");
        HttpURLConnection connection = (HttpURLConnection) new URL(SOURCE_BASE + code + ".traineddata")
                .openConnection();
        connection.setConnectTimeout(20_000);
        connection.setReadTimeout(30_000);
        connection.setInstanceFollowRedirects(true);
        try {
            connection.connect();
            if (connection.getResponseCode() != 200) {
                throw new java.io.IOException("HTTP " + connection.getResponseCode());
            }
            long total = connection.getContentLength();
            InputStream in = connection.getInputStream();
            OutputStream out = new FileOutputStream(temp);
            byte[] buffer = new byte[64 * 1024];
            long done = 0;
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (cancel.isCancelled()) {
                    out.close();
                    in.close();
                    temp.delete();
                    return false;
                }
                out.write(buffer, 0, read);
                done += read;
                if (progress != null) {
                    progress.onProgress(done, total);
                }
            }
            out.close();
            in.close();
        } finally {
            connection.disconnect();
        }
        if (temp.length() < 100_000L) {
            temp.delete();
            throw new java.io.IOException("short file");
        }
        if (target.exists() && !target.delete()) {
            temp.delete();
            throw new java.io.IOException("cannot replace " + code);
        }
        if (!temp.renameTo(target)) {
            temp.delete();
            throw new java.io.IOException("cannot save " + code);
        }
        return true;
    }

    public interface Progress {
        void onProgress(long done, long total);
    }

    public interface Cancel {
        boolean isCancelled();
    }
}
