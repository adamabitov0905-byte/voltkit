package com.voltkit.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public final class FeatureActions {

    private static final String DEVICE_INFO_CMD =
            "getprop ro.product.manufacturer; getprop ro.product.model; "
                    + "getprop ro.build.version.release; getprop ro.build.version.sdk; "
                    + "getprop ro.build.display.id";

    private FeatureActions() {
    }

    private static AlertDialog.Builder builder(Activity activity) {
        Palette palette = ((BaseActivity) activity).palette();
        int theme = palette.dark
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
        return new AlertDialog.Builder(activity, theme);
    }

    public static void open(Activity activity, String featureId) {
        switch (featureId) {
            case Features.BATTERY_SET:
                batteryLevelDialog(activity);
                break;
            case Features.BATTERY_RESET:
                batteryReset(activity);
                break;
            case Features.BATTERY_AUTO:
                batteryAutoDialog(activity);
                break;
            case Features.BATTERY_INFO:
                infoDialog(activity, R.string.f_battery_info_title, "dumpsys battery");
                break;
            case Features.DEVICE_INFO:
                infoDialog(activity, R.string.f_device_info_title, DEVICE_INFO_CMD);
                break;
            case Features.SCREEN_TIMEOUT:
                screenTimeoutDialog(activity);
                break;
            case Features.ANIMATIONS:
                animationsDialog(activity);
                break;
            case Features.SHOW_TOUCHES:
                toggleChoice(activity, R.string.f_show_touches_title,
                        "settings put system show_touches 1",
                        "settings put system show_touches 0");
                break;
            case Features.STAY_AWAKE:
                toggleChoice(activity, R.string.f_stay_awake_title,
                        "settings put global stay_on_while_plugged_in 3",
                        "settings put global stay_on_while_plugged_in 0");
                break;
            case Features.AUTO_ROTATE:
                toggleChoice(activity, R.string.f_auto_rotate_title,
                        "settings put system accelerometer_rotation 1",
                        "settings put system accelerometer_rotation 0");
                break;
            case Features.DENSITY:
                densityDialog(activity);
                break;
            case Features.REBOOT:
                confirmDialog(activity, R.string.f_reboot_title,
                        R.string.dialog_confirm_reboot, "reboot");
                break;
            case Features.SHUTDOWN:
                confirmDialog(activity, R.string.f_shutdown_title,
                        R.string.dialog_confirm_shutdown, "reboot -p");
                break;
            case Features.FORCE_STOP:
                packageDialog(activity, R.string.f_force_stop_title,
                        "am force-stop ", false);
                break;
            case Features.CLEAR_DATA:
                packageDialog(activity, R.string.f_clear_data_title,
                        "pm clear ", true);
                break;
            case Features.DISABLE_PKG:
                packageDialog(activity, R.string.f_disable_pkg_title,
                        "pm disable-user --user 0 ", true);
                break;
            case Features.ENABLE_PKG:
                packageDialog(activity, R.string.f_enable_pkg_title,
                        "pm enable ", false);
                break;
            default:
                break;
        }
    }

    private static void batteryLevelDialog(final Activity activity) {
        final Palette palette = ((BaseActivity) activity).palette();
        int pad = Ui.dp(activity, 20);

        final LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, Ui.dp(activity, 8), pad, 0);

        final TextView value = new TextView(activity);
        value.setTextSize(28);
        value.setGravity(Gravity.CENTER);
        value.setTextColor(palette.text);
        value.setText(Prefs.getBatteryLevel(activity) + "%");

        final SeekBar bar = new SeekBar(activity);
        bar.setMax(100);
        bar.setProgress(Prefs.getBatteryLevel(activity));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                value.setText(progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        box.addView(value);
        box.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        builder(activity)
                .setTitle(R.string.f_battery_set_title)
                .setView(box)
                .setPositiveButton(R.string.action_apply, (dialog, which) -> {
                    int level = bar.getProgress();
                    Prefs.setBatteryLevel(activity, level);
                    Prefs.setBatteryAuto(activity, true);
                    run(activity, "cmd battery set level " + level);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void batteryReset(final Activity activity) {
        Prefs.setBatteryAuto(activity, false);
        run(activity, "cmd battery reset");
    }

    private static void batteryAutoDialog(final Activity activity) {
        CharSequence[] items = {
                activity.getString(R.string.opt_on),
                activity.getString(R.string.opt_off)
        };
        int current = Prefs.isBatteryAuto(activity) ? 0 : 1;
        builder(activity)
                .setTitle(R.string.f_battery_auto_title)
                .setMessage(R.string.dialog_auto_desc)
                .setSingleChoiceItems(items, current, (dialog, which) -> {
                    Prefs.setBatteryAuto(activity, which == 0);
                    if (which == 0) {
                        run(activity, "cmd battery set level " + Prefs.getBatteryLevel(activity));
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    private static void screenTimeoutDialog(final Activity activity) {
        final String[] values = {"15000", "30000", "60000", "120000", "300000", "600000"};
        CharSequence[] items = {
                activity.getString(R.string.opt_15s),
                activity.getString(R.string.opt_30s),
                activity.getString(R.string.opt_1m),
                activity.getString(R.string.opt_2m),
                activity.getString(R.string.opt_5m),
                activity.getString(R.string.opt_10m)
        };
        builder(activity)
                .setTitle(R.string.f_screen_timeout_title)
                .setItems(items, (dialog, which) ->
                        run(activity, "settings put system screen_off_timeout " + values[which]))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void animationsDialog(final Activity activity) {
        final String[] values = {"0.0", "0.5", "1.0"};
        CharSequence[] items = {
                activity.getString(R.string.opt_anim_off),
                activity.getString(R.string.opt_anim_half),
                activity.getString(R.string.opt_anim_1x)
        };
        builder(activity)
                .setTitle(R.string.f_animations_title)
                .setItems(items, (dialog, which) -> {
                    String v = values[which];
                    run(activity, "settings put global window_animation_scale " + v
                            + " && settings put global transition_animation_scale " + v
                            + " && settings put global animator_duration_scale " + v);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void toggleChoice(final Activity activity, final int titleRes,
                                     final String onCommand, final String offCommand) {
        CharSequence[] items = {
                activity.getString(R.string.opt_on),
                activity.getString(R.string.opt_off)
        };
        builder(activity)
                .setTitle(titleRes)
                .setItems(items, (dialog, which) ->
                        run(activity, which == 0 ? onCommand : offCommand))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void densityDialog(final Activity activity) {
        final EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(R.string.dialog_density_hint);
        input.setText("420");
        int pad = Ui.dp(activity, 20);
        LinearLayout box = new LinearLayout(activity);
        box.setPadding(pad, Ui.dp(activity, 8), pad, 0);
        box.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        builder(activity)
                .setTitle(R.string.dialog_density_title)
                .setView(box)
                .setPositiveButton(R.string.action_apply, (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (value.isEmpty()) {
                        toast(activity, R.string.toast_need_value);
                        return;
                    }
                    run(activity, "wm density " + value);
                })
                .setNeutralButton(R.string.dialog_density_reset, (dialog, which) ->
                        run(activity, "wm density reset"))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void packageDialog(final Activity activity, final int titleRes,
                                      final String commandPrefix, final boolean confirm) {
        final EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint(R.string.dialog_pkg_hint);
        int pad = Ui.dp(activity, 20);
        LinearLayout box = new LinearLayout(activity);
        box.setPadding(pad, Ui.dp(activity, 8), pad, 0);
        box.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        builder(activity)
                .setTitle(titleRes)
                .setView(box)
                .setPositiveButton(R.string.action_continue, (dialog, which) -> {
                    String pkg = input.getText().toString().trim();
                    if (!pkg.matches("[A-Za-z0-9_.]+")) {
                        toast(activity, R.string.toast_need_pkg);
                        return;
                    }
                    final String command = commandPrefix + pkg;
                    if (confirm) {
                        confirmDialog(activity, titleRes, R.string.dialog_confirm_dangerous, command);
                    } else {
                        run(activity, command);
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void confirmDialog(final Activity activity, int titleRes, int messageRes,
                                      final String command) {
        builder(activity)
                .setTitle(titleRes)
                .setMessage(messageRes)
                .setPositiveButton(R.string.action_confirm, (dialog, which) -> run(activity, command))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void infoDialog(final Activity activity, final int titleRes, final String command) {
        Toast.makeText(activity, R.string.toast_loading, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            Shell.Result result = Shell.exec(activity.getApplicationContext(), command);
            activity.runOnUiThread(() -> {
                Palette palette = ((BaseActivity) activity).palette();
                TextView view = new TextView(activity);
                view.setText(result.ok ? result.output : failureText(activity, result));
                view.setTextColor(palette.text);
                view.setTextSize(14);
                view.setTextIsSelectable(true);
                int pad = Ui.dp(activity, 20);
                view.setPadding(pad, Ui.dp(activity, 8), pad, Ui.dp(activity, 8));
                ScrollView scroll = new ScrollView(activity);
                scroll.addView(view);
                builder(activity)
                        .setTitle(titleRes)
                        .setView(scroll)
                        .setPositiveButton(R.string.action_ok, null)
                        .show();
            });
        }).start();
    }

    private static void run(final Activity activity, final String command) {
        new Thread(() -> {
            Shell.Result result = Shell.exec(activity.getApplicationContext(), command);
            activity.runOnUiThread(() -> {
                if (result.ok) {
                    Toast.makeText(activity, R.string.toast_done, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(activity, failureText(activity, result), Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    private static String failureText(Activity activity, Shell.Result result) {
        if (Shell.TRANSPORT_ADB_UNAUTHORIZED.equals(result.transport)) {
            return activity.getString(R.string.toast_adb_unauthorized);
        }
        if (Shell.TRANSPORT_SHIZUKU_NO_PERMISSION.equals(result.transport)) {
            return activity.getString(R.string.toast_shizuku_no_permission);
        }
        if (result.output != null && !result.output.isEmpty()) {
            return activity.getString(R.string.toast_failed, shorten(result.output));
        }
        return activity.getString(R.string.toast_no_connection);
    }

    private static String shorten(String value) {
        String s = value.replace('\n', ' ').trim();
        return s.length() > 110 ? s.substring(0, 110) + "…" : s;
    }

    private static void toast(Activity activity, int res) {
        Toast.makeText(activity, res, Toast.LENGTH_SHORT).show();
    }
}
