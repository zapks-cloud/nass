package com.zapks.nass;

import android.graphics.Bitmap;

import com.googlecode.tesseract.android.TessBaseAPI;

import java.io.File;
import java.io.IOException;

/** Thin wrapper around Tesseract so the rest of the app never touches the engine directly. */
public final class OcrEngine {

    /** Arabic only for this first version; the English model is bundled for the language switch. */
    public static final String LANG_ARABIC = "ara";
    public static final String LANG_ENGLISH = "eng";
    public static final String LANG_BOTH = "ara+eng";

    private OcrEngine() {
    }

    public static String recognize(File appFilesDir, File tessdataDir, Bitmap bitmap, String language)
            throws IOException {
        TessBaseAPI api = new TessBaseAPI();
        // Tesseract looks for <datapath>/tessdata/<lang>.traineddata, so the app's files directory
        // is the expected data path; the tessdata directory itself is kept as a fallback.
        boolean ready = api.init(appFilesDir.getAbsolutePath(), language, TessBaseAPI.OEM_LSTM_ONLY);
        if (!ready) {
            ready = api.init(tessdataDir.getAbsolutePath(), language, TessBaseAPI.OEM_LSTM_ONLY);
        }
        if (!ready) {
            api.recycle();
            throw new IOException("tesseract init failed for " + language);
        }
        try {
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO);
            api.setImage(bitmap);
            String text = api.getUTF8Text();
            return text == null ? "" : text;
        } finally {
            api.recycle();
        }
    }
}
