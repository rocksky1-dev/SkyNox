package org.levimc.launcher.core.mods.inbuilt.nativemod;

import android.app.Activity;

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

/**
 * Low Graphics / Particle & Animation Optimizer for Minecraft Bedrock 1.26.60+.
 * Adjusts options.txt graphics flags cleanly for smoother FPS on any Android device.
 */
public final class LowGraphicsController {
    private LowGraphicsController() {}

    public static void apply(Activity activity, boolean enabled) {
        if (activity == null) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                GameVersion gv = VersionManager.get(activity).getSelectedVersion();
                if (gv == null) return;
                FeatureSettings.StorageType resolved = LauncherStorage.normalizeContentStorageType(
                        FeatureSettings.StorageType.INTERNAL, gv.versionIsolation);
                File root = LauncherStorage.getContentGameDataDir(activity, gv.getStorageProfileId(), resolved);
                File options = new File(root, "games/com.mojang/minecraftpe/options.txt");
                if (!options.isFile()) options = new File(root, "options.txt");
                if (!options.isFile()) return;

                List<String> lines = Files.readAllLines(options.toPath(), StandardCharsets.UTF_8);
                List<String> out = new ArrayList<>(lines.size() + 4);
                boolean hasFancy = false, hasSkies = false, hasSmooth = false;
                String val = enabled ? "0" : "1";
                for (String line : lines) {
                    if (line.startsWith("gfx_fancygraphics:")) {
                        out.add("gfx_fancygraphics:" + val);
                        hasFancy = true;
                    } else if (line.startsWith("gfx_fancyskies:")) {
                        out.add("gfx_fancyskies:" + val);
                        hasSkies = true;
                    } else if (line.startsWith("gfx_smoothlighting:")) {
                        out.add("gfx_smoothlighting:" + val);
                        hasSmooth = true;
                    } else {
                        out.add(line);
                    }
                }
                if (!hasFancy) out.add("gfx_fancygraphics:" + val);
                if (!hasSkies) out.add("gfx_fancyskies:" + val);
                if (!hasSmooth) out.add("gfx_smoothlighting:" + val);
                Files.write(options.toPath(), out, StandardCharsets.UTF_8);
            } catch (Throwable ignored) {
            }
        });
    }
}
