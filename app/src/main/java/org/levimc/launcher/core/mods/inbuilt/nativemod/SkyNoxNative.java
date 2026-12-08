package org.levimc.launcher.core.mods.inbuilt.nativemod;

import android.os.Build;

public final class SkyNoxNative {
    private static volatile boolean loaded = false;

    private SkyNoxNative() {}

    public static synchronized boolean loadLibrary() {
        if (loaded) return true;
        try {
            System.loadLibrary("skynoxmods");
            loaded = true;
            return true;
        } catch (UnsatisfiedLinkError ignored) {
            return false;
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static boolean initHooks() {
        return initHooks("");
    }

    public static boolean initHooks(String minecraftVersion) {
        if (!loadLibrary()) return false;
        try {
            return nativeInitWithVersion(
                    minecraftVersion == null ? "" : minecraftVersion,
                    Build.VERSION.SDK_INT);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setUncapVsync(boolean enabled) {
        if (!loadLibrary()) return false;
        try {
            return nativeSetUncapVsync(enabled);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setMotionBlur(boolean enabled, float intensity) {
        if (!loadLibrary()) return false;
        try {
            return nativeSetMotionBlur(enabled, intensity);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setFullbright(boolean enabled, float strength) {
        if (!loadLibrary()) return false;
        try {
            return nativeSetFullbright(enabled, strength);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setNoHurtCam(boolean enabled) {
        if (!loadLibrary()) return false;
        try {
            return nativeSetNoHurtCam(enabled);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void setThirdPersonNametag(boolean enabled) {
        if (!loadLibrary()) return;
        try {
            nativeSetThirdPersonNametag(enabled);
        } catch (Throwable ignored) {}
    }

    public static boolean setParticleOptimizer(boolean enabled) {
        if (!loadLibrary()) return false;
        try {
            return nativeSetParticleOptimizer(enabled);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void setAnimationOptimizer(boolean enabled) {
        if (!loadLibrary()) return;
        try {
            nativeSetAnimationOptimizer(enabled);
        } catch (Throwable ignored) {}
    }

    public static void setCustomFog(boolean enabled) {
        if (!loadLibrary()) return;
        try {
            nativeSetCustomFog(enabled);
        } catch (Throwable ignored) {}
    }

    public static void setFreecam(boolean enabled, float dx, float dy, float dz) {
        if (!loadLibrary()) return;
        try {
            nativeSetFreecam(enabled, dx, dy, dz);
        } catch (Throwable ignored) {}
    }

    /**
     * Tells SkyLibs whether Minecraft is currently showing gameplay (a world or
     * server) rather than a menu. All frame-cost modules gate on this.
     */
    public static void setGameplayActive(boolean active) {
        if (!loadLibrary()) return;
        try {
            nativeSetGameplayActive(active);
        } catch (Throwable ignored) {}
    }

    public static boolean isGameplayActive() {
        if (!loaded) return false;
        try {
            return nativeIsGameplayActive();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isInGameHudActive() {
        if (!loaded) return false;
        try {
            return nativeIsInGameHudActive();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean getCameraPos(float[] outPos) {
        if (!loaded || outPos == null || outPos.length < 3) return false;
        try {
            return nativeGetCameraPos(outPos);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static float getSpeedBps() {
        if (!loaded) return 0f;
        try {
            return nativeGetSpeedBps();
        } catch (Throwable ignored) {
            return 0f;
        }
    }

    public static float getFrameTimeMs() {
        if (!loaded) return 0f;
        try {
            return nativeGetFrameTimeMs();
        } catch (Throwable ignored) {
            return 0f;
        }
    }

    public static int getNativeFps() {
        if (!loaded) return 0;
        try {
            return nativeGetNativeFps();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static int getHookStatusMask() {
        if (!loaded) return 0;
        try {
            return nativeGetHookStatusMask();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static void trimMemory() {
        if (!loadLibrary()) return;
        try {
            nativeTrimMemory();
        } catch (Throwable ignored) {}
    }

    private static native boolean nativeInitWithVersion(String minecraftVersion, int sdkInt);
    private static native boolean nativeInit();
    private static native boolean nativeSetUncapVsync(boolean enabled);
    private static native boolean nativeSetMotionBlur(boolean enabled, float intensity);
    private static native boolean nativeSetFullbright(boolean enabled, float strength);
    private static native boolean nativeSetNoHurtCam(boolean enabled);
    private static native void nativeSetThirdPersonNametag(boolean enabled);
    private static native boolean nativeSetParticleOptimizer(boolean enabled);
    private static native void nativeSetAnimationOptimizer(boolean enabled);
    private static native void nativeSetCustomFog(boolean enabled);
    private static native void nativeSetFreecam(boolean enabled, float dx, float dy, float dz);
    private static native void nativeSetGameplayActive(boolean active);
    private static native boolean nativeIsGameplayActive();
    private static native boolean nativeIsInGameHudActive();
    private static native boolean nativeGetCameraPos(float[] outPos);
    private static native float nativeGetSpeedBps();
    private static native float nativeGetFrameTimeMs();
    private static native int nativeGetNativeFps();
    private static native int nativeGetHookStatusMask();
    private static native void nativeTrimMemory();
}
