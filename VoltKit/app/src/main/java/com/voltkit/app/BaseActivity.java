package com.voltkit.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.Window;

public abstract class BaseActivity extends Activity {

    private Palette palette;
    private String appliedTheme;
    private String appliedLanguage;
    private boolean appliedDark;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(Localizer.wrap(newBase));
    }

    public Palette palette() {
        if (palette == null) {
            palette = Palette.of(this);
        }
        return palette;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        appliedTheme = Prefs.getTheme(this);
        appliedLanguage = Prefs.getLanguage(this);
        appliedDark = palette().dark;

        Palette p = palette();
        Window window = getWindow();
        window.setBackgroundDrawable(new ColorDrawable(p.bg));
        window.setStatusBarColor(p.bg);
        window.setNavigationBarColor(p.bg);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (p.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean changed = !appliedTheme.equals(Prefs.getTheme(this))
                || !appliedLanguage.equals(Prefs.getLanguage(this))
                || appliedDark != Palette.isDark(this);
        if (changed) {
            recreate();
        }
    }
}
