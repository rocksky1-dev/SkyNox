package org.levimc.launcher.ui.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import org.levimc.launcher.R;
import org.levimc.launcher.ui.widget.UiKit;

public class AboutActivity extends BaseActivity {

    private static final String URL_DISCORD = "https://discord.gg/FqwdxaAa8t";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        setActiveNavTab(R.id.nav_tab_about);
        setupLinks();
        styleActions();
    }

    private void styleActions() {
        tintChip(R.id.about_authors_chip, R.id.about_authors_icon, 0xFFA855F7);
        tintChip(R.id.author_avatar_chip, R.id.author_avatar, 0xFFA855F7);
        tintChip(R.id.maintainer_avatar_chip, R.id.maintainer_avatar, 0xFF3B82F6);
        tintChip(R.id.about_source_chip, R.id.about_source_icon, 0xFF3B82F6);
        UiKit.applyPrimary(findViewById(R.id.btn_discord));
    }

    private void tintChip(int chipId, int iconId, int color) {
        UiKit.tintIconChip(findViewById(chipId), findViewById(iconId), color);
    }

    private void setupLinks() {
        setupLinkButton(R.id.btn_discord, URL_DISCORD);
    }

    private void setupLinkButton(int viewId, String url) {
        View btn = findViewById(viewId);
        if (btn == null) return;
        btn.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (android.content.ActivityNotFoundException ignored) {}
        });
    }
}
