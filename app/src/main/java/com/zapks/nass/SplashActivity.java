package com.zapks.nass;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * First screen: brand mark, app name and a single promise line.
 * A splash is a product requirement here, so the Android 12 guidance is overridden on purpose.
 * Advances to {@link MainActivity} once the short reveal finishes.
 */
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends Activity {

    private static final long HOLD_MS = 1150L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable advance = new Runnable() {
        @Override
        public void run() {
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }
    };

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(Appearance.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_splash);
        Ui.applyFonts(this, findViewById(R.id.splash_root));

        View logo = findViewById(R.id.splash_logo);
        View title = findViewById(R.id.splash_title);
        View subtitle = findViewById(R.id.splash_subtitle);
        reveal(logo, 0);
        reveal(title, 120);
        reveal(subtitle, 240);

        handler.postDelayed(advance, HOLD_MS);
    }

    private void reveal(View view, long delay) {
        view.setAlpha(0f);
        view.setTranslationY(dp(14));
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private float dp(int value) {
        return value * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(advance);
        super.onDestroy();
    }
}
