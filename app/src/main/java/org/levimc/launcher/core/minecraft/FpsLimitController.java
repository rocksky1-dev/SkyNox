package org.levimc.launcher.core.minecraft;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.view.Display;

import org.levimc.launcher.core.content.OptionsEditor;
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxModules;
import org.levimc.launcher.core.versions.GameVersion;
import org.levimc.launcher.util.LauncherStorage;

import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Applies the user's FPS target to Minecraft's own graphics options before the game
 * starts, and restores the previous values when the module is disabled.
 *
 * <p>This is deliberately conservative: if no options file exists yet nothing is written,
 * and the native swap-interval change is only one part of the pipeline. The FPS counter
 * always reports measured swaps, so a game-side cap remains visible to the user.</p>
 */
public final class FpsLimitController {
    private static final String PREFS = "skynox_fps_controller";
    private static final String KEY_ORIGINAL_PREFIX = "original_";
    private static final String OPTION_VSYNC = "gfx_vsync";
    private static final String OPTION_MAX_FRAMERATE = "gfx_max_framerate";

    private FpsLimitController() {
    }

    public static void applyForLaunch(Context context, GameVersion version, LaunchTrace trace) {
        if (context == null || version == null) return;
        InbuiltModManager manager = InbuiltModManager.getInstance(context.getApplicationContext());
        boolean enabled = manager.resolveInbuiltModEnabled(ModIds.UNCAP_FPS, false);
        if (!enabled && !hasStoredOriginals(context)) {
            return; // Nothing to apply or restore; keep the critical path short.
        }
        int requested = SkyNoxModules.getTargetFps(context);
        int target = getEffectiveTargetFps(context, requested);
        String profileId = MinecraftLauncher.getStorageProfileId(version);
        boolean isolation = version.versionIsolation;

        File internal = LauncherStorage.getStorageGameDataDir(context, profileId, isolation, false);
        File external = LauncherStorage.getStorageGameDataDir(context, profileId, isolation, true);
        for (File gameData : new File[]{external, internal}) {
            File optionsFile = new File(new File(gameData, "minecraftpe"), "options.txt");
            if (!optionsFile.isFile()) continue;
            try {
                if (enabled) {
                    applyOptions(context, optionsFile, target, trace);
                } else {
                    restoreOptions(context, optionsFile, trace);
                }
            } catch (Exception error) {
                if (trace != null) {
                    trace.warning("FPS options update failed",
                            optionsFile.getAbsolutePath() + ": " + error.getMessage());
                }
            }
        }
    }

    private static boolean hasStoredOriginals(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith(KEY_ORIGINAL_PREFIX)) return true;
        }
        return false;
    }

    private static void applyOptions(Context context, File optionsFile, int target,
                                     LaunchTrace trace) throws Exception {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = originalKey(optionsFile);
        if (!prefs.contains(key + "_vsync")) {
            OptionsEditor editor = new OptionsEditor(optionsFile);
            editor.load();
            prefs.edit()
                    .putString(key + "_vsync", nullToEmpty(editor.getValue(OPTION_VSYNC)))
                    .putString(key + "_framerate", nullToEmpty(editor.getValue(OPTION_MAX_FRAMERATE)))
                    .apply();
        }

        OptionsEditor editor = new OptionsEditor(optionsFile);
        editor.load();
        String previousVsync = editor.getValue(OPTION_VSYNC);
        String previousFramerate = editor.getValue(OPTION_MAX_FRAMERATE);
        editor.setValue(OPTION_VSYNC, "0");
        editor.setValue(OPTION_MAX_FRAMERATE, String.valueOf(target));
        editor.save();
        if (trace != null) {
            trace.mark("FPS options applied",
                    "max_framerate=" + target + " vsync=0 (was " + previousVsync + "/" +
                            previousFramerate + ")");
        }
    }

    private static void restoreOptions(Context context, File optionsFile, LaunchTrace trace)
            throws Exception {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = originalKey(optionsFile);
        if (!prefs.contains(key + "_vsync")) return;
        String vsync = prefs.getString(key + "_vsync", "");
        String framerate = prefs.getString(key + "_framerate", "");

        OptionsEditor editor = new OptionsEditor(optionsFile);
        editor.load();
        editor.setValue(OPTION_VSYNC, vsync == null || vsync.isEmpty() ? "1" : vsync);
        editor.setValue(OPTION_MAX_FRAMERATE,
                framerate == null || framerate.isEmpty() ? "60" : framerate);
        editor.save();
        prefs.edit()
                .remove(key + "_vsync")
                .remove(key + "_framerate")
                .apply();
        if (trace != null) trace.mark("FPS options restored", optionsFile.getAbsolutePath());
    }

    private static String originalKey(File optionsFile) {
        return KEY_ORIGINAL_PREFIX + Integer.toHexString(optionsFile.getAbsolutePath().hashCode());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /** Unique refresh rates the current display really reports, plus the safe 60 Hz floor. */
    public static int[] getSupportedRefreshRates(Context context) {
        Set<Integer> rates = new LinkedHashSet<>();
        rates.add(60);
        Display display = getDefaultDisplay(context);
        if (display != null) {
            try {
                for (Display.Mode mode : display.getSupportedModes()) {
                    rates.add(Math.round(mode.getRefreshRate()));
                }
            } catch (Throwable ignored) {
                rates.add(Math.round(display.getRefreshRate()));
            }
        }
        int[] result = new int[rates.size()];
        int index = 0;
        for (int rate : rates) result[index++] = rate;
        return result;
    }

    public static int getMaxRefreshRate(Context context) {
        Display display = getDefaultDisplay(context);
        if (display == null) return 60;
        try {
            float max = display.getRefreshRate();
            for (Display.Mode mode : display.getSupportedModes()) {
                max = Math.max(max, mode.getRefreshRate());
            }
            return Math.max(60, Math.round(max));
        } catch (Throwable ignored) {
            return 60;
        }
    }

    /**
     * Clamps the requested target to the panel's real capability. A 120 Hz request on a
     * 60 Hz screen is reported back as 60, never silently accepted.
     */
    public static int getEffectiveTargetFps(Context context, int requested) {
        int max = getMaxRefreshRate(context);
        if (requested < 60) requested = 60;
        return Math.min(requested, max);
    }

    private static Display getDefaultDisplay(Context context) {
        try {
            DisplayManager manager =
                    (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
            return manager == null ? null : manager.getDisplay(Display.DEFAULT_DISPLAY);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
