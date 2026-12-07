package org.levimc.launcher.core.compat;

import org.levimc.launcher.R;

/**
 * Three-state compatibility result for every module, as shown in the SkyNox Mod Menu.
 * A module is never labelled {@link #SUPPORTED} unless the runtime checks it depends on
 * actually passed on this device and this Minecraft build.
 */
public enum FeatureState {
    SUPPORTED(R.string.skynox_compat_supported),
    EXPERIMENTAL(R.string.skynox_compat_experimental),
    UNSUPPORTED(R.string.skynox_compat_unsupported);

    private final int labelRes;

    FeatureState(int labelRes) {
        this.labelRes = labelRes;
    }

    public int labelRes() {
        return labelRes;
    }
}
