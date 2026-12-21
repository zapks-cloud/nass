package com.zapks.nass;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

/** Crop and rotate before reading: the paper edges decide the quality of everything after. */
public class CropActivity extends Activity {

    public static final String EXTRA_PATH = "path";

    private ImageView image;
    private CropOverlayView overlay;
    private Bitmap bitmap;
    private File source;

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_crop);
        Ui.applyFonts(this, findViewById(android.R.id.content));

        image = findViewById(R.id.crop_image);
        overlay = findViewById(R.id.crop_overlay);

        String path = getIntent().getStringExtra(EXTRA_PATH);
        if (path == null) {
            finish();
            return;
        }
        source = new File(path);
        try {
            bitmap = ImageLoader.loadFile(this, source, 2600);
        } catch (Exception e) {
            bitmap = null;
        }
        if (bitmap == null) {
            Toast.makeText(this, R.string.crop_failed, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        image.setImageBitmap(bitmap);

        image.post(new Runnable() {
            @Override
            public void run() {
                overlay.setImageBounds(displayBounds());
            }
        });

        findViewById(R.id.crop_rotate).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rotate();
            }
        });
        findViewById(R.id.crop_reset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                overlay.reset();
            }
        });
        findViewById(R.id.crop_next).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                next();
            }
        });
        findViewById(R.id.crop_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private RectF displayBounds() {
        float viewWidth = image.getWidth();
        float viewHeight = image.getHeight();
        float scale = Math.min(viewWidth / bitmap.getWidth(), viewHeight / bitmap.getHeight());
        float width = bitmap.getWidth() * scale;
        float height = bitmap.getHeight() * scale;
        float left = (viewWidth - width) / 2f;
        float top = (viewHeight - height) / 2f;
        return new RectF(left, top, left + width, top + height);
    }

    private void rotate() {
        Matrix matrix = new Matrix();
        matrix.postRotate(90);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) {
            bitmap.recycle();
        }
        bitmap = rotated;
        image.setImageBitmap(bitmap);
        image.post(new Runnable() {
            @Override
            public void run() {
                overlay.reset();
                overlay.setImageBounds(displayBounds());
            }
        });
    }

    private void next() {
        RectF box = overlay.getCrop();
        RectF bounds = displayBounds();
        if (box.isEmpty() || bounds.width() <= 0) {
            return;
        }
        float scale = bitmap.getWidth() / bounds.width();
        int left = Math.max(0, Math.round((box.left - bounds.left) * scale));
        int top = Math.max(0, Math.round((box.top - bounds.top) * scale));
        int width = Math.min(bitmap.getWidth() - left, Math.round(box.width() * scale));
        int height = Math.min(bitmap.getHeight() - top, Math.round(box.height() * scale));
        if (width < 16 || height < 16) {
            return;
        }
        try {
            Bitmap cropped = Bitmap.createBitmap(bitmap, left, top, width, height);
            File out = new File(getCacheDir(), "crop_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream stream = new FileOutputStream(out);
            cropped.compress(Bitmap.CompressFormat.JPEG, 95, stream);
            stream.close();
            cropped.recycle();
            Intent intent = new Intent(this, PreprocessActivity.class);
            intent.putExtra(EXTRA_PATH, out.getAbsolutePath());
            startActivity(intent);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, R.string.crop_failed, Toast.LENGTH_LONG).show();
        }
    }
}
