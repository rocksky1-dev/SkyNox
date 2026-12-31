package org.levimc.launcher.core.compat;

import android.content.Context;

import org.levimc.launcher.R;
import org.levimc.launcher.core.minecraft.MinecraftVersion;
import org.levimc.launcher.core.mods.inbuilt.UnifiedMod;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.InbuiltModsNative;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxNative;

import java.util.List;

/**
 * Central compatibility registry.
 *
 * <p>It combines the detected Minecraft version with the native components that are actually
 * loaded in this process, then publishes a {@link FeatureState} per module. Nothing here
 * promises support that was not observed at runtime.</p>
 */
public final class CompatibilityRegistry {

    /** Oldest Minecraft Bedrock build the launcher allows launching. */
    public static final String MINIMUM_MINECRAFT_VERSION = "1.21.80";

    /** Native SkyNox hook bits reported by libskynoxmods (see skynox_mods.cpp). */
    public static final int HOOK_EGL_SWAP = 1 << 0;
    public static final int HOOK_CAMERA_SHAKE = 1 << 1;
    public static final int HOOK_ARMOR_HUD = 1 << 2;
    public static final int HOOK_HUD_EFFECTS = 1 << 3;
    public static final int HOOK_NAMETAG = 1 << 4;
    public static final int HOOK_LEVEL_CAMERA = 1 << 5;
    public static final int HOOK_PARTICLE_ENGINE = 1 << 6;
    public static final int HOOK_FOG_MANAGER = 1 << 7;

    private enum Requirement {
        JAVA_ONLY,
        INBUILT_NATIVE,
        SKYNOX_EGL,
        SKYNOX_CAMERA_SHAKE,
        SKYNOX_PARTICLE_ENGINE,
        SKYNOX_LEVEL_CAMERA,
        PRELOADER_INPUT,
        PACK_BASED,
        SHADER_MANAGER
    }

    private CompatibilityRegistry() {
    }

    /** Evaluates every module in the list and stores the verdict on the module itself. */
    public static void apply(List<UnifiedMod> mods, Context context, String minecraftVersion) {
        if (mods == null || context == null) return;

        boolean inbuiltNativeLoaded = InbuiltModsNative.isLoaded();
        boolean skyNoxLoaded = SkyNoxNative.isLoaded();
        int hookMask = skyNoxLoaded ? SkyNoxNative.getHookStatusMask() : 0;

        for (UnifiedMod mod : mods) {
            if (mod == null) continue;
            mod.setCompatibility(evaluate(context, mod, minecraftVersion,
                    inbuiltNativeLoaded, skyNoxLoaded, hookMask));
        }
    }

