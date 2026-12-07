package org.levimc.launcher.core.compat;

/** Immutable compatibility verdict for one module on the active Minecraft build. */
public final class ModuleCompatibility {
    private final FeatureState state;
    private final String detail;

    private ModuleCompatibility(FeatureState state, String detail) {
        this.state = state;
        this.detail = detail == null ? "" : detail;
    }

    public static ModuleCompatibility of(FeatureState state, String detail) {
        return new ModuleCompatibility(state == null ? FeatureState.EXPERIMENTAL : state, detail);
    }

    public FeatureState getState() {
        return state;
    }

    public String getDetail() {
        return detail;
    }

    public boolean isBlocking() {
        return state == FeatureState.UNSUPPORTED;
    }
}
