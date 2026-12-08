package org.levimc.launcher.core.mods.inbuilt.nativemod;

import android.content.Context;
import android.widget.Toast;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

/**
 * Bridges the SkyNox Mod Menu modules to libskynoxmods/libskylibs.
 *
 * <p>Every method is a no-op until the native library has been loaded and its hooks were
 * installed by the runtime preparer; callers must gate on compatibility before enabling.
 * Native calls return the real result, so an unsupported hook is never reported as a
 * successfully enabled module.</p>
 */
public final class SkyNoxModules {

    public static final String CONFIG_INTENSITY = "intensity";
    public static final String CONFIG_STRENGTH = "strength";
    public static final String CONFIG_TARGET_FPS = "target_fps";
    public static final String CONFIG_FULLBRIGHT_STRENGTH = CONFIG_STRENGTH;

    private static final int DEFAULT_MOTION_BLUR_INTENSITY = 35;
    private static final int MIN_MOTION_BLUR_INTENSITY = 5;
    private static final int MAX_MOTION_BLUR_INTENSITY = 85;
    private static final int DEFAULT_FULLBRIGHT_STRENGTH = 60;
    private static final int MIN_FULLBRIGHT_STRENGTH = 0;
    private static final int MAX_FULLBRIGHT_STRENGTH = 100;
    private static final int DEFAULT_TARGET_FPS = 120;
    private static final int MIN_TARGET_FPS = 60;
    private static final int MAX_TARGET_FPS = 240;

    // Hook bits reported by libskynoxmods (mirrors CompatibilityRegistry).
    private static final int HOOK_EGL_SWAP = 1 << 0;
    private static final int HOOK_CAMERA_SHAKE = 1 << 1;
    private static final int HOOK_PARTICLE_ENGINE = 1 << 6;

    private SkyNoxModules() {
    }

    public static boolean isSkyNoxModule(String moduleId) {
        if (moduleId == null) return false;
        switch (moduleId) {
            case ModIds.UNCAP_FPS:
            case ModIds.MOTION_BLUR:
            case ModIds.NO_HURT_CAM:
            case ModIds.PARTICLE_OPTIMIZER:
            case ModIds.FULLBRIGHT:
                return true;
            default:
                return false;
        }
    }

    /** Re-applies every persisted SkyNox module state. Called once hooks are installed. */
    public static void applySavedSettings(Context context) {
        if (context == null || !SkyNoxNative.isLoaded()) return;
        InbuiltModManager manager = InbuiltModManager.getInstance(context.getApplicationContext());
        apply(manager, ModIds.UNCAP_FPS);
        apply(manager, ModIds.MOTION_BLUR);
        apply(manager, ModIds.NO_HURT_CAM);
        apply(manager, ModIds.PARTICLE_OPTIMIZER);
        apply(manager, ModIds.FULLBRIGHT);
    }

    private static void apply(InbuiltModManager manager, String moduleId) {
        boolean enabled = manager.resolveInbuiltModEnabled(moduleId, false);
        if (enabled && !hasRequiredHook(moduleId)) {
            // The saved state cannot be honoured on this build: make sure the native flag is
            // cleared and the persisted state does not keep claiming the module is on.
            setEnabled(manager, moduleId, false);
            manager.setInbuiltModEnabled(moduleId, false);
            return;
        }
        if (!setEnabled(manager, moduleId, enabled) && enabled) {
            manager.setInbuiltModEnabled(moduleId, false);
        }
    }

    /**
     * Applies an enabled state immediately.
     *
     * @return true only when the native library is loaded and the module really applied.
     */
    public static boolean setEnabled(Context context, String moduleId, boolean enabled) {
        if (context == null) return false;
        return setEnabled(InbuiltModManager.getInstance(context.getApplicationContext()), moduleId, enabled);
    }

    private static boolean setEnabled(InbuiltModManager manager, String moduleId, boolean enabled) {
        if (!SkyNoxNative.isLoaded()) return false;
        if (enabled && !hasRequiredHook(moduleId)) return false;
        switch (moduleId) {
            case ModIds.UNCAP_FPS:
                return SkyNoxNative.setUncapVsync(enabled);
            case ModIds.MOTION_BLUR:
                return SkyNoxNative.setMotionBlur(enabled, motionBlurIntensity(manager));
            case ModIds.NO_HURT_CAM:
                return SkyNoxNative.setNoHurtCam(enabled);
            case ModIds.PARTICLE_OPTIMIZER:
                return SkyNoxNative.setParticleOptimizer(enabled);
            case ModIds.FULLBRIGHT:
                return SkyNoxNative.setFullbright(enabled, fullbrightStrength(manager));
            default:
                return false;
        }
    }

