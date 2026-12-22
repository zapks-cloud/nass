package com.zapks.nass;

import android.content.Context;
import android.graphics.Bitmap;

import com.googlecode.tesseract.android.TessBaseAPI;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * On-device language detection. OSD names the script, the app maps it to a Tesseract model,
 * and a page that mixes scripts is read band by band with the model each band needs.
 */
public final class AutoLanguage {

    public static final class Result {
        public final String text;
        public final String language;
        public final String label;

        Result(String text, String language, String label) {
            this.text = text;
            this.language = language;
            this.label = label;
        }
    }

    private AutoLanguage() {
    }

    public static boolean osdReady(Context context) {
        return LanguageStore.installed(context, "osd");
    }

    public static Result recognize(Context context, File tessdata, Bitmap bitmap, String selected)
            throws Exception {
        String primary = selected.split("\\+")[0];
        String pageLanguage = primary;
        if (osdReady(context)) {
            String script = script(tessdata, bitmap);
            String mapped = languageFor(script);
            if (mapped != null && LanguageStore.installed(context, mapped)) {
                pageLanguage = mapped;
            }
        }
        if (!LanguageStore.installed(context, pageLanguage)) {
            throw new MissingModelException(pageLanguage);
        }
        Set<String> used = new LinkedHashSet<>();
        StringBuilder text = new StringBuilder();
        if (osdReady(context) && bitmap.getHeight() > 240) {
            int bands = 3;
            int step = bitmap.getHeight() / bands;
            for (int i = 0; i < bands; i++) {
                int top = i * step;
                int height = (i == bands - 1) ? bitmap.getHeight() - top : step;
                if (height < 40) {
                    continue;
                }
                Bitmap band = Bitmap.createBitmap(bitmap, 0, top, bitmap.getWidth(), height);
                String bandLanguage = languageFor(script(tessdata, band));
                if (bandLanguage == null || !LanguageStore.installed(context, bandLanguage)) {
                    bandLanguage = pageLanguage;
                }
                used.add(bandLanguage);
                text.append(OcrEngine.recognize(context.getFilesDir(), tessdata, band, bandLanguage));
                text.append("\n");
                band.recycle();
            }
        } else {
            used.add(pageLanguage);
            text.append(OcrEngine.recognize(context.getFilesDir(), tessdata, bitmap, pageLanguage));
        }
        return new Result(text.toString(), pageLanguage, label(context, used));
    }

    private static String label(Context context, Set<String> languages) {
        List<String> names = new ArrayList<>();
        for (String code : languages) {
            names.add(displayName(context, code));
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                builder.append(" + ");
            }
            builder.append(names.get(i));
        }
        return builder.toString();
    }

    public static String displayName(Context context, String code) {
        for (LanguageStore.Lang lang : LanguageStore.catalog(context)) {
            if (lang.code.equals(code)) {
                return lang.name;
            }
        }
        return code;
    }

    private static String script(File tessdata, Bitmap bitmap) {
        TessBaseAPI api = new TessBaseAPI();
        try {
            if (!api.init(tessdata.getAbsolutePath(), "osd", TessBaseAPI.OEM_TESSERACT_ONLY)) {
                return null;
            }
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO_OSD);
            api.setImage(bitmap);
            String text = api.getUTF8Text();
            if (text == null) {
                return null;
            }
            String first = text.trim().split("\n")[0].trim();
            return first.isEmpty() ? null : first;
        } catch (Throwable ignored) {
            return null;
        } finally {
            api.recycle();
        }
    }

    public static String languageFor(String script) {
        if (script == null) {
            return null;
        }
        String value = script.toLowerCase(java.util.Locale.US);
        if (value.contains("arabic")) {
            return "ara";
        }
        if (value.contains("latin")) {
            return "eng";
        }
        if (value.contains("cyrillic")) {
            return "rus";
        }
        if (value.contains("han") || value.contains("chinese")) {
            return "chi_sim";
        }
        if (value.contains("japanese")) {
            return "jpn";
        }
        if (value.contains("korean") || value.contains("hangul")) {
            return "kor";
        }
        if (value.contains("devanagari")) {
            return "hin";
        }
        if (value.contains("hebrew")) {
            return "heb";
        }
        if (value.contains("greek")) {
            return "ell";
        }
        if (value.contains("thai")) {
            return "tha";
        }
        if (value.contains("bengali")) {
            return "ben";
        }
        if (value.contains("tamil")) {
            return "tam";
        }
        if (value.contains("georgian")) {
            return "kat";
        }
        if (value.contains("armenian")) {
            return "hye";
        }
        return null;
    }

    public static final class MissingModelException extends Exception {
        public final String language;

        MissingModelException(String language) {
            super("model not installed: " + language);
            this.language = language;
        }
    }
}
