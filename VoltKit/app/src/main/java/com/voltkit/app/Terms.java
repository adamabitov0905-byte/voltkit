package com.voltkit.app;

import android.app.Activity;
import android.app.AlertDialog;

public final class Terms {

    private Terms() {
    }

    public static void showIfNeeded(Activity activity) {
        if (Prefs.isTermsAccepted(activity)) {
            return;
        }
        show(activity, true);
    }

    public static void show(final Activity activity, final boolean exitOnDecline) {
        Palette palette = ((BaseActivity) activity).palette();
        int theme = palette.dark
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
        new AlertDialog.Builder(activity, theme)
                .setTitle(R.string.terms_title)
                .setMessage(R.string.terms_text)
                .setCancelable(false)
                .setPositiveButton(R.string.terms_accept,
                        (dialog, which) -> Prefs.setTermsAccepted(activity, true))
                .setNegativeButton(R.string.terms_decline, (dialog, which) -> {
                    if (exitOnDecline) {
                        activity.finishAffinity();
                    } else {
                        dialog.dismiss();
                    }
                })
                .show();
    }
}