    private static boolean hasRequiredHook(String moduleId) {
        if (!SkyNoxNative.isLoaded()) return false;
        int mask = SkyNoxNative.getHookStatusMask();
        switch (moduleId) {
            case ModIds.UNCAP_FPS:
            case ModIds.MOTION_BLUR:
            case ModIds.FULLBRIGHT:
                return (mask & HOOK_EGL_SWAP) != 0;
            case ModIds.NO_HURT_CAM:
                return (mask & HOOK_CAMERA_SHAKE) != 0;
            case ModIds.PARTICLE_OPTIMIZER:
                return (mask & HOOK_PARTICLE_ENGINE) != 0;
            default:
                return false;
        }
    }

    /** Persists and applies a per-module setting. */
    public static void applyConfig(Context context, String moduleId, String key, String value) {
        if (context == null || moduleId == null || key == null) return;
        InbuiltModManager manager = InbuiltModManager.getInstance(context.getApplicationContext());

        if (ModIds.MOTION_BLUR.equals(moduleId) && CONFIG_INTENSITY.equals(key)) {
            int intensity = clampMotionBlur(parseInt(value, motionBlurIntensityPercent(manager)));
            manager.setModInt(moduleId, CONFIG_INTENSITY, intensity);
            if (manager.resolveInbuiltModEnabled(moduleId, false) && hasRequiredHook(moduleId)) {
                SkyNoxNative.setMotionBlur(true, intensity / 100f);
            }
            return;
        }

        if (ModIds.FULLBRIGHT.equals(moduleId) && CONFIG_STRENGTH.equals(key)) {
            int strength = clampFullbright(parseInt(value, fullbrightStrengthPercent(manager)));
            manager.setModInt(moduleId, CONFIG_STRENGTH, strength);
            if (manager.resolveInbuiltModEnabled(moduleId, false) && hasRequiredHook(moduleId)) {
                SkyNoxNative.setFullbright(true, strength / 100f);
            }
            return;
        }

        if (ModIds.UNCAP_FPS.equals(moduleId) && CONFIG_TARGET_FPS.equals(key)) {
            manager.setModInt(moduleId, CONFIG_TARGET_FPS,
                    clampTargetFps(parseInt(value, targetFps(manager))));
            Toast.makeText(context, R.string.skynox_uncap_restart_hint,
                    Toast.LENGTH_SHORT).show();
        }
    }

    public static int getMotionBlurIntensityPercent(Context context) {
        if (context == null) return DEFAULT_MOTION_BLUR_INTENSITY;
        return motionBlurIntensityPercent(InbuiltModManager.getInstance(context.getApplicationContext()));
    }

    public static int getFullbrightStrengthPercent(Context context) {
        if (context == null) return DEFAULT_FULLBRIGHT_STRENGTH;
        return fullbrightStrengthPercent(InbuiltModManager.getInstance(context.getApplicationContext()));
    }

    public static int getTargetFps(Context context) {
        if (context == null) return DEFAULT_TARGET_FPS;
        return targetFps(InbuiltModManager.getInstance(context.getApplicationContext()));
    }

    private static int motionBlurIntensityPercent(InbuiltModManager manager) {
        return clampMotionBlur(manager.getModInt(
                ModIds.MOTION_BLUR, CONFIG_INTENSITY, DEFAULT_MOTION_BLUR_INTENSITY));
    }

    private static float motionBlurIntensity(InbuiltModManager manager) {
        return motionBlurIntensityPercent(manager) / 100f;
    }

    private static int fullbrightStrengthPercent(InbuiltModManager manager) {
        return clampFullbright(manager.getModInt(
                ModIds.FULLBRIGHT, CONFIG_STRENGTH, DEFAULT_FULLBRIGHT_STRENGTH));
    }

    private static float fullbrightStrength(InbuiltModManager manager) {
        return fullbrightStrengthPercent(manager) / 100f;
    }

    private static int targetFps(InbuiltModManager manager) {
        return clampTargetFps(manager.getModInt(
                ModIds.UNCAP_FPS, CONFIG_TARGET_FPS, DEFAULT_TARGET_FPS));
    }

    private static int clampMotionBlur(int value) {
        return Math.max(MIN_MOTION_BLUR_INTENSITY, Math.min(MAX_MOTION_BLUR_INTENSITY, value));
    }

    private static int clampFullbright(int value) {
        return Math.max(MIN_FULLBRIGHT_STRENGTH, Math.min(MAX_FULLBRIGHT_STRENGTH, value));
    }

    private static int clampTargetFps(int value) {
        return Math.max(MIN_TARGET_FPS, Math.min(MAX_TARGET_FPS, value));
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
