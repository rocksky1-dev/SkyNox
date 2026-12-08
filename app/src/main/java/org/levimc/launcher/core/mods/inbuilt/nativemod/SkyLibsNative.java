package org.levimc.launcher.core.mods.inbuilt.nativemod;

/**
 * Low-level bridge to libskylibs (linked into libskynoxmods).
 *
 * <p>Every call is guarded: the library is absent on unsupported ABIs and during early
 * startup, and a missing symbol must never crash the launcher.</p>
 */
public final class SkyLibsNative {
    private SkyLibsNative() {}

    private static boolean ready() {
        return SkyNoxNative.loadLibrary();
    }

    public static boolean isAvailable() {
        return ready();
    }

    public static String getLastError() {
        if (!ready()) return "";
        try {
            String value = nativeGetLastError();
            return value == null ? "" : value;
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static String getMinecraftVersion() {
        if (!ready()) return "";
        try {
            String value = nativeGetMinecraftVersion();
            return value == null ? "" : value;
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static String getRendererInfo() {
        if (!ready()) return "";
        try {
            String value = nativeGetRendererInfo();
            return value == null ? "" : value;
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static int getAndroidApiLevel() {
        if (!ready()) return 0;
        try {
            return nativeGetAndroidApiLevel();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static int getCapabilities() {
        if (!ready()) return 0;
        try {
            return nativeGetCapabilities();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static int getHookStatus() {
        if (!ready()) return 0;
        try {
            return nativeGetHookStatus();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static boolean isVersionAtLeast(String version, String target) {
        if (!ready() || version == null || target == null) return false;
        try {
            return nativeIsVersionAtLeast(version, target);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isModuleSupported(int moduleId) {
        if (!ready()) return false;
        try {
            return nativeIsModuleSupported(moduleId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setModuleEnabled(int moduleId, boolean enabled) {
        if (!ready()) return false;
        try {
            return nativeSetModuleEnabled(moduleId, enabled);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isModuleEnabled(int moduleId) {
        if (!ready()) return false;
        try {
            return nativeIsModuleEnabled(moduleId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void setModuleFloat(int moduleId, float value) {
        if (!ready()) return;
        try {
            nativeSetModuleFloat(moduleId, value);
        } catch (Throwable ignored) {
        }
    }

    public static float getModuleFloat(int moduleId) {
        if (!ready()) return 0f;
        try {
            return nativeGetModuleFloat(moduleId);
        } catch (Throwable ignored) {
            return 0f;
        }
    }

    public static void setInWorld(boolean inWorld) {
        if (!ready()) return;
        try {
            nativeSetInWorld(inWorld);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isInWorld() {
        if (!ready()) return false;
        try {
            return nativeIsInWorld();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isShaderKindSupported(int kind) {
        if (!ready()) return false;
        try {
            return nativeIsShaderKindSupported(kind);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static int getShaderTier() {
        if (!ready()) return 0;
        try {
            return nativeGetShaderTier();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static native String nativeGetLastError();

    private static native String nativeGetMinecraftVersion();

    private static native String nativeGetRendererInfo();

    private static native int nativeGetAndroidApiLevel();

    private static native int nativeGetCapabilities();

    private static native int nativeGetHookStatus();

    private static native boolean nativeIsVersionAtLeast(String version, String target);

    private static native boolean nativeIsModuleSupported(int moduleId);

    private static native boolean nativeSetModuleEnabled(int moduleId, boolean enabled);

    private static native boolean nativeIsModuleEnabled(int moduleId);

    private static native void nativeSetModuleFloat(int moduleId, float value);

    private static native float nativeGetModuleFloat(int moduleId);

    private static native void nativeSetInWorld(boolean inWorld);

    private static native boolean nativeIsInWorld();

    private static native boolean nativeIsShaderKindSupported(int kind);

    private static native int nativeGetShaderTier();
}
