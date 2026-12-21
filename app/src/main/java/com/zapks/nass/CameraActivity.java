package com.zapks.nass;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Camera screen: preview, document guide, one shutter. A capture goes straight to crop. */
public class CameraActivity extends Activity implements LifecycleOwner {

    private static final int REQUEST_CAMERA = 2001;

    private final LifecycleRegistry lifecycle = new LifecycleRegistry(this);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private PreviewView previewView;
    private TextView shutter;
    private View permissionCard;
    private ImageCapture imageCapture;
    private ProcessCameraProvider provider;
    private boolean capturing;

    @Override
    public Lifecycle getLifecycle() {
        return lifecycle;
    }

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_camera);
        Ui.applyFonts(this, findViewById(android.R.id.content));

        previewView = findViewById(R.id.preview);
        shutter = findViewById(R.id.shutter);
        permissionCard = findViewById(R.id.permission_card);

        findViewById(R.id.camera_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        shutter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                capture();
            }
        });
        findViewById(R.id.camera_grant).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
            }
        });
        findViewById(R.id.camera_gallery).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        lifecycle.setCurrentState(Lifecycle.State.STARTED);
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            showPermission();
        }
    }

    @Override
    protected void onStop() {
        if (provider != null) {
            provider.unbindAll();
        }
        lifecycle.setCurrentState(Lifecycle.State.CREATED);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        lifecycle.setCurrentState(Lifecycle.State.DESTROYED);
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != REQUEST_CAMERA) {
            return;
        }
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            Ui.hide(permissionCard);
            startCamera();
        } else {
            showPermission();
        }
    }

    private void showPermission() {
        Ui.show(permissionCard);
        shutter.setEnabled(false);
        shutter.setAlpha(0.4f);
    }

    private void startCamera() {
        final com.google.common.util.concurrent.ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(this);
        future.addListener(new Runnable() {
            @Override
            public void run() {
                try {
                    provider = future.get();
                    Preview preview = new Preview.Builder().build();
                    preview.setSurfaceProvider(previewView.getSurfaceProvider());
                    imageCapture = new ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build();
                    provider.unbindAll();
                    provider.bindToLifecycle(CameraActivity.this,
                            CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture);
                    Ui.hide(permissionCard);
                    shutter.setEnabled(true);
                    shutter.setAlpha(1f);
                } catch (Exception e) {
                    Toast.makeText(CameraActivity.this, R.string.camera_failed, Toast.LENGTH_LONG).show();
                }
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(this));
    }

    private void capture() {
        if (imageCapture == null || capturing) {
            return;
        }
        capturing = true;
        shutter.setAlpha(0.5f);
        final File file = new File(getCacheDir(), "capture_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(file).build();
        imageCapture.takePicture(options, io, new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(ImageCapture.OutputFileResults results) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        capturing = false;
                        shutter.setAlpha(1f);
                        Intent intent = new Intent(CameraActivity.this, CropActivity.class);
                        intent.putExtra(CropActivity.EXTRA_PATH, file.getAbsolutePath());
                        startActivity(intent);
                    }
                });
            }

            @Override
            public void onError(ImageCaptureException error) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        capturing = false;
                        shutter.setAlpha(1f);
                        Toast.makeText(CameraActivity.this, R.string.camera_failed, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}
