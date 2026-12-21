package com.zapks.nass;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Copies the bundled traineddata files from assets into getFilesDir()/tessdata on first run.
 * Tesseract can only read from a real directory, never from the APK asset stream.
 */
public final class TessDataInstaller {

    /** Bump when the bundled files change so installed copies are refreshed. */
    private static final String VERSION = "tessdata_best_2024_ar";

    private static final String[] FILES = {"ara.traineddata"};

    private static final Object LOCK = new Object();

    private TessDataInstaller() {
    }

    public static File ensure(Context context) throws IOException {
        Context app = context.getApplicationContext();
        File dir = new File(app.getFilesDir(), "tessdata");
        synchronized (LOCK) {
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IOException("tessdata directory could not be created");
            }
            File stamp = new File(dir, ".bundle");
            boolean ready = VERSION.equals(readStamp(stamp));
            if (ready) {
                for (String name : FILES) {
                    if (!new File(dir, name).isFile()) {
                        ready = false;
                        break;
                    }
                }
            }
            if (!ready) {
                for (String name : FILES) {
                    copy(app, "tessdata/" + name, new File(dir, name));
                }
                writeStamp(stamp);
            }
        }
        return dir;
    }

    /** True when the English model has been imported by the user. */
    public static boolean hasEnglish(Context context) {
        File file = new File(new File(context.getApplicationContext().getFilesDir(), "tessdata"), "eng.traineddata");
        return file.isFile() && file.length() > 1_000_000L;
    }

    /** Copies a user-picked eng.traineddata into the app's tessdata directory. */
    public static void installEnglish(Context context, InputStream in) throws IOException {
        if (in == null) {
            throw new IOException("empty stream");
        }
        File dir = new File(context.getApplicationContext().getFilesDir(), "tessdata");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("tessdata directory could not be created");
        }
        File target = new File(dir, "eng.traineddata");
        File temp = new File(dir, "eng.traineddata.part");
        OutputStream out = new FileOutputStream(temp);
        long total = 0;
        try {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                total += read;
            }
            out.flush();
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
        if (total < 1_000_000L) {
            temp.delete();
            throw new IOException("file is not an English model");
        }
        if (target.exists() && !target.delete()) {
            throw new IOException("stale English model could not be replaced");
        }
        if (!temp.renameTo(target)) {
            throw new IOException("English model could not be installed");
        }
    }

    private static void copy(Context context, String assetName, File target) throws IOException {
        File temp = new File(target.getParentFile(), target.getName() + ".part");
        InputStream in = null;
        OutputStream out = null;
        try {
            in = context.getAssets().open(assetName);
            out = new FileOutputStream(temp);
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
        if (target.exists() && !target.delete()) {
            throw new IOException("stale file could not be replaced: " + target.getName());
        }
        if (!temp.renameTo(target)) {
            throw new IOException("traineddata could not be installed: " + target.getName());
        }
    }

    private static String readStamp(File stamp) {
        if (!stamp.isFile()) {
            return "";
        }
        try {
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(new java.io.FileInputStream(stamp), "UTF-8"));
            try {
                String line = reader.readLine();
                return line == null ? "" : line.trim();
            } finally {
                reader.close();
            }
        } catch (IOException e) {
            return "";
        }
    }

    private static void writeStamp(File stamp) {
        try {
            OutputStream out = new FileOutputStream(stamp);
            try {
                out.write(VERSION.getBytes("UTF-8"));
                out.flush();
            } finally {
                out.close();
            }
        } catch (IOException ignored) {
            // A missing stamp only costs one extra copy on the next launch.
        }
    }

    private static void closeQuietly(java.io.Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ignored) {
            }
        }
    }
}
