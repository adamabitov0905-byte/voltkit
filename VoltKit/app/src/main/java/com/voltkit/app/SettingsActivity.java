package com.voltkit.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    private void buildUi() {
        Palette p = palette();
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(p.bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 28));
        scroll.addView(root);

        root.addView(header(R.string.settings_title));

        root.addView(sectionLabel(R.string.settings_theme));
        option(root, R.string.settings_theme_system, "system".equals(Prefs.getTheme(this)),
                v -> {
                    Prefs.setTheme(this, "system");
                    recreate();
                });
        option(root, R.string.settings_theme_light, "light".equals(Prefs.getTheme(this)),
                v -> {
                    Prefs.setTheme(this, "light");
                    recreate();
                });
        option(root, R.string.settings_theme_dark, "dark".equals(Prefs.getTheme(this)),
                v -> {
                    Prefs.setTheme(this, "dark");
                    recreate();
                });

        root.addView(sectionLabel(R.string.settings_language));
        option(root, R.string.settings_language_system, "system".equals(Prefs.getLanguage(this)),
                v -> {
                    Prefs.setLanguage(this, "system");
                    recreate();
                });
        option(root, R.string.settings_language_en, "en".equals(Prefs.getLanguage(this)),
                v -> {
                    Prefs.setLanguage(this, "en");
                    recreate();
                });
        option(root, R.string.settings_language_ru, "ru".equals(Prefs.getLanguage(this)),
                v -> {
                    Prefs.setLanguage(this, "ru");
                    recreate();
                });

        root.addView(sectionLabel(R.string.settings_links));
        link(root, R.string.link_github, BuildConfig.REPO_URL);
        link(root, R.string.link_adb, "https://developer.android.com/tools/adb");
        link(root, R.string.link_shizuku, "https://shizuku.rikka.app/");

        root.addView(sectionLabel(R.string.settings_legal));
        plainRow(root, R.string.settings_terms, v -> Terms.show(this, false));

        root.addView(sectionLabel(R.string.settings_about));
        root.addView(Ui.text(this,
                getString(R.string.settings_version, BuildConfig.VERSION_NAME),
                14, false, p.textSecondary));

        setContentView(scroll);
    }

    private View header(int titleRes) {
        Palette p = palette();
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_arrow_back);
        back.setColorFilter(p.text);
        back.setBackground(Ui.rounded(this, p.surfaceAlt, 14));
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                Ui.dp(this, 40), Ui.dp(this, 40));
        backLp.rightMargin = Ui.dp(this, 12);
        top.addView(back, backLp);

        top.addView(Ui.text(this, getString(titleRes), 22, true, p.text));
        return top;
    }

    private TextView sectionLabel(int res) {
        Palette p = palette();
        TextView tv = Ui.text(this, getString(res), 13, true, p.textMuted);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 22);
        lp.bottomMargin = Ui.dp(this, 8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private LinearLayout baseRow() {
        Palette p = palette();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        row.setBackground(Ui.rounded(this, p.surface, 16, p.border, 1));
        row.setClickable(true);
        row.setFocusable(true);
        return row;
    }

    private LinearLayout.LayoutParams rowLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        return lp;
    }

    private void option(LinearLayout root, int labelRes, boolean selected,
                        View.OnClickListener listener) {
        Palette p = palette();
        LinearLayout row = baseRow();
        row.addView(Ui.text(this, getString(labelRes), 15, false, p.text),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        View dot = new View(this);
        dot.setBackground(selected ? Ui.circle(this, p.accent) : Ui.ring(this, p.border, 2));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                Ui.dp(this, 18), Ui.dp(this, 18));
        row.addView(dot, dlp);

        row.setOnClickListener(listener);
        root.addView(row, rowLp());
    }

    private void link(LinearLayout root, int labelRes, final String url) {
        Palette p = palette();
        LinearLayout row = baseRow();
        row.addView(Ui.text(this, getString(labelRes), 15, false, p.text),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_link);
        icon.setColorFilter(p.accent);
        row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));

        row.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Throwable ignored) {
            }
        });
        root.addView(row, rowLp());
    }

    private void plainRow(LinearLayout root, int labelRes, View.OnClickListener listener) {
        Palette p = palette();
        LinearLayout row = baseRow();
        row.addView(Ui.text(this, getString(labelRes), 15, false, p.text),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(listener);
        root.addView(row, rowLp());
    }
}
