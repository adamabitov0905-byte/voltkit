package com.voltkit.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {

    private static final String FILE = "settings";
    private static final String KEY_THEME = "theme";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_BATTERY_LEVEL = "battery_level";
    private static final String KEY_BATTERY_AUTO = "battery_auto";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String getTheme(Context context) {
        return prefs(context).getString(KEY_THEME, "system");
    }

    public static void setTheme(Context context, String value) {
        prefs(context).edit().putString(KEY_THEME, value).apply();
    }

    public static String getLanguage(Context context) {
        return prefs(context).getString(KEY_LANGUAGE, "en");
    }

    public static void setLanguage(Context context, String value) {
        prefs(context).edit().putString(KEY_LANGUAGE, value).apply();
    }

    public static int getBatteryLevel(Context context) {
        return prefs(context).getInt(KEY_BATTERY_LEVEL, 50);
    }

    public static void setBatteryLevel(Context context, int level) {
        prefs(context).edit().putInt(KEY_BATTERY_LEVEL, level).apply();
    }

    public static boolean isBatteryAuto(Context context) {
        return prefs(context).getBoolean(KEY_BATTERY_AUTO, false);
    }

    public static void setBatteryAuto(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_BATTERY_AUTO, value).apply();
    }

    public static boolean isTermsAccepted(Context context) {
        return prefs(context).getBoolean("terms_accepted", false);
    }

    public static void setTermsAccepted(Context context, boolean value) {
        prefs(context).edit().putBoolean("terms_accepted", value).apply();
    }

    public static String getRemoteToken(Context context) {
        String token = prefs(context).getString("remote_token", null);
        if (token == null) {
            token = String.format(java.util.Locale.US, "%06d",
                    new java.security.SecureRandom().nextInt(1000000));
            prefs(context).edit().putString("remote_token", token).apply();
        }
        return token;
    }
}
