package org.levimc.launcher.core.mods.inbuilt.overlay;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

public class ModIconHelper {
    public static int getModIcon(String modId) {
        return switch (modId) {
            case ModIds.QUICK_DROP -> R.drawable.ic_quick_drop;
            case ModIds.CAMERA_PERSPECTIVE -> R.drawable.ic_camera;
            case ModIds.TOGGLE_HUD -> R.drawable.ic_toggle_hud_normal;
            case ModIds.AUTO_SPRINT -> R.drawable.ic_sprint_normal;
            case ModIds.CHICK_PET -> R.drawable.chick_idle_1;
            case ModIds.ZOOM -> R.drawable.ic_zoom_normal;
            case ModIds.FPS_DISPLAY -> R.drawable.ic_fps;
            case ModIds.CPS_DISPLAY -> R.drawable.ic_cps;
            case ModIds.SNAPLOOK -> R.drawable.ic_snaplook_normal;
            case ModIds.VIRTUAL_CURSOR -> R.drawable.ic_virtual_cursor;
            case ModIds.GYRO -> R.drawable.ic_gyro_normal;
            case ModIds.POJAV_CONTROLS -> R.drawable.ic_pojav_controls;
            case ModIds.MORE_BUTTONS -> R.drawable.ic_more_buttons_normal;
            case ModIds.HOTBAR_SLOT -> R.drawable.ic_hotbar_slot;
            case ModIds.UNCAP_FPS -> R.drawable.ic_uncap_fps;
            case ModIds.MOTION_BLUR -> R.drawable.ic_motion_blur;
            case ModIds.NO_HURT_CAM -> R.drawable.ic_no_hurt_cam;
            case ModIds.PARTICLE_OPTIMIZER -> R.drawable.ic_low_graphics;
            case ModIds.FULLBRIGHT -> R.drawable.ic_fullbright;
            case ModIds.ARMOR_HUD -> R.drawable.ic_armor_hud;
            case ModIds.CUSTOM_CROSSHAIR -> R.drawable.ic_crosshair;
            case ModIds.DIRECTION_HUD -> R.drawable.ic_world_location;
            case ModIds.BOW_INDICATOR -> R.drawable.ic_cps;
            case ModIds.CLOCK_COMPASS -> R.drawable.ic_sun;
            case ModIds.JAVA_HAND_SWING -> R.drawable.ic_sprint_normal;
            case ModIds.SHADER_PACKS -> R.drawable.ic_sun;
            case ModIds.COORDINATES_HUD -> R.drawable.ic_world_location;
            case ModIds.SPEED_HUD -> R.drawable.ic_sprint_normal;
            case ModIds.FRAME_TIME_HUD -> R.drawable.ic_monitor;
            case ModIds.KEYSTROKES_HUD -> R.drawable.ic_keystrokes;
            default -> R.drawable.ic_settings;
        };
    }
}
