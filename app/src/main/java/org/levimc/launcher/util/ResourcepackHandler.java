package org.levimc.launcher.util;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import org.levimc.launcher.R;
import org.levimc.launcher.core.content.ContentImporter;
import org.levimc.launcher.core.minecraft.MinecraftImportIntents;
import org.levimc.launcher.core.minecraft.MinecraftLauncher;
import org.levimc.launcher.core.versions.GameVersion;
import org.levimc.launcher.core.versions.VersionManager;
import org.levimc.launcher.settings.FeatureSettings;
import org.levimc.launcher.ui.activities.MainActivity;

import java.io.File;
import java.util.Collections;
import java.util.concurrent.ExecutorService;

public class ResourcepackHandler {

    private final Activity activity;
    private final MinecraftLauncher minecraftLauncher;
    private final ExecutorService executor;

    public ResourcepackHandler(Activity activity, MinecraftLauncher minecraftLauncher,
                               ExecutorService executor) {
        this.activity = activity;
        this.minecraftLauncher = minecraftLauncher;
        this.executor = executor;
    }

    public void checkIntentForResourcepack() {
        Intent intent = activity.getIntent();
        if (!MinecraftImportIntents.isMinecraftResourceIntent(activity, intent)) {
            return;
        }
        if (MinecraftImportIntents.forwardToRunningMinecraft(activity, intent)) {
            return;
        }

        Uri data = intent.getData();
        if (data == null) {
            return;
        }

        executor.execute(() -> {
            VersionManager versionManager = VersionManager.get(activity);
            GameVersion currentVersion = versionManager.getSelectedVersion();
            if (currentVersion == null) {
                activity.runOnUiThread(() -> Toast.makeText(
                        activity, activity.getString(R.string.not_found_version), Toast.LENGTH_SHORT).show());
                return;
            }

            FeatureSettings.StorageType storageType = FeatureSettings.getInstance().getStorageType();
            FeatureSettings.StorageType resolved = LauncherStorage.normalizeContentStorageType(
                    storageType, currentVersion.versionIsolation);
            File root = LauncherStorage.getContentGameDataDir(
                    activity, currentVersion.getStorageProfileId(), resolved);
            File worldsDir = new File(root, "minecraftWorlds");
            File resourcePacksDir = new File(root, "resource_packs");
            File behaviorPacksDir = new File(root, "behavior_packs");
            File skinPacksDir = new File(root, "skin_packs");

            activity.runOnUiThread(() -> Toast.makeText(
                    activity, activity.getString(R.string.importing_content), Toast.LENGTH_SHORT).show());

            ContentImporter importer = new ContentImporter(activity);
            importer.importContent(
                    Collections.singletonList(data),
                    resourcePacksDir,
                    behaviorPacksDir,
                    skinPacksDir,
                    worldsDir,
                    new ContentImporter.ImportCallback() {
                        @Override
                        public void onSuccess(String message) {
                            activity.runOnUiThread(() -> {
                                Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                                intent.setData(null);
                                if (activity instanceof MainActivity) {
                                    activity.recreate();
                                }
                            });
                            importer.shutdown();
                        }

                        @Override
                        public void onError(String error) {
                            activity.runOnUiThread(() -> Toast.makeText(
                                    activity, error, Toast.LENGTH_LONG).show());
                            importer.shutdown();
                        }

                        @Override
                        public void onProgress(int progress) {
                        }
                    }
            );
        });
    }
}
