package com.voltkit.app;

import java.util.ArrayList;
import java.util.List;

public final class Features {

    public static final int CAT_SIMPLE = 0;
    public static final int CAT_MEDIUM = 1;
    public static final int CAT_DANGEROUS = 2;

    public static final String BATTERY_SET = "battery_set";
    public static final String BATTERY_RESET = "battery_reset";
    public static final String BATTERY_AUTO = "battery_auto";
    public static final String BATTERY_INFO = "battery_info";
    public static final String DEVICE_INFO = "device_info";
    public static final String SCREEN_TIMEOUT = "screen_timeout";
    public static final String ANIMATIONS = "animations";
    public static final String SHOW_TOUCHES = "show_touches";
    public static final String STAY_AWAKE = "stay_awake";
    public static final String AUTO_ROTATE = "auto_rotate";
    public static final String DENSITY = "density";
    public static final String REBOOT = "reboot";
    public static final String SHUTDOWN = "shutdown";
    public static final String FORCE_STOP = "force_stop";
    public static final String CLEAR_DATA = "clear_data";
    public static final String DISABLE_PKG = "disable_pkg";
    public static final String ENABLE_PKG = "enable_pkg";

    public static final class Feature {
        public final String id;
        public final int category;
        public final int iconRes;
        public final int titleRes;
        public final int descRes;

        Feature(String id, int category, int iconRes, int titleRes, int descRes) {
            this.id = id;
            this.category = category;
            this.iconRes = iconRes;
            this.titleRes = titleRes;
            this.descRes = descRes;
        }
    }

    private Features() {
    }

    public static List<Feature> all() {
        List<Feature> list = new ArrayList<>();

        list.add(new Feature(BATTERY_SET, CAT_SIMPLE, R.drawable.ic_battery,
                R.string.f_battery_set_title, R.string.f_battery_set_desc));
        list.add(new Feature(BATTERY_RESET, CAT_SIMPLE, R.drawable.ic_refresh,
                R.string.f_battery_reset_title, R.string.f_battery_reset_desc));
        list.add(new Feature(BATTERY_AUTO, CAT_SIMPLE, R.drawable.ic_bolt,
                R.string.f_battery_auto_title, R.string.f_battery_auto_desc));
        list.add(new Feature(BATTERY_INFO, CAT_SIMPLE, R.drawable.ic_info,
                R.string.f_battery_info_title, R.string.f_battery_info_desc));
        list.add(new Feature(DEVICE_INFO, CAT_SIMPLE, R.drawable.ic_device,
                R.string.f_device_info_title, R.string.f_device_info_desc));

        list.add(new Feature(SCREEN_TIMEOUT, CAT_MEDIUM, R.drawable.ic_timer,
                R.string.f_screen_timeout_title, R.string.f_screen_timeout_desc));
        list.add(new Feature(ANIMATIONS, CAT_MEDIUM, R.drawable.ic_motion,
                R.string.f_animations_title, R.string.f_animations_desc));
        list.add(new Feature(SHOW_TOUCHES, CAT_MEDIUM, R.drawable.ic_touch,
                R.string.f_show_touches_title, R.string.f_show_touches_desc));
        list.add(new Feature(STAY_AWAKE, CAT_MEDIUM, R.drawable.ic_plug,
                R.string.f_stay_awake_title, R.string.f_stay_awake_desc));
        list.add(new Feature(AUTO_ROTATE, CAT_MEDIUM, R.drawable.ic_rotate,
                R.string.f_auto_rotate_title, R.string.f_auto_rotate_desc));
        list.add(new Feature(DENSITY, CAT_MEDIUM, R.drawable.ic_display,
                R.string.f_density_title, R.string.f_density_desc));

        list.add(new Feature(REBOOT, CAT_DANGEROUS, R.drawable.ic_power,
                R.string.f_reboot_title, R.string.f_reboot_desc));
        list.add(new Feature(SHUTDOWN, CAT_DANGEROUS, R.drawable.ic_power_off,
                R.string.f_shutdown_title, R.string.f_shutdown_desc));
        list.add(new Feature(FORCE_STOP, CAT_DANGEROUS, R.drawable.ic_stop,
                R.string.f_force_stop_title, R.string.f_force_stop_desc));
        list.add(new Feature(CLEAR_DATA, CAT_DANGEROUS, R.drawable.ic_erase,
                R.string.f_clear_data_title, R.string.f_clear_data_desc));
        list.add(new Feature(DISABLE_PKG, CAT_DANGEROUS, R.drawable.ic_block,
                R.string.f_disable_pkg_title, R.string.f_disable_pkg_desc));
        list.add(new Feature(ENABLE_PKG, CAT_DANGEROUS, R.drawable.ic_check_circle,
                R.string.f_enable_pkg_title, R.string.f_enable_pkg_desc));

        return list;
    }
}
