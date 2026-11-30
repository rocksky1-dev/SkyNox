package org.levimc.launcher.core.mods.inbuilt.nativemod;

import android.app.Activity;
import android.os.Build;
import android.view.Display;
import android.view.Window;
import android.view.WindowManager;

import org.levimc.launcher.core.versions.GameVersion;
import org.levimc.launcher.core.versions.VersionManager;
import org.levimc.launcher.settings.FeatureSettings;
import org.levimc.launcher.util.LauncherStorage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public final class UncapFpsController {
    private UncapFpsController() {}

    public static void apply(Activity activity, boolean enabled) {
        if (activity == null) return;
        activity.runOnUiThread(() -> applyWindowRefreshRate(activity, enabled));
        Executors.newSingleThreadExecutor().execute(() -> updateMinecraftOptions(activity, enabled));
    }

    private static void applyWindowRefreshRate(Activity activity, boolean enabled) {
        try {
            Window window = activity.getWindow();
            if (window == null) return;
            WindowManager.LayoutParams lp = window.getAttributes();
            if (enabled) {
                Display display = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                        ? activity.getDisplay()
                        : activity.getWindowManager().getDefaultDisplay();
                if (display != null) {
                    Display.Mode bestMode = display.getMode();
                    for (Display.Mode mode : display.getSupportedModes()) {
                        if (mode.getPhysicalWidth() == bestMode.getPhysicalWidth()
                                && mode.getPhysicalHeight() == bestMode.getPhysicalHeight()
                                && mode.getRefreshRate() > bestMode.getRefreshRate()) {
                            bestMode = mode;
                        }
                    }
                    lp.preferredDisplayModeId = bestMode.getModeId();
                }
            } else {
                lp.preferredDisplayModeId = 0;
            }
            window.setAttributes(lp);
        } catch (Throwable ignored) {
        }
    }

    private static void updateMinecraftOptions(Activity activity, boolean enabled) {
        try {
            GameVersion gv = VersionManager.get(activity).getSelectedVersion();
            if (gv == null) return;
            FeatureSettings.StorageType resolved = LauncherStorage.normalizeContentStorageType(
                    FeatureSettings.StorageType.INTERNAL, gv.versionIsolation);
            File root = LauncherStorage.getContentGameDataDir(activity, gv.getStorageProfileId(), resolved);
            File options = new File(root, "games/com.mojang/minecraftpe/options.txt");
            if (!options.isFile()) {
                options = new File(root, "options.txt");
            }
            if (!options.isFile()) return;

            List<String> lines = Files.readAllLines(options.toPath(), StandardCharsets.UTF_8);
            List<String> out = new ArrayList<>(lines.size() + 2);
            boolean hasVsync = false;
            boolean hasMaxFps = false;
            for (String line : lines) {
                if (line.startsWith("gfx_vsync:")) {
                    out.add("gfx_vsync:" + (enabled ? "0" : "1"));
                    hasVsync = true;
                } else if (line.startsWith("gfx_max_framerate:")) {
                    out.add("gfx_max_framerate:" + (enabled ? "0" : "60"));
                    hasMaxFps = true;
                } else {
                    out.add(line);
                }
            }
            if (!hasVsync) out.add("gfx_vsync:" + (enabled ? "0" : "1"));
            if (!hasMaxFps) out.add("gfx_max_framerate:" + (enabled ? "0" : "60"));
            Files.write(options.toPath(), out, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
        }
    }
}
