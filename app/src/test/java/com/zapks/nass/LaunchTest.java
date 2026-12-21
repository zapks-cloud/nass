package com.zapks.nass;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;

/** Smoke test: the screens must inflate and the bundled model must install, without a device. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class LaunchTest {

    @Test
    public void splashInflates() {
        Activity activity = Robolectric.buildActivity(SplashActivity.class).create().get();
        assertNotNull(activity.findViewById(R.id.splash_logo));
        assertNotNull(activity.findViewById(R.id.splash_title));
    }

    @Test
    public void mainInflatesWithHiddenPanels() {
        Activity activity = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        assertNotNull(activity.findViewById(R.id.btn_pick));
        assertEquals(View.GONE, activity.findViewById(R.id.status_card).getVisibility());
        assertEquals(View.GONE, activity.findViewById(R.id.result_card).getVisibility());
        assertEquals(View.GONE, activity.findViewById(R.id.error_card).getVisibility());
        assertTrue(((TextView) activity.findViewById(R.id.footer)).getText().length() > 0);
    }

    @Test
    public void tessdataInstallsIntoFilesDir() throws Exception {
        Activity activity = Robolectric.buildActivity(MainActivity.class).create().get();
        File dir = TessDataInstaller.ensure(activity);
        assertTrue(dir.isDirectory());
        File ara = new File(dir, "ara.traineddata");
        assertTrue(ara.isFile());
        assertTrue("model looks truncated: " + ara.length(), ara.length() > 1_000_000);
    }

    @Test
    public void normalizerTrimsAndCounts() {
        assertEquals("سطر أول\n\nسطر ثان", TextNormalizer.clean("سطر أول  \n\n\n\nسطر ثان\n"));
        assertEquals(3, TextNormalizer.countWords("واحد اثنان ثلاثة"));
        assertEquals(0, TextNormalizer.countWords("   "));
    }
}
