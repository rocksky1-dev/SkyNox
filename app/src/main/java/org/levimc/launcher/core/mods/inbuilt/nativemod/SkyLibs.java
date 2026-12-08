package org.levimc.launcher.core.mods.inbuilt.nativemod;

import java.util.Locale;

/**
 * High-level view of the SkyLibs native runtime. It exposes the real hook/capability
 * state so the UI can mark modules unsupported instead of pretending they work.
 */
public final class SkyLibs {
    public static final int MODULE_UNCAP_FPS = 0;
    public static final int MODULE_MOTION_BLUR = 1;
    public static final int MODULE_NO_HURT_CAM = 2;
    public static final int MODULE_PARTICLE_OPTIMIZER = 3;
    public static final int MODULE_FULLBRIGHT = 4;

    public static final int CAP_INITIALIZED = 1 << 0;
    public static final int CAP_EGL_HOOK = 1 << 1;
    public static final int CAP_RENDERER_INFO = 1 << 2;
    public static final int CAP_POST_FX = 1 << 3;
    public static final int CAP_LEVEL_CAMERA = 1 << 4;

    private SkyLibs() {}

    public static boolean isLoaded() {
        return SkyLibsNative.isAvailable();
    }

    public static int getCapabilities() {
        return SkyLibsNative.getCapabilities();
    }

    public static boolean hasCapability(int capability) {
        return (getCapabilities() & capability) != 0;
    }

    public static String getRendererInfo() {
        return SkyLibsNative.getRendererInfo();
    }

    public static String getLastError() {
        return SkyLibsNative.getLastError();
    }

    public static boolean isVersionAtLeast(String version, String targetVersion) {
        if (version == null || targetVersion == null) return false;
        return SkyLibsNative.isVersionAtLeast(version, targetVersion);
    }

    public static boolean isModuleSupported(int moduleId) {
        return SkyLibsNative.isModuleSupported(moduleId);
    }

    public static boolean setModuleEnabled(int moduleId, boolean enabled) {
        return SkyLibsNative.setModuleEnabled(moduleId, enabled);
    }

    public static boolean isModuleEnabled(int moduleId) {
        return SkyLibsNative.isModuleEnabled(moduleId);
    }

    public static void setModuleStrength(int moduleId, float strength) {
        SkyLibsNative.setModuleFloat(moduleId, Math.max(0f, Math.min(1f, strength)));
    }

    public static float getModuleStrength(int moduleId) {
        return SkyLibsNative.getModuleFloat(moduleId);
    }

    public static void setGameplayActive(boolean active) {
        SkyLibsNative.setInWorld(active);
    }

    public static boolean isGameplayActive() {
        return SkyLibsNative.isInWorld();
    }

    public static boolean isShaderKindSupported(int kind) {
        return SkyLibsNative.isShaderKindSupported(kind);
    }

    public static int getShaderTier() {
        return SkyLibsNative.getShaderTier();
    }

    public static int moduleIdFor(String moduleKey) {
        if (moduleKey == null) return -1;
        switch (moduleKey.toLowerCase(Locale.US)) {
            case "uncap_fps":
                return MODULE_UNCAP_FPS;
            case "motion_blur":
                return MODULE_MOTION_BLUR;
            case "no_hurt_cam":
                return MODULE_NO_HURT_CAM;
            case "particle_optimizer":
                return MODULE_PARTICLE_OPTIMIZER;
            case "fullbright":
                return MODULE_FULLBRIGHT;
            default:
                return -1;
        }
    }
}
