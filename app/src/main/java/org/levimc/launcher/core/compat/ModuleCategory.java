package org.levimc.launcher.core.compat;

import org.levimc.launcher.R;

/** Mod Menu categories. {@link #ALL} and {@link #OTHER} are filter/fallback values, not module groups. */
public enum ModuleCategory {
    ALL(R.string.skynox_category_all),
    PVP(R.string.skynox_category_pvp),
    SURVIVAL(R.string.skynox_category_survival),
    OPTIMIZATION(R.string.skynox_category_optimization),
    HUD(R.string.skynox_category_hud),
    VISUALS(R.string.skynox_category_visuals),
    INTERFACE(R.string.skynox_category_interface),
    UTILITY(R.string.skynox_category_utility),
    OTHER(R.string.skynox_category_other);

    private final int labelRes;

    ModuleCategory(int labelRes) {
        this.labelRes = labelRes;
    }

    public int labelRes() {
        return labelRes;
    }
}
