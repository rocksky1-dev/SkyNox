package org.levimc.launcher.core.mods.inbuilt.overlay;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

public final class ModIconHelper {
    private ModIconHelper() {}

    public static int getModIcon(String modId) {
        if (modId == null) return R.drawable.ic_settings;
        return switch (modId) {
            case ModIds.QUICK_DROP -> R.drawable.ic_quick_drop;
            case ModIds.CAMERA_PERSPECTIVE -> R.drawable.ic_camera;
            case ModIds.TOGGLE_HUD -> R.drawable.ic_toggle_hud_normal;
            case ModIds.AUTO_SPRINT -> R.drawable.ic_sprint_normal;
            case ModIds.CHICK_PET -> R.drawable.chick_idle_1;
            case ModIds.ZOOM -> R.drawable.ic_zoom_normal;
            case ModIds.FPS_DISPLAY -> R.drawable.ic_fps;
            case ModIds.UNCAP_FPS -> R.drawable.ic_uncap_fps;
            case ModIds.CPS_DISPLAY -> R.drawable.ic_cps;
            case ModIds.SNAPLOOK -> R.drawable.ic_snaplook_normal;
            case ModIds.VIRTUAL_CURSOR -> R.drawable.ic_virtual_cursor;
            case ModIds.GYRO -> R.drawable.ic_gyro_normal;
            case ModIds.POJAV_CONTROLS -> R.drawable.ic_pojav_controls;
            case ModIds.MORE_BUTTONS -> R.drawable.ic_more_buttons_normal;
            case ModIds.HOTBAR_SLOT -> R.drawable.ic_hotbar_slot;
            case ModIds.KEYSTROKES -> R.drawable.ic_keystrokes;
            case ModIds.FPS_BOOST -> R.drawable.ic_ui_bolt;
            case ModIds.FULLBRIGHT -> R.drawable.ic_sun;
            case ModIds.NO_VIEW_BOBBING -> R.drawable.ic_hud;
            case ModIds.SESSION_TIMER -> R.drawable.ic_ui_schedule;
            case ModIds.DEVICE_STATS -> R.drawable.ic_device_info;
            case ModIds.MOTION_BLUR -> R.drawable.ic_ui_image;
            case ModIds.NO_HURT_CAM -> R.drawable.ic_ui_camera;
            case ModIds.FREECAM -> R.drawable.ic_ui_camera;
            case ModIds.MINIMAP -> R.drawable.ic_world_location;
            case ModIds.COORDINATES_HUD -> R.drawable.ic_world_location;
            case ModIds.CLOCK_HUD -> R.drawable.ic_clock_hud;
            case ModIds.STOPWATCH -> R.drawable.ic_ui_schedule;
            case ModIds.SPEED_HUD -> R.drawable.ic_ui_bolt;
            case ModIds.FPS_GRAPH -> R.drawable.ic_monitor;
            case ModIds.PING_DISPLAY -> R.drawable.ic_server;
            case ModIds.RESOURCE_WARNINGS -> R.drawable.ic_monitor;
            case ModIds.CUSTOM_CROSSHAIR -> R.drawable.ic_crosshair;
            case ModIds.LOW_GRAPHICS -> R.drawable.ic_low_graphics;
            case ModIds.PARTICLE_OPTIMIZER -> R.drawable.ic_ui_tune;
            case ModIds.ARMOR_HUD -> R.drawable.ic_hud;
            case ModIds.SKYNOX_NAMETAG -> R.drawable.ic_star;
            case ModIds.NAMETAG_SHADOW -> R.drawable.ic_moon;
            case ModIds.CUSTOM_NAME_COLOR -> R.drawable.ic_ui_palette;
            case ModIds.TARGET_HUD -> R.drawable.ic_crosshair;
            case ModIds.COMBO_COUNTER -> R.drawable.ic_ui_bolt;
            case ModIds.HIT_ANIMATION -> R.drawable.ic_ui_bolt;
            case ModIds.TOTEM_COUNTER -> R.drawable.ic_star;
            case ModIds.DIRECTION_HUD -> R.drawable.ic_world_location;
            case ModIds.BIOME_HUD -> R.drawable.ic_world;
            case ModIds.POTION_HUD -> R.drawable.ic_ui_heart;
            case ModIds.INVENTORY_HUD -> R.drawable.ic_modmenu_layers;
            case ModIds.ITEM_COOLDOWN -> R.drawable.ic_ui_schedule;
            case ModIds.FRAME_TIME -> R.drawable.ic_monitor;
            case ModIds.PERFORMANCE_MONITOR -> R.drawable.ic_monitor;
            case ModIds.ANIMATION_OPTIMIZER -> R.drawable.ic_ui_bolt;
            case ModIds.CUSTOM_PARTICLES -> R.drawable.ic_star;
            case ModIds.HIT_COLOR -> R.drawable.ic_ui_palette;
            case ModIds.BLOCK_OUTLINE -> R.drawable.ic_world_selection;
            case ModIds.CUSTOM_SKY -> R.drawable.ic_sun;
            case ModIds.CUSTOM_FOG -> R.drawable.ic_moon;
            case ModIds.TIME_CHANGER -> R.drawable.ic_clock_hud;
            case ModIds.DAMAGE_INDICATOR -> R.drawable.ic_ui_heart;
            case ModIds.HUD_EDITOR -> R.drawable.ic_modmenu_edit;
            case ModIds.UI_SCALE -> R.drawable.ic_modmenu_resize;
            case ModIds.CUSTOM_THEME -> R.drawable.ic_modmenu_palette;
            case ModIds.COLOR_PICKER -> R.drawable.ic_ui_palette;
            case ModIds.BLUR_EFFECT -> R.drawable.ic_ui_image;
            case ModIds.CUSTOM_NOTIFICATIONS -> R.drawable.ic_modmenu_bell;
            case ModIds.MODULE_SEARCH -> R.drawable.ic_modmenu_search;
            case ModIds.PROFILE_MANAGER -> R.drawable.ic_save;
            case ModIds.ARROW_COUNTER -> R.drawable.ic_ui_arrow_forward;
            case ModIds.TOGGLE_SOUNDS -> R.drawable.ic_notifications;
            case ModIds.RESET_LAYOUT -> R.drawable.ic_modmenu_reset;
            default -> R.drawable.ic_settings;
        };
    }
}