    private static ModuleCompatibility evaluate(Context context, UnifiedMod mod,
                                                String minecraftVersion,
                                                boolean inbuiltNativeLoaded,
                                                boolean skyNoxLoaded,
                                                int hookMask) {
        String version = minecraftVersion == null ? "" : minecraftVersion.trim();
        boolean versionKnown = !version.isEmpty();
        boolean versionSupported = versionKnown
                && MinecraftVersion.isAtLeast(version, MINIMUM_MINECRAFT_VERSION);

        if (mod.getSource() == UnifiedMod.Source.EXTERNAL) {
            return ModuleCompatibility.of(FeatureState.EXPERIMENTAL,
                    context.getString(R.string.skynox_compat_reason_external));
        }

        if (!versionKnown) {
            return ModuleCompatibility.of(FeatureState.EXPERIMENTAL,
                    context.getString(R.string.skynox_compat_reason_unknown_version));
        }
        if (!versionSupported) {
            return ModuleCompatibility.of(FeatureState.UNSUPPORTED,
                    context.getString(R.string.skynox_compat_reason_min_version,
                            version, MINIMUM_MINECRAFT_VERSION));
        }

        Requirement requirement = requirementFor(mod.getId());
        switch (requirement) {
            case JAVA_ONLY:
                // These modules only use launcher-side Android APIs that are present on every
                // supported Android version; no game-internal API is involved.
                return ModuleCompatibility.of(FeatureState.SUPPORTED, "");

            case INBUILT_NATIVE:
                if (!inbuiltNativeLoaded) {
                    return ModuleCompatibility.of(FeatureState.UNSUPPORTED,
                            context.getString(R.string.skynox_compat_reason_native_unavailable));
                }
                return ModuleCompatibility.of(FeatureState.EXPERIMENTAL,
                        context.getString(R.string.skynox_compat_reason_native_unverified, version));

            case SKYNOX_EGL:
                return skyNoxHook(context, skyNoxLoaded, hookMask, HOOK_EGL_SWAP, version);
            case SKYNOX_CAMERA_SHAKE:
                return skyNoxHook(context, skyNoxLoaded, hookMask, HOOK_CAMERA_SHAKE, version);
            case SKYNOX_PARTICLE_ENGINE:
                return skyNoxHook(context, skyNoxLoaded, hookMask, HOOK_PARTICLE_ENGINE, version);
            case SKYNOX_LEVEL_CAMERA:
                return skyNoxHook(context, skyNoxLoaded, hookMask, HOOK_LEVEL_CAMERA, version);

            case PRELOADER_INPUT:
                return ModuleCompatibility.of(FeatureState.EXPERIMENTAL,
                        context.getString(R.string.skynox_compat_reason_preloader_input));

            case PACK_BASED:
                return ModuleCompatibility.of(FeatureState.EXPERIMENTAL,
                        context.getString(R.string.skynox_compat_reason_pack_reload));

            case SHADER_MANAGER:
                return ModuleCompatibility.of(FeatureState.EXPERIMENTAL,
                        context.getString(R.string.skynox_compat_reason_shader_engine, version));

            default:
                return ModuleCompatibility.of(FeatureState.EXPERIMENTAL, "");
        }
    }

    private static ModuleCompatibility skyNoxHook(Context context, boolean loaded,
                                                  int hookMask, int requiredBit,
                                                  String version) {
        if (!loaded) {
            return ModuleCompatibility.of(FeatureState.UNSUPPORTED,
                    context.getString(R.string.skynox_compat_reason_hook_library_missing));
        }
        if ((hookMask & requiredBit) == 0) {
            return ModuleCompatibility.of(FeatureState.UNSUPPORTED,
                    context.getString(R.string.skynox_compat_reason_hook_missing));
        }
        return ModuleCompatibility.of(FeatureState.EXPERIMENTAL,
                context.getString(R.string.skynox_compat_reason_hook_unverified, version));
    }

    private static Requirement requirementFor(String moduleId) {
        if (moduleId == null) return Requirement.INBUILT_NATIVE;
        switch (moduleId) {
            case ModIds.CPS_DISPLAY:
            case ModIds.TOGGLE_HUD:
            case ModIds.CHICK_PET:
            case ModIds.KEYSTROKES_HUD:
                return Requirement.JAVA_ONLY;
            case ModIds.UNCAP_FPS:
            case ModIds.MOTION_BLUR:
            case ModIds.FULLBRIGHT:
            case ModIds.FRAME_TIME_HUD:
                return Requirement.SKYNOX_EGL;
            case ModIds.COORDINATES_HUD:
            case ModIds.SPEED_HUD:
                return Requirement.SKYNOX_LEVEL_CAMERA;
            case ModIds.NO_HURT_CAM:
                return Requirement.SKYNOX_CAMERA_SHAKE;
            case ModIds.PARTICLE_OPTIMIZER:
                return Requirement.SKYNOX_PARTICLE_ENGINE;
            case ModIds.ARMOR_HUD:
            case ModIds.CUSTOM_CROSSHAIR:
            case ModIds.DIRECTION_HUD:
            case ModIds.BOW_INDICATOR:
            case ModIds.CLOCK_COMPASS:
                return Requirement.PACK_BASED;
            case ModIds.JAVA_HAND_SWING:
                return Requirement.PRELOADER_INPUT;
            case ModIds.SHADER_PACKS:
                return Requirement.SHADER_MANAGER;
            default:
                return Requirement.INBUILT_NATIVE;
        }
    }
}
