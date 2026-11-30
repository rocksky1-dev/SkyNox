package org.levimc.launcher.core.mods.inbuilt.nativemod;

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
        if (!loadLibrary()) return false;
        try {
            return nativeInit();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void setUncapVsync(boolean enabled) {
        if (!loadLibrary()) return;
        try {
            nativeSetUncapVsync(enabled);
        } catch (Throwable ignored) {}
    }

    public static void setMotionBlur(boolean enabled, float intensity) {
        if (!loadLibrary()) return;
        try {
            nativeSetMotionBlur(enabled, intensity);
        } catch (Throwable ignored) {}
    }

    public static void setNoHurtCam(boolean enabled) {
        if (!loadLibrary()) return;
        try {
            nativeSetNoHurtCam(enabled);
        } catch (Throwable ignored) {}
    }

    public static void setThirdPersonNametag(boolean enabled) {
        if (!loadLibrary()) return;
        try {
            nativeSetThirdPersonNametag(enabled);
        } catch (Throwable ignored) {}
    }

    public static void setParticleOptimizer(boolean enabled) {
        if (!loadLibrary()) return;
        try {
            nativeSetParticleOptimizer(enabled);
        } catch (Throwable ignored) {}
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

    public static boolean isInGameHudActive() {
        if (!loaded) return true;
        try {
            return nativeIsInGameHudActive();
        } catch (Throwable ignored) {
            return true;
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

    private static native boolean nativeInit();
    private static native void nativeSetUncapVsync(boolean enabled);
    private static native void nativeSetMotionBlur(boolean enabled, float intensity);
    private static native void nativeSetNoHurtCam(boolean enabled);
    private static native void nativeSetThirdPersonNametag(boolean enabled);
    private static native void nativeSetParticleOptimizer(boolean enabled);
    private static native void nativeSetAnimationOptimizer(boolean enabled);
    private static native void nativeSetCustomFog(boolean enabled);
    private static native void nativeSetFreecam(boolean enabled, float dx, float dy, float dz);
    private static native boolean nativeIsInGameHudActive();
    private static native boolean nativeGetCameraPos(float[] outPos);
    private static native float nativeGetSpeedBps();
    private static native float nativeGetFrameTimeMs();
    private static native int nativeGetNativeFps();
    private static native int nativeGetHookStatusMask();
    private static native void nativeTrimMemory();
}
