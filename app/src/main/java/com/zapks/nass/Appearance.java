package com.zapks.nass;

import android.content.Context;
import android.content.res.Configuration;

/** The identity is dark by default; the appearance setting can force dark, light or follow the system. */
public final class Appearance {

    public static final String PREFS = "nass_stats";
    public static final String KEY = "appearance";
    public static final String DARK = "dark";
    public static final String LIGHT = "light";
    public static final String AUTO = "auto";

    private Appearance() {
    }

    public static String current(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, DARK);
    }

    public static Context wrap(Context base) {
        String mode = current(base);
        if (AUTO.equals(mode)) {
            return base;
        }
        int flag = LIGHT.equals(mode)
                ? Configuration.UI_MODE_NIGHT_NO
                : Configuration.UI_MODE_NIGHT_YES;
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | flag;
        return base.createConfigurationContext(configuration);
    }
}
