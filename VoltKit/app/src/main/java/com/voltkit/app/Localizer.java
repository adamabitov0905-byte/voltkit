package com.voltkit.app;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

public final class Localizer {

    private Localizer() {
    }

    public static Context wrap(Context base) {
        String language = Prefs.getLanguage(base);
        if ("system".equals(language)) {
            return base;
        }
        Locale locale = "ru".equals(language) ? new Locale("ru") : Locale.ENGLISH;
        Locale.setDefault(locale);
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        configuration.setLocale(locale);
        return base.createConfigurationContext(configuration);
    }
}
