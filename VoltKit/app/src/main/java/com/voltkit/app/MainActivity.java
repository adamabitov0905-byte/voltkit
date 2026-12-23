package com.voltkit.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import rikka.shizuku.Shizuku;

public class MainActivity extends BaseActivity {

    private static final int SHIZUKU_REQUEST_CODE = 4201;

    private TextView statusText;
    private View statusDot;
    private Shizuku.OnRequestPermissionResultListener shizukuListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        maybeAutoApply();
        RemoteServer.start(this);
        RemoteService.start(this);
        Terms.showIfNeeded(this);
        shizukuListener = (requestCode, grantResult) -> refreshStatus();
    }

    @Override
    protected void onStart() {
        super.onStart();
        try {
            Shizuku.addRequestPermissionResultListener(shizukuListener);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuListener);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void buildUi() {
        Palette p = palette();

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(p.bg);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, Ui.dp(this, 16), pad, Ui.dp(this, 28));
        scroll.addView(root);

        root.addView(Ui.text(this, getString(R.string.app_name), 30, true, p.text));

        TextView tagline = Ui.text(this, getString(R.string.app_tagline), 14, false, p.textSecondary);
        LinearLayout.LayoutParams tagLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tagLp.topMargin = Ui.dp(this, 4);
        root.addView(tagline, tagLp);

        root.addView(statusCard(), statusCardLp());
        root.addView(pcRemoteCard(), pcRemoteLp());

        List<Features.Feature> all = Features.all();
        addSection(root, all, Features.CAT_SIMPLE, R.string.cat_simple,
                p.green, p.greenSoft, R.drawable.ic_shield_ok);
        addSection(root, all, Features.CAT_MEDIUM, R.string.cat_medium,
                p.amber, p.amberSoft, R.drawable.ic_shield_warn);
        addSection(root, all, Features.CAT_DANGEROUS, R.string.cat_dangerous,
                p.red, p.redSoft, R.drawable.ic_shield_alert);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bottomLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bottomLp.topMargin = Ui.dp(this, 22);

        LinearLayout guideBtn = makeButton(R.string.action_guide, R.drawable.ic_book,
                p.accentSoft, p.accent, v -> startActivity(new Intent(this, GuideActivity.class)));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        glp.rightMargin = Ui.dp(this, 6);
        bottom.addView(guideBtn, glp);

        LinearLayout settingsBtn = makeButton(R.string.action_settings, R.drawable.ic_settings,
                p.surface, p.text,
                v -> startActivity(new Intent(this, SettingsActivity.class)));
        settingsBtn.setBackground(Ui.rounded(this, p.surface, 16, p.border, 1));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        slp.leftMargin = Ui.dp(this, 6);
        bottom.addView(settingsBtn, slp);

        root.addView(bottom, bottomLp);

        setContentView(scroll);
    }

    private LinearLayout statusCard() {
        Palette p = palette();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        card.setBackground(Ui.rounded(this, p.surface, 20, p.border, 1));

        statusDot = new View(this);
        statusDot.setBackground(Ui.circle(this, p.amber));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 10), Ui.dp(this, 10));
        dlp.rightMargin = Ui.dp(this, 12);
        card.addView(statusDot, dlp);

        statusText = Ui.text(this, getString(R.string.status_checking), 14, false, p.textSecondary);
        card.addView(statusText, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        card.setClickable(true);
        card.setOnClickListener(v -> startActivity(new Intent(this, GuideActivity.class)));
        return card;
    }

    private LinearLayout.LayoutParams statusCardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 18);
        return lp;
    }

    private LinearLayout.LayoutParams pcRemoteLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 12);
        return lp;
    }

    private LinearLayout pcRemoteCard() {
        Palette p = palette();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        card.setBackground(Ui.rounded(this, p.surface, 20, p.border, 1));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_link);
        icon.setColorFilter(p.accent);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18));
        ilp.rightMargin = Ui.dp(this, 8);
        titleRow.addView(icon, ilp);
        titleRow.addView(Ui.text(this, getString(R.string.pc_remote_title), 15, true, p.text));
        card.addView(titleRow);

        TextView info = Ui.text(this,
                getString(R.string.pc_remote_code, Prefs.getRemoteToken(this)) + "\n"
                        + getString(R.string.pc_remote_addr, RemoteServer.localIp(), RemoteServer.TCP_PORT),
                13, false, p.textSecondary);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        infoLp.topMargin = Ui.dp(this, 8);
        card.addView(info, infoLp);

        TextView link = Ui.text(this, getString(R.string.pc_download), 14, true, p.accent);
        link.setPadding(0, Ui.dp(this, 10), 0, 0);
        link.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        android.net.Uri.parse(BuildConfig.PC_APP_URL)));
            } catch (Throwable ignored) {
            }
        });
        card.addView(link);

        return card;
    }

    private void addSection(LinearLayout root, List<Features.Feature> all, int category,
                            int titleRes, int accent, int accentSoft, int iconRes) {
        boolean headerAdded = false;
        for (Features.Feature feature : all) {
            if (feature.category != category) {
                continue;
            }
            if (!headerAdded) {
                LinearLayout header = new LinearLayout(this);
                header.setOrientation(LinearLayout.HORIZONTAL);
                header.setGravity(Gravity.CENTER_VERTICAL);

                ImageView icon = new ImageView(this);
                icon.setImageResource(iconRes);
                icon.setColorFilter(accent);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                        Ui.dp(this, 20), Ui.dp(this, 20));
                ilp.rightMargin = Ui.dp(this, 8);
                header.addView(icon, ilp);

                header.addView(Ui.text(this, getString(titleRes), 17, true, accent));

                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                hlp.topMargin = Ui.dp(this, 26);
                hlp.bottomMargin = Ui.dp(this, 10);
                root.addView(header, hlp);
                headerAdded = true;
            }
            root.addView(featureCard(feature, accent, accentSoft), cardLp());
        }
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 10);
        return lp;
    }

    private LinearLayout featureCard(final Features.Feature feature, int accent, int accentSoft) {
        Palette p = palette();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        card.setBackground(Ui.rounded(this, p.surface, 20, p.border, 1));

        ImageView icon = new ImageView(this);
        icon.setImageResource(feature.iconRes);
        icon.setColorFilter(accent);
        icon.setBackground(Ui.rounded(this, accentSoft, 14));
        icon.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                Ui.dp(this, 44), Ui.dp(this, 44));
        ilp.rightMargin = Ui.dp(this, 14);
        card.addView(icon, ilp);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.text(this, getString(feature.titleRes), 16, true, p.text));
        TextView desc = Ui.text(this, getString(feature.descRes), 13, false, p.textSecondary);
        desc.setLineSpacing(0, 1.15f);
        texts.addView(desc);
        card.addView(texts, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> FeatureActions.open(MainActivity.this, feature.id));
        return card;
    }

    private LinearLayout makeButton(int labelRes, int iconRes, int bgColor, int fgColor,
                                    View.OnClickListener listener) {
        LinearLayout button = new LinearLayout(this);
        button.setOrientation(LinearLayout.HORIZONTAL);
        button.setGravity(Gravity.CENTER);
        button.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        button.setBackground(Ui.rounded(this, bgColor, 16));
        button.setClickable(true);
        button.setFocusable(true);
        button.setOnClickListener(listener);

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(fgColor);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                Ui.dp(this, 20), Ui.dp(this, 20));
        ilp.rightMargin = Ui.dp(this, 8);
        button.addView(icon, ilp);
        button.addView(Ui.text(this, getString(labelRes), 15, true, fgColor));
        return button;
    }

    private void refreshStatus() {
        final android.content.Context ctx = getApplicationContext();
        new Thread(() -> {
            boolean adbOpen = Shell.isLocalAdbOpen();
            boolean adbAuthorized = adbOpen && Shell.isLocalAdbAuthorized(ctx);
            boolean shizukuReady = Shell.isShizukuReady();
            boolean shizukuRunning = Shell.isShizukuRunning();
            boolean shizukuInstalled = Shell.isShizukuInstalled(ctx);
            boolean requested = false;
            if (!shizukuReady && shizukuRunning) {
                requested = Shell.requestShizukuPermission(SHIZUKU_REQUEST_CODE);
            }
            final boolean fRequested = requested;
            final boolean fAdbOpen = adbOpen;
            final boolean fAdbAuthorized = adbAuthorized;
            final boolean fShizukuReady = shizukuReady;
            final boolean fShizukuRunning = shizukuRunning;
            final boolean fShizukuInstalled = shizukuInstalled;
            runOnUiThread(() -> renderStatus(fAdbOpen, fAdbAuthorized, fShizukuReady,
                    fShizukuRunning, fShizukuInstalled, fRequested));
        }).start();
    }

    private void renderStatus(boolean adbOpen, boolean adbAuthorized, boolean shizukuReady,
                              boolean shizukuRunning, boolean shizukuInstalled,
                              boolean shizukuRequested) {
        Palette p = palette();
        if (adbAuthorized) {
            statusDot.setBackground(Ui.circle(this, p.green));
            statusText.setText(R.string.status_connected_adb);
        } else if (shizukuReady) {
            statusDot.setBackground(Ui.circle(this, p.green));
            statusText.setText(R.string.status_connected_shizuku);
        } else if (adbOpen) {
            statusDot.setBackground(Ui.circle(this, p.amber));
            statusText.setText(R.string.status_adb_unauthorized);
        } else if (shizukuRunning) {
            statusDot.setBackground(Ui.circle(this, p.amber));
            statusText.setText(shizukuRequested
                    ? R.string.status_shizuku_no_permission_dialog
                    : R.string.status_shizuku_no_permission);
        } else if (shizukuInstalled) {
            statusDot.setBackground(Ui.circle(this, p.amber));
            statusText.setText(R.string.status_shizuku_stopped);
        } else {
            statusDot.setBackground(Ui.circle(this, p.amber));
            statusText.setText(R.string.status_disconnected);
        }
        statusText.setTextColor(p.textSecondary);
    }

    private void maybeAutoApply() {
        if (!Prefs.isBatteryAuto(this)) {
            return;
        }
        final int level = Prefs.getBatteryLevel(this);
        new Thread(() -> Shell.exec(getApplicationContext(),
                "cmd battery set level " + level)).start();
    }
}
