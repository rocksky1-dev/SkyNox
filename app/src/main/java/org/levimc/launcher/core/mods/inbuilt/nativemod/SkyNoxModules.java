package org.levimc.launcher.core.mods.inbuilt.nativemod;

import android.content.Context;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

/**
 * Bridges the SkyNox Mod Menu modules to libskynoxmods.
 *
 * <p>Every method is a no-op until the native library has been loaded and its hooks were
 * installed by the runtime preparer; callers must gate on compatibility before enabling.</p>
 */
public final class SkyNoxModules {

    public static final String CONFIG_INTENSITY = "intensity";
    private static final int DEFAULT_MOTION_BLUR_INTENSITY = 45;
    private static final int MIN_MOTION_BLUR_INTENSITY = 5;
    private static final int MAX_MOTION_BLUR_INTENSITY = 85;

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
    }

    private static void apply(InbuiltModManager manager, String moduleId) {
        boolean enabled = manager.resolveInbuiltModEnabled(moduleId, false);
        if (enabled && !hasRequiredHook(moduleId)) {
            // The saved state cannot be honoured on this build: make sure the native flag is
            // cleared instead of leaving a half-applied module behind.
            setEnabled(manager, moduleId, false);
            return;
        }
        setEnabled(manager, moduleId, enabled);
    }

    /**
     * Applies an enabled state immediately.
     *
     * @return true only when the native library is loaded and the call could be dispatched.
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
                SkyNoxNative.setUncapVsync(enabled);
                return true;
            case ModIds.MOTION_BLUR:
                SkyNoxNative.setMotionBlur(enabled, motionBlurIntensity(manager));
                return true;
            case ModIds.NO_HURT_CAM:
                SkyNoxNative.setNoHurtCam(enabled);
                return true;
            case ModIds.PARTICLE_OPTIMIZER:
                SkyNoxNative.setParticleOptimizer(enabled);
                return true;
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
                return (mask & HOOK_EGL_SWAP) != 0;
            case ModIds.NO_HURT_CAM:
                return (mask & HOOK_CAMERA_SHAKE) != 0;
            case ModIds.PARTICLE_OPTIMIZER:
                return (mask & HOOK_PARTICLE_ENGINE) != 0;
            default:
                return false;
        }
    }

    /** Persists and applies a per-module setting. Currently only motion blur has one. */
    public static void applyConfig(Context context, String moduleId, String key, String value) {
        if (context == null || moduleId == null || key == null) return;
        InbuiltModManager manager = InbuiltModManager.getInstance(context.getApplicationContext());
        if (!ModIds.MOTION_BLUR.equals(moduleId) || !CONFIG_INTENSITY.equals(key)) return;

        int intensity = clampMotionBlur(parseInt(value, motionBlurIntensityPercent(manager)));
        manager.setModInt(moduleId, CONFIG_INTENSITY, intensity);
        if (manager.resolveInbuiltModEnabled(moduleId, false) && hasRequiredHook(moduleId)) {
            SkyNoxNative.setMotionBlur(true, intensity / 100f);
        }
    }

    public static int getMotionBlurIntensityPercent(Context context) {
        if (context == null) return DEFAULT_MOTION_BLUR_INTENSITY;
        return motionBlurIntensityPercent(InbuiltModManager.getInstance(context.getApplicationContext()));
    }

    private static int motionBlurIntensityPercent(InbuiltModManager manager) {
        return clampMotionBlur(manager.getModInt(
                ModIds.MOTION_BLUR, CONFIG_INTENSITY, DEFAULT_MOTION_BLUR_INTENSITY));
    }

    private static float motionBlurIntensity(InbuiltModManager manager) {
        return motionBlurIntensityPercent(manager) / 100f;
    }

    private static int clampMotionBlur(int value) {
        return Math.max(MIN_MOTION_BLUR_INTENSITY, Math.min(MAX_MOTION_BLUR_INTENSITY, value));
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
