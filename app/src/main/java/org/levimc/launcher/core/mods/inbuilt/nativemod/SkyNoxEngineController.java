package org.levimc.launcher.core.mods.inbuilt.nativemod;

import android.app.Activity;

import org.levimc.launcher.core.versions.GameVersion;
import org.levimc.launcher.core.versions.VersionManager;
import org.levimc.launcher.util.LauncherStorage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Applies real Minecraft Bedrock engine settings in options.txt and native C++ hooks
 * for Optimization & Visual modules in SkyNox Client.
 */
public final class SkyNoxEngineController {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private SkyNoxEngineController() {}

    public static void applyFpsBoost(Activity activity, boolean enabled) {
        if (activity == null) return;
        SkyNoxNative.setUncapVsync(enabled);
        if (enabled) {
            SkyNoxNative.trimMemory();
        }
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_fancygraphics", enabled ? "0" : "1");
        updates.put("gfx_render_clouds", enabled ? "0" : "1");
        updates.put("gfx_smoothlighting", enabled ? "0" : "1");
        updates.put("gfx_texel_aa", enabled ? "0" : "1");
        updates.put("gfx_transparentleaves", enabled ? "0" : "1");
        updates.put("gfx_fancybubbles", enabled ? "0" : "1");
        updates.put("gfx_antialiasing", enabled ? "1" : "4");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyFullbright(Activity activity, boolean enabled) {
        if (activity == null) return;
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_gamma", enabled ? "10.0" : "1.0");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyNoViewBobbing(Activity activity, boolean enabled) {
        if (activity == null) return;
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_viewbobbing", enabled ? "0" : "1");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyLowGraphics(Activity activity, boolean enabled) {
        if (activity == null) return;
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_fancygraphics", enabled ? "0" : "1");
        updates.put("gfx_fancyskies", enabled ? "0" : "1");
        updates.put("gfx_smoothlighting", enabled ? "0" : "1");
        updates.put("gfx_render_clouds", enabled ? "0" : "1");
        updates.put("gfx_renderclouds", enabled ? "0" : "1");
        updates.put("gfx_antialiasing", enabled ? "1" : "4");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyParticleOptimizer(Activity activity, boolean enabled) {
        if (activity == null) return;
        SkyNoxNative.setParticleOptimizer(enabled);
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_particleviewdistance", enabled ? "1" : "100");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyAnimationOptimizer(Activity activity, boolean enabled) {
        if (activity == null) return;
        SkyNoxNative.setAnimationOptimizer(enabled);
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_fancybubbles", enabled ? "0" : "1");
        updates.put("gfx_screen_animations", enabled ? "0" : "1");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyCustomParticles(Activity activity, boolean enabled, int densityPercent) {
        if (activity == null) return;
        int clamped = Math.max(10, Math.min(200, densityPercent));
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_particleviewdistance", enabled ? String.valueOf(clamped) : "100");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyCustomSky(Activity activity, boolean enabled, boolean showStars, boolean showClouds) {
        if (activity == null) return;
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_fancyskies", (enabled && showStars) ? "1" : "1");
        updates.put("gfx_render_clouds", (enabled && !showClouds) ? "0" : "1");
        updates.put("gfx_renderclouds", (enabled && !showClouds) ? "0" : "1");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    public static void applyCustomFog(Activity activity, boolean enabled, int distanceChunks) {
        if (activity == null) return;
        SkyNoxNative.setCustomFog(enabled);
        if (enabled && distanceChunks >= 4) {
            Map<String, String> updates = new LinkedHashMap<>();
            updates.put("gfx_renderdistance_new", String.valueOf(distanceChunks * 16));
            EXECUTOR.execute(() -> updateOptions(activity, updates));
        }
    }

    public static void applyBlockOutline(Activity activity, boolean enabled) {
        if (activity == null) return;
        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("gfx_classic_box_selection", enabled ? "1" : "0");
        EXECUTOR.execute(() -> updateOptions(activity, updates));
    }

    private static synchronized void updateOptions(Activity activity, Map<String, String> updates) {
        try {
            GameVersion gv = VersionManager.get(activity).getSelectedVersion();
            if (gv == null) return;
            String profileId = gv.getStorageProfileId();
            boolean isolated = gv.versionIsolation;
            File internalDir = LauncherStorage.getStorageGameDataDir(activity, profileId, isolated, false);
            File options = new File(internalDir, "minecraftpe/options.txt");
            if (!options.isFile()) {
                File externalDir = LauncherStorage.getStorageGameDataDir(activity, profileId, isolated, true);
                File externalOptions = new File(externalDir, "minecraftpe/options.txt");
                if (externalOptions.isFile()) {
                    options = externalOptions;
                }
            }
            if (!options.isFile()) return;

            List<String> lines = Files.readAllLines(options.toPath(), StandardCharsets.UTF_8);
            List<String> out = new ArrayList<>(lines.size() + updates.size());
            Map<String, Boolean> seen = new LinkedHashMap<>();
            for (String k : updates.keySet()) seen.put(k, false);

            for (String line : lines) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    String key = line.substring(0, colon);
                    if (updates.containsKey(key)) {
                        out.add(key + ":" + updates.get(key));
                        seen.put(key, true);
                        continue;
                    }
                }
                out.add(line);
            }
            for (Map.Entry<String, String> entry : updates.entrySet()) {
                if (!Boolean.TRUE.equals(seen.get(entry.getKey()))) {
                    out.add(entry.getKey() + ":" + entry.getValue());
                }
            }
            Files.write(options.toPath(), out, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
        }
    }
}
