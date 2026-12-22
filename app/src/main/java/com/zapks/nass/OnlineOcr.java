package com.zapks.nass;

import android.graphics.Bitmap;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/**
 * Fallback OCR through OCR.space, used only when the reading model is not on the device and the
 * user has agreed to upload the image. It runs on the shared public demo key from their own
 * documentation, which is rate limited, so their notice comes back to the UI with the text.
 */
public final class OnlineOcr {

    public static final String ENDPOINT = "https://api.ocr.space/parse/image";
    public static final String DEMO_KEY = "helloworld";

    public static final class Result {
        public final String text;
        public final String notice;

        Result(String text, String notice) {
            this.text = text;
            this.notice = notice;
        }
    }

    private OnlineOcr() {
    }

    public static Result recognize(Bitmap bitmap) throws Exception {
        ByteArrayOutputStream image = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, image);
        String base64 = "data:image/jpeg;base64," + android.util.Base64.encodeToString(
                image.toByteArray(), android.util.Base64.NO_WRAP);
        String body = "apikey=" + URLEncoder.encode(DEMO_KEY, "UTF-8")
                + "&language=auto&OCREngine=2&isOverlayRequired=false&scale=true"
                + "&base64Image=" + URLEncoder.encode(base64, "UTF-8");

        HttpURLConnection connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
        connection.setConnectTimeout(20_000);
        connection.setReadTimeout(60_000);
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try {
            OutputStream out = connection.getOutputStream();
            out.write(body.getBytes("UTF-8"));
            out.close();
            int code = connection.getResponseCode();
            InputStream in = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (in == null) {
                throw new java.io.IOException("HTTP " + code);
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[16 * 1024];
            int read;
            while ((read = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            in.close();
            JSONObject json = new JSONObject(new String(buffer.toByteArray(), "UTF-8"));
            if (json.optBoolean("IsErroredOnProcessing", false)) {
                throw new java.io.IOException(json.optString("ErrorMessage", "online OCR failed"));
            }
            String text = "";
            JSONArray results = json.optJSONArray("ParsedResults");
            if (results != null && results.length() > 0) {
                text = results.getJSONObject(0).optString("ParsedText", "");
            }
            return new Result(text, json.optString("Notice", ""));
        } finally {
            connection.disconnect();
        }
    }
}
