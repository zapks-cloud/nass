package com.zapks.nass;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;

/** The preprocessing steps that run before OCR, each one optional and reversible. */
public final class ImageOps {

    private ImageOps() {
    }

    public static Bitmap grayscale(Bitmap source) {
        return filter(source, saturation(0f));
    }

    public static Bitmap contrast(Bitmap source, float amount) {
        ColorMatrix matrix = new ColorMatrix(new float[]{
                amount, 0, 0, 0, 12f * (1f - amount),
                0, amount, 0, 0, 12f * (1f - amount),
                0, 0, amount, 0, 12f * (1f - amount),
                0, 0, 0, 1, 0});
        return filter(source, matrix);
    }

    public static Bitmap upscaleIfSmall(Bitmap source, int minSide) {
        int longest = Math.max(source.getWidth(), source.getHeight());
        if (longest >= minSide) {
            return source;
        }
        float scale = minSide / (float) longest;
        Bitmap scaled = Bitmap.createScaledBitmap(source,
                Math.round(source.getWidth() * scale), Math.round(source.getHeight() * scale), true);
        return scaled;
    }

    /**
     * Straightens a small skew: tries angles between -8 and 8 degrees and keeps the one whose
     * horizontal projection has the sharpest peaks, which is what a page of text looks like.
     */
    public static Bitmap deskew(Bitmap source) {
        int longest = Math.max(source.getWidth(), source.getHeight());
        if (longest < 120) {
            return source;
        }
        float scale = Math.min(1f, 700f / longest);
        Bitmap small = Bitmap.createScaledBitmap(source,
                Math.max(1, Math.round(source.getWidth() * scale)),
                Math.max(1, Math.round(source.getHeight() * scale)), true);
        Bitmap gray = grayscale(small);
        int bestAngle = 0;
        double bestScore = score(gray);
        for (int angle = -8; angle <= 8; angle += 2) {
            if (angle == 0) {
                continue;
            }
            Bitmap rotated = rotate(gray, angle);
            double current = score(rotated);
            if (current > bestScore) {
                bestScore = current;
                bestAngle = angle;
            }
            rotated.recycle();
        }
        if (bestAngle == 0) {
            return source;
        }
        Bitmap result = rotate(source, bestAngle);
        return result;
    }

    public static Bitmap rotate(Bitmap source, float degrees) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        Bitmap rotated = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
        return rotated;
    }

    private static double score(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] row = new int[width];
        double total = 0;
        for (int y = 0; y < height; y++) {
            bitmap.getPixels(row, 0, width, 0, y, width, 1);
            long sum = 0;
            for (int x = 0; x < width; x++) {
                int pixel = row[x];
                int value = (pixel & 0xFF);
                sum += 255 - value;
            }
            total += (double) sum * sum;
        }
        return total;
    }

    private static ColorMatrix saturation(float value) {
        ColorMatrix matrix = new ColorMatrix();
        matrix.setSaturation(value);
        return matrix;
    }

    private static Bitmap filter(Bitmap source, ColorMatrix matrix) {
        Bitmap out = Bitmap.createBitmap(source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(matrix));
        canvas.drawBitmap(source, 0, 0, paint);
        return out;
    }
}
