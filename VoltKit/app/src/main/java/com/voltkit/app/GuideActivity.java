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

public class GuideActivity extends BaseActivity {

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

        top.addView(Ui.text(this, getString(R.string.guide_title), 22, true, p.text));
        root.addView(top);

        addBlock(root, R.string.guide_intro_title, R.string.guide_intro_text);
        addBlock(root, R.string.guide_setup_title, R.string.guide_setup_text);
        addBlock(root, R.string.guide_shizuku_title, R.string.guide_shizuku_text);
        addBlock(root, R.string.guide_levels_title, R.string.guide_levels_text);
        addBlock(root, R.string.guide_after_reboot_title, R.string.guide_after_reboot_text);

        TextView linksTitle = Ui.text(this, getString(R.string.guide_links_title), 17, true, p.text);
        LinearLayout.LayoutParams ltLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ltLp.topMargin = Ui.dp(this, 22);
        root.addView(linksTitle, ltLp);

        addLink(root, R.string.link_github, BuildConfig.REPO_URL);
        addLink(root, R.string.link_adb, "https://developer.android.com/tools/adb");
        addLink(root, R.string.link_shizuku, "https://shizuku.rikka.app/");

        setContentView(scroll);
    }

    private void addBlock(LinearLayout root, int titleRes, int textRes) {
        Palette p = palette();
        TextView title = Ui.text(this, getString(titleRes), 17, true, p.text);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = Ui.dp(this, 22);
        root.addView(title, tLp);

        TextView body = Ui.text(this, getString(textRes), 14, false, p.textSecondary);
        body.setLineSpacing(0, 1.25f);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = Ui.dp(this, 6);
        root.addView(body, bLp);
    }

    private void addLink(LinearLayout root, int labelRes, final String url) {
        Palette p = palette();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        row.setBackground(Ui.rounded(this, p.surface, 16, p.border, 1));
        row.addView(Ui.text(this, getString(labelRes), 15, false, p.text),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_link);
        icon.setColorFilter(p.accent);
        row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));

        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Throwable ignored) {
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        root.addView(row, lp);
    }
}
