package com.zapks.nass;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.util.DisplayMetrics;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** Renders the real layouts to PNG so the screens can be reviewed without a device. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33)
public class ScreenshotTest {

    private void render(String name) throws Exception {
        render(name, MainActivity.class, false);
    }

    private void render(String name, Class<? extends Activity> screen) throws Exception {
        render(name, screen, false);
    }

    private void render(String name, Class<? extends Activity> screen, boolean scrollToEnd) throws Exception {
        renderExisting(name, Robolectric.buildActivity(screen).setup().get(), scrollToEnd);
    }

    private java.io.File sampleImage() throws Exception {
        java.io.File file = new java.io.File(RuntimeEnvironment.getApplication().getCacheDir(), "sample.jpg");
        Bitmap bitmap = Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFFF7F3FF);
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setColor(0xFF1B1B2F);
        paint.setTextSize(48);
        canvas.drawText("نصّ — صفحة تجريبية", 60, 200, paint);
        canvas.drawText("اختبار القص والتدوير", 60, 320, paint);
        canvas.drawRect(60, 400, 840, 1000, paint);
        FileOutputStream out = new FileOutputStream(file);
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
        out.close();
        return file;
    }

    private Activity start(Class<? extends Activity> screen, android.content.Intent intent) {
        return Robolectric.buildActivity(screen, intent).setup().get();
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-xxhdpi")
    public void camera411() throws Exception {
        renderExisting("camera-411dp", start(CameraActivity.class, new android.content.Intent()), false);
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-night-xxhdpi")
    public void camera411Dark() throws Exception {
        renderExisting("camera-411dp-dark", start(CameraActivity.class, new android.content.Intent()), false);
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-xxhdpi")
    public void crop411() throws Exception {
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra(CropActivity.EXTRA_PATH, sampleImage().getAbsolutePath());
        renderExisting("crop-411dp", start(CropActivity.class, intent), false);
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-xxhdpi")
    public void preprocess411() throws Exception {
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra(CropActivity.EXTRA_PATH, sampleImage().getAbsolutePath());
        renderExisting("preprocess-411dp", start(PreprocessActivity.class, intent), false);
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-xxhdpi")
    public void result411() throws Exception {
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra(ResultActivity.EXTRA_TEXT, "هذا اختبار لاستخراج النص العربي من صورة.\nالتطبيق يعمل بلا إنترنت على الجهاز.\nرقم الطلب: 4821");
        renderExisting("result-411dp", start(ResultActivity.class, intent), false);
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-night-xxhdpi")
    public void result411Dark() throws Exception {
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra(ResultActivity.EXTRA_TEXT, "هذا اختبار لاستخراج النص العربي من صورة.\nالتطبيق يعمل بلا إنترنت على الجهاز.");
        renderExisting("result-411dp-dark", start(ResultActivity.class, intent), false);
    }

    /** Every new screen at the three widths, at 1.3x font, and in dark mode. */
    @Test
    public void allScreensAllSizes() throws Exception {
        String[] sizes = {"w320dp-h640dp-xhdpi", "w360dp-h740dp-xhdpi", "w411dp-h867dp-xxhdpi"};
        String[] modes = {Appearance.DARK, Appearance.LIGHT};
        for (String mode : modes) {
            setAppearance(mode);
            String modeTag = Appearance.DARK.equals(mode) ? "dark" : "light";
            for (String qualifiers : sizes) {
                RuntimeEnvironment.setQualifiers(qualifiers);
                String tag = qualifiers.substring(0, qualifiers.indexOf('-')) + "-" + modeTag;
                capture("home", MainActivity.class, new android.content.Intent(), tag);
                capture("camera", CameraActivity.class, new android.content.Intent(), tag);
                capture("crop", CropActivity.class, imageIntent(), tag);
                capture("preprocess", PreprocessActivity.class, imageIntent(), tag);
                capture("result", ResultActivity.class, textIntent(), tag);
                capture("history", HistoryActivity.class, new android.content.Intent(), tag);
                capture("language", LanguageActivity.class, new android.content.Intent(), tag);
                capture("settings", SettingsActivity.class, new android.content.Intent(), tag);
            }
        }
        setAppearance(Appearance.DARK);
        RuntimeEnvironment.setQualifiers("w360dp-h740dp-xhdpi");
        scaled(1.3f);
        capture("home", MainActivity.class, new android.content.Intent(), "360dp-font130");
        capture("camera", CameraActivity.class, new android.content.Intent(), "360dp-font130");
        capture("crop", CropActivity.class, imageIntent(), "360dp-font130");
        capture("preprocess", PreprocessActivity.class, imageIntent(), "360dp-font130");
        capture("result", ResultActivity.class, textIntent(), "360dp-font130");
        capture("history", HistoryActivity.class, new android.content.Intent(), "360dp-font130");
        capture("language", LanguageActivity.class, new android.content.Intent(), "360dp-font130");
        capture("settings", SettingsActivity.class, new android.content.Intent(), "360dp-font130");
    }

    @org.junit.Test
    public void navBarRenders() throws Exception {
        setAppearance(Appearance.DARK);
        RuntimeEnvironment.setQualifiers("w411dp-h867dp-xxhdpi");
        capture("nav-home", MainActivity.class, new android.content.Intent(), "411dp-dark");
        capture("nav-history", HistoryActivity.class, new android.content.Intent(), "411dp-dark");
        capture("nav-language", LanguageActivity.class, new android.content.Intent(), "411dp-dark");
        capture("nav-settings", SettingsActivity.class, new android.content.Intent(), "411dp-dark");
        setAppearance(Appearance.LIGHT);
        capture("nav-home", MainActivity.class, new android.content.Intent(), "411dp-light");
        capture("nav-settings", SettingsActivity.class, new android.content.Intent(), "411dp-light");
        setAppearance(Appearance.DARK);
    }

    @org.junit.Test
    public void onlineLabelRender() throws Exception {
        setAppearance(Appearance.DARK);
        RuntimeEnvironment.setQualifiers("w411dp-h867dp-xxhdpi");
        android.content.Intent online = new android.content.Intent();
        online.putExtra(ResultActivity.EXTRA_TEXT, "نص تجريبي من قراءة أونلاين\nSolar cell article");
        online.putExtra(ResultActivity.EXTRA_DETECTED,
                RuntimeEnvironment.getApplication().getString(R.string.result_online_label));
        online.putExtra(ResultActivity.EXTRA_NOTICE,
                "This result was produced with the shared 'helloworld' demo key, which is rate limited and for testing only.");
        capture("result-online", ResultActivity.class, online, "411dp-dark");
        setAppearance(Appearance.LIGHT);
        capture("settings-online", SettingsActivity.class, new android.content.Intent(), "411dp-light");
        setAppearance(Appearance.DARK);
    }

    private void setAppearance(String mode) {
        RuntimeEnvironment.getApplication()
                .getSharedPreferences(Appearance.PREFS, android.content.Context.MODE_PRIVATE)
                .edit().putString(Appearance.KEY, mode).commit();
    }

    private android.content.Intent imageIntent() throws Exception {
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra(CropActivity.EXTRA_PATH, sampleImage().getAbsolutePath());
        return intent;
    }

    private android.content.Intent textIntent() {
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra(ResultActivity.EXTRA_TEXT,
                "هذا اختبار لاستخراج النص العربي من صورة.\nالتطبيق يعمل بلا إنترنت على الجهاز.\nرقم الطلب: 4821");
        return intent;
    }

    private void capture(String name, Class<? extends Activity> screen,
                         android.content.Intent intent, String tag) throws Exception {
        renderExisting(name + "-" + tag, Robolectric.buildActivity(screen, intent).setup().get(), false);
    }

    private void renderExisting(String name, Activity activity, boolean scrollToEnd) throws Exception {
        View root = activity.getWindow().getDecorView();
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int width = dm.widthPixels;
        int height = dm.heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        if (scrollToEnd) {
            View scroll = activity.findViewById(R.id.main_root);
            if (scroll instanceof android.widget.ScrollView) {
                android.widget.ScrollView view = (android.widget.ScrollView) scroll;
                view.fullScroll(View.FOCUS_DOWN);
                root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, width, height);
            }
        }
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        root.draw(canvas);
        File out = new File("/downloads/" + name + ".png");
        FileOutputStream stream = new FileOutputStream(out);
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        stream.close();
        System.out.println("rendered " + out + " " + width + "x" + height);
    }

    private void scaled(float scale) {
        Configuration configuration = new Configuration(
                RuntimeEnvironment.getApplication().getResources().getConfiguration());
        configuration.fontScale = scale;
        RuntimeEnvironment.getApplication().getResources().updateConfiguration(configuration, null);
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    public void home320() throws Exception {
        render("home-320dp");
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    public void home320ScrolledToEnd() throws Exception {
        render("home-320dp-bottom", MainActivity.class, true);
    }

    /** Layout proof for the stage-three floating nav: the last card must clear it at 320dp. */
    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    public void home320WithNavScrolledToEnd() throws Exception {
        Activity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        activity.findViewById(R.id.nav_bar).setVisibility(View.VISIBLE);
        View scroll = activity.findViewById(R.id.main_root);
        scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(), scroll.getPaddingRight(), 276);
        renderExisting("home-320dp-with-nav-bottom", activity, true);
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    public void home360() throws Exception {
        render("home-360dp");
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-xxhdpi")
    public void splash411() throws Exception {
        render("splash-411dp", SplashActivity.class);
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-xxhdpi")
    public void home411() throws Exception {
        render("home-411dp");
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    public void home360LargeFont() throws Exception {
        scaled(1.3f);
        render("home-360dp-font130");
    }

    @Test
    @Config(qualifiers = "w411dp-h867dp-night-xxhdpi")
    public void home411Dark() throws Exception {
        render("home-411dp-dark");
    }
}
