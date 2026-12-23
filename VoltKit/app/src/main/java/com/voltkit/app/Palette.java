package com.voltkit.app;

import android.content.Context;
import android.content.res.Configuration;

public final class Palette {

    public final boolean dark;
    public final int bg;
    public final int surface;
    public final int surfaceAlt;
    public final int text;
    public final int textSecondary;
    public final int textMuted;
    public final int accent;
    public final int accentSoft;
    public final int green;
    public final int greenSoft;
    public final int amber;
    public final int amberSoft;
    public final int red;
    public final int redSoft;
    public final int border;

    private Palette(boolean dark) {
        this.dark = dark;
        if (dark) {
            bg = 0xFF0F1217;
            surface = 0xFF181D25;
            surfaceAlt = 0xFF232A35;
            text = 0xFFF2F4F7;
            textSecondary = 0xFFB6BFCC;
            textMuted = 0xFF7A8494;
            accent = 0xFF6C9BFF;
            accentSoft = 0xFF1D2A45;
            green = 0xFF4CC38A;
            greenSoft = 0xFF16301F;
            amber = 0xFFF0B44C;
            amberSoft = 0xFF33270F;
            red = 0xFFF0736E;
            redSoft = 0xFF3A1B1B;
            border = 0xFF2A3341;
        } else {
            bg = 0xFFF4F6FB;
            surface = 0xFFFFFFFF;
            surfaceAlt = 0xFFEEF1F7;
            text = 0xFF101828;
            textSecondary = 0xFF475467;
            textMuted = 0xFF98A2B3;
            accent = 0xFF3B6FE0;
            accentSoft = 0xFFE3ECFB;
            green = 0xFF2E9E5B;
            greenSoft = 0xFFE4F4EA;
            amber = 0xFFC77D09;
            amberSoft = 0xFFFBF1DC;
            red = 0xFFD64545;
            redSoft = 0xFFFBE6E6;
            border = 0xFFE4E7EC;
        }
    }

    public static boolean isDark(Context context) {
        String theme = Prefs.getTheme(context);
        if ("dark".equals(theme)) {
            return true;
        }
        if ("light".equals(theme)) {
            return false;
        }
        int mode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static Palette of(Context context) {
        return new Palette(isDark(context));
    }
}
