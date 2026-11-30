package org.levimc.launcher.core.mods.inbuilt;

import android.app.Activity;
import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.overlay.InbuiltOverlayManager;
import org.levimc.launcher.core.mods.inbuilt.overlay.MoreButtonsEditor;

import java.util.ArrayList;
import java.util.List;

public final class InbuiltModuleProvider {
    private static final String GROUP_ID = "inbuilt";
    private static final String MOD_ID = "inbuilt";

    private static final String CFG_OVERLAY_SIZE = "overlay_size";
    private static final String CFG_OVERLAY_OPACITY = "overlay_opacity";
    private static final String CFG_OVERLAY_LOCK = "overlay_lock";
    private static final String CFG_OVERLAY_SHOW_EVERYWHERE = "overlay_show_everywhere";
    private static final String CFG_HIDE_LAUNCHER_HUD = "hide_launcher_hud";
    private static final String CFG_ACTIVATION_KEYBIND = "activation_keybind";
    private static final String CFG_EDIT_CONTROLS = "edit_controls";
    private static final String CFG_AUTO_SPRINT_KEYBIND = "auto_sprint_keybind";
    private static final String CFG_CURSOR_SENSITIVITY = "cursor_sensitivity";
    private static final String CFG_ZOOM_LEVEL = "zoom_level";
    private static final String CFG_ZOOM_TRANSITION = "zoom_transition";
    private static final String CFG_ZOOM_KEYBIND = "zoom_keybind";
    private static final String CFG_GYRO_SENSITIVITY_MULTIPLIER = "gyro_sensitivity_multiplier";
    private static final String CFG_GYRO_SENSITIVITY_X = "gyro_sensitivity_x";
    private static final String CFG_GYRO_SENSITIVITY_Y = "gyro_sensitivity_y";
    private static final String CFG_GYRO_INVERT_X = "gyro_invert_x";
    private static final String CFG_GYRO_INVERT_Y = "gyro_invert_y";
    private static final String CFG_GYRO_DEADZONE = "gyro_deadzone";
    private static final String CFG_HOTBAR_ITEM_ICONS = "hotbar_item_icons";
    private static final String CFG_HOTBAR_ITEM_COUNTS = "hotbar_item_counts";
    private static final String CFG_HOTBAR_SLOT_PREFIX = "hotbar_slot_";
    private static final String CFG_HOTBAR_SLOT_ENABLED = "enabled";
    private static final String CFG_HOTBAR_SLOT_SIZE = "size";
    private static final String CFG_HOTBAR_SLOT_OPACITY = "opacity";

    private InbuiltModuleProvider() {
    }

    public static List<UnifiedMod> load(Activity activity) {
        InbuiltModManager manager = InbuiltModManager.getInstance(activity);
        InbuiltOverlayManager overlayManager = InbuiltOverlayManager.getInstance();
        String groupName = activity.getString(R.string.mod_menu_group_inbuilt);
        List<UnifiedMod> mods = new ArrayList<>();

        mods.add(create(activity, manager, overlayManager, ModIds.QUICK_DROP,
                R.string.inbuilt_mod_quick_drop, R.string.inbuilt_mod_quick_drop_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CAMERA_PERSPECTIVE,
                R.string.inbuilt_mod_camera, R.string.inbuilt_mod_camera_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.TOGGLE_HUD,
                R.string.inbuilt_mod_hud, R.string.inbuilt_mod_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.AUTO_SPRINT,
                R.string.inbuilt_mod_autosprint, R.string.inbuilt_mod_autosprint_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CHICK_PET,
                R.string.inbuilt_mod_chick_pet, R.string.inbuilt_mod_chick_pet_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.ZOOM,
                R.string.inbuilt_mod_zoom, R.string.inbuilt_mod_zoom_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.FPS_DISPLAY,
                R.string.inbuilt_mod_fps_display, R.string.inbuilt_mod_fps_display_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.UNCAP_FPS,
                R.string.inbuilt_mod_uncap_fps, R.string.inbuilt_mod_uncap_fps_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CPS_DISPLAY,
                R.string.inbuilt_mod_cps_display, R.string.inbuilt_mod_cps_display_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.SNAPLOOK,
                R.string.inbuilt_mod_snaplook, R.string.inbuilt_mod_snaplook_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.VIRTUAL_CURSOR,
                R.string.inbuilt_mod_virtual_cursor, R.string.inbuilt_mod_virtual_cursor_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.GYRO,
                R.string.inbuilt_mod_gyro, R.string.inbuilt_mod_gyro_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.POJAV_CONTROLS,
                R.string.inbuilt_mod_pojav_controls, R.string.inbuilt_mod_pojav_controls_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.MORE_BUTTONS,
                R.string.inbuilt_mod_more_buttons, R.string.inbuilt_mod_more_buttons_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.HOTBAR_SLOT,
                R.string.inbuilt_mod_hotbar_slot, R.string.inbuilt_mod_hotbar_slot_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.KEYSTROKES,
                R.string.inbuilt_mod_keystrokes, R.string.inbuilt_mod_keystrokes_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.FPS_BOOST,
                R.string.inbuilt_mod_fps_boost, R.string.inbuilt_mod_fps_boost_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.FULLBRIGHT,
                R.string.inbuilt_mod_fullbright, R.string.inbuilt_mod_fullbright_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.NO_VIEW_BOBBING,
                R.string.inbuilt_mod_no_view_bobbing, R.string.inbuilt_mod_no_view_bobbing_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.SESSION_TIMER,
                R.string.inbuilt_mod_session_timer, R.string.inbuilt_mod_session_timer_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.DEVICE_STATS,
                R.string.inbuilt_mod_device_stats, R.string.inbuilt_mod_device_stats_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.MOTION_BLUR,
                R.string.inbuilt_mod_motion_blur, R.string.inbuilt_mod_motion_blur_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.NO_HURT_CAM,
                R.string.inbuilt_mod_no_hurt_cam, R.string.inbuilt_mod_no_hurt_cam_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.FREECAM,
                R.string.inbuilt_mod_freecam, R.string.inbuilt_mod_freecam_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.MINIMAP,
                R.string.inbuilt_mod_minimap, R.string.inbuilt_mod_minimap_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.COORDINATES_HUD,
                R.string.inbuilt_mod_coordinates_hud, R.string.inbuilt_mod_coordinates_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CLOCK_HUD,
                R.string.inbuilt_mod_clock_hud, R.string.inbuilt_mod_clock_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.STOPWATCH,
                R.string.inbuilt_mod_stopwatch, R.string.inbuilt_mod_stopwatch_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.SPEED_HUD,
                R.string.inbuilt_mod_speed_hud, R.string.inbuilt_mod_speed_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.FPS_GRAPH,
                R.string.inbuilt_mod_fps_graph, R.string.inbuilt_mod_fps_graph_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.PING_DISPLAY,
                R.string.inbuilt_mod_ping_display, R.string.inbuilt_mod_ping_display_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.RESOURCE_WARNINGS,
                R.string.inbuilt_mod_resource_warnings, R.string.inbuilt_mod_resource_warnings_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_CROSSHAIR,
                R.string.inbuilt_mod_custom_crosshair, R.string.inbuilt_mod_custom_crosshair_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.LOW_GRAPHICS,
                R.string.inbuilt_mod_low_graphics, R.string.inbuilt_mod_low_graphics_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.PARTICLE_OPTIMIZER,
                R.string.inbuilt_mod_particle_optimizer, R.string.inbuilt_mod_particle_optimizer_desc,
                groupName));

        mods.add(create(activity, manager, overlayManager, ModIds.ARMOR_HUD,
                R.string.inbuilt_mod_armor_hud, R.string.inbuilt_mod_armor_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.SKYNOX_NAMETAG,
                R.string.inbuilt_mod_skynox_nametag, R.string.inbuilt_mod_skynox_nametag_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.NAMETAG_SHADOW,
                R.string.inbuilt_mod_nametag_shadow, R.string.inbuilt_mod_nametag_shadow_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_NAME_COLOR,
                R.string.inbuilt_mod_custom_name_color, R.string.inbuilt_mod_custom_name_color_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.TARGET_HUD,
                R.string.inbuilt_mod_target_hud, R.string.inbuilt_mod_target_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.COMBO_COUNTER,
                R.string.inbuilt_mod_combo_counter, R.string.inbuilt_mod_combo_counter_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.HIT_ANIMATION,
                R.string.inbuilt_mod_hit_animation, R.string.inbuilt_mod_hit_animation_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.TOTEM_COUNTER,
                R.string.inbuilt_mod_totem_counter, R.string.inbuilt_mod_totem_counter_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.DIRECTION_HUD,
                R.string.inbuilt_mod_direction_hud, R.string.inbuilt_mod_direction_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.BIOME_HUD,
                R.string.inbuilt_mod_biome_hud, R.string.inbuilt_mod_biome_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.POTION_HUD,
                R.string.inbuilt_mod_potion_hud, R.string.inbuilt_mod_potion_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.INVENTORY_HUD,
                R.string.inbuilt_mod_inventory_hud, R.string.inbuilt_mod_inventory_hud_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.ITEM_COOLDOWN,
                R.string.inbuilt_mod_item_cooldown, R.string.inbuilt_mod_item_cooldown_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.FRAME_TIME,
                R.string.inbuilt_mod_frame_time, R.string.inbuilt_mod_frame_time_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.PERFORMANCE_MONITOR,
                R.string.inbuilt_mod_performance_monitor, R.string.inbuilt_mod_performance_monitor_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.ANIMATION_OPTIMIZER,
                R.string.inbuilt_mod_animation_optimizer, R.string.inbuilt_mod_animation_optimizer_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_PARTICLES,
                R.string.inbuilt_mod_custom_particles, R.string.inbuilt_mod_custom_particles_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.HIT_COLOR,
                R.string.inbuilt_mod_hit_color, R.string.inbuilt_mod_hit_color_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.BLOCK_OUTLINE,
                R.string.inbuilt_mod_block_outline, R.string.inbuilt_mod_block_outline_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_SKY,
                R.string.inbuilt_mod_custom_sky, R.string.inbuilt_mod_custom_sky_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_FOG,
                R.string.inbuilt_mod_custom_fog, R.string.inbuilt_mod_custom_fog_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.TIME_CHANGER,
                R.string.inbuilt_mod_time_changer, R.string.inbuilt_mod_time_changer_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.DAMAGE_INDICATOR,
                R.string.inbuilt_mod_damage_indicator, R.string.inbuilt_mod_damage_indicator_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.HUD_EDITOR,
                R.string.inbuilt_mod_hud_editor, R.string.inbuilt_mod_hud_editor_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.UI_SCALE,
                R.string.inbuilt_mod_ui_scale, R.string.inbuilt_mod_ui_scale_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_THEME,
                R.string.inbuilt_mod_custom_theme, R.string.inbuilt_mod_custom_theme_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.COLOR_PICKER,
                R.string.inbuilt_mod_color_picker, R.string.inbuilt_mod_color_picker_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.BLUR_EFFECT,
                R.string.inbuilt_mod_blur_effect, R.string.inbuilt_mod_blur_effect_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_NOTIFICATIONS,
                R.string.inbuilt_mod_custom_notifications, R.string.inbuilt_mod_custom_notifications_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.MODULE_SEARCH,
                R.string.inbuilt_mod_module_search, R.string.inbuilt_mod_module_search_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.PROFILE_MANAGER,
                R.string.inbuilt_mod_profile_manager, R.string.inbuilt_mod_profile_manager_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.ARROW_COUNTER,
                R.string.inbuilt_mod_arrow_counter, R.string.inbuilt_mod_arrow_counter_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.TOGGLE_SOUNDS,
                R.string.inbuilt_mod_toggle_sounds, R.string.inbuilt_mod_toggle_sounds_desc,
                groupName));
        mods.add(create(activity, manager, overlayManager, ModIds.RESET_LAYOUT,
                R.string.inbuilt_mod_reset_layout, R.string.inbuilt_mod_reset_layout_desc,
                groupName));

        return mods;
    }

    private static UnifiedMod create(Activity activity, InbuiltModManager manager,
                                     InbuiltOverlayManager overlayManager, String id,
                                     int nameRes, int descRes, String groupName) {
        boolean active = overlayManager != null
                ? overlayManager.isModActive(id)
                : manager.resolveInbuiltModEnabled(id, false);
        boolean customConfig = ModIds.MORE_BUTTONS.equals(id);
        UnifiedMod result = new UnifiedMod(
                id,
                activity.getString(nameRes),
                activity.getString(descRes),
                MOD_ID,
                UnifiedMod.Source.INBUILT,
                active,
                createConfigs(activity, manager, id),
                customConfig,
                GROUP_ID,
                groupName,
                (mod, enabled) -> setEnabled(manager, mod, enabled),
                (mod, config, value) -> setConfig(activity, manager, mod, config, value),
                ModIds.MORE_BUTTONS.equals(id) ? mod -> MoreButtonsEditor.show(activity) : null
        );
        result.setLocalConfigSchema(createLocalConfigSchema(activity, result));
        return result;
    }

    private static RuntimeConfigSchema createLocalConfigSchema(Context context, UnifiedMod mod) {
        String modId = mod.getId();
        if (ModIds.CHICK_PET.equals(modId) || ModIds.MORE_BUTTONS.equals(modId)) return null;
        boolean hotbar = ModIds.HOTBAR_SLOT.equals(modId);
        boolean gyro = ModIds.GYRO.equals(modId);
        boolean zoom = ModIds.ZOOM.equals(modId);
        boolean cursor = ModIds.VIRTUAL_CURSOR.equals(modId);
        boolean pojav = ModIds.POJAV_CONTROLS.equals(modId);
        try {
            JSONArray categories = new JSONArray();
            JSONArray nodes = new JSONArray();
            String defaultCategory = "behavior";
            if (hotbar) {
                defaultCategory = "slots";
                categories.put(configCategory(context, "slots", R.string.mod_config_category_slots));
                categories.put(configCategory(context, "appearance", R.string.mod_config_category_appearance));
                nodes.put(configNode(mod, CFG_HOTBAR_ITEM_ICONS, "slots"));
                nodes.put(configNode(mod, CFG_HOTBAR_ITEM_COUNTS, "slots"));
                JSONArray slots = new JSONArray();
                for (int slot = 1; slot <= 9; slot++) {
                    String key = hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_ENABLED);
                    slots.put(new JSONObject().put("key", key).put("value", key)
                            .put("label", mod.findConfigEntry(key).displayName));
                    String section = "slot_" + slot;
                    nodes.put(new JSONObject().put("id", section).put("type", "section")
                            .put("category", "appearance").put("collapsible", true)
                            .put("title", context.getString(R.string.mod_config_hotbar_slot_section, slot)));
                    nodes.put(configNode(mod, hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_SIZE), "appearance")
                            .put("section", section));
                    nodes.put(configNode(mod, hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_OPACITY), "appearance")
                            .put("section", section));
                }
                nodes.put(new JSONObject().put("id", "visible_slots").put("type", "toggle_group")
                        .put("category", "slots").put("title", context.getString(R.string.mod_config_visible_slots))
                        .put("options", slots));
            } else if (!pojav) {
                if (gyro || cursor || zoom) {
                    defaultCategory = gyro || cursor ? "motion" : "zoom";
                    categories.put(configCategory(context, defaultCategory,
                            zoom ? R.string.inbuilt_mod_zoom : R.string.mod_config_category_motion));
                } else {
                    defaultCategory = "appearance";
                }
                categories.put(configCategory(context, "appearance", R.string.mod_config_category_appearance));
            }
            categories.put(configCategory(context, "behavior", R.string.mod_config_category_behavior));
            for (UnifiedMod.ConfigEntry config : mod.getConfigEntries()) {
                if (hotbar && (config.key.startsWith(CFG_HOTBAR_SLOT_PREFIX)
                        || CFG_HOTBAR_ITEM_ICONS.equals(config.key) || CFG_HOTBAR_ITEM_COUNTS.equals(config.key))) {
                    continue;
                }
                String category = "behavior";
                if (CFG_OVERLAY_SIZE.equals(config.key) || CFG_OVERLAY_OPACITY.equals(config.key)) {
                    category = "appearance";
                } else if (config.key.startsWith("gyro_") || CFG_CURSOR_SENSITIVITY.equals(config.key)) {
                    category = "motion";
                } else if (CFG_ZOOM_LEVEL.equals(config.key) || CFG_ZOOM_TRANSITION.equals(config.key)) {
                    category = "zoom";
                }
                nodes.put(configNode(mod, config.key, category));
            }
            return RuntimeConfigSchema.parse(new JSONObject().put("version", 2)
                    .put("default_category", defaultCategory)
                    .put("categories", categories).put("nodes", nodes).toString());
        } catch (JSONException e) {
            throw new IllegalStateException("Unable to build inbuilt config schema", e);
        }
    }

    private static JSONObject configCategory(Context context, String id, int titleRes) throws JSONException {
        return new JSONObject().put("id", id).put("title", context.getString(titleRes));
    }

    private static JSONObject configNode(UnifiedMod mod, String key, String category) throws JSONException {
        UnifiedMod.ConfigEntry config = mod.findConfigEntry(key);
        String type;
        switch (config.type) {
            case TOGGLE: type = "toggle"; break;
            case KEYBIND: type = "keybind"; break;
            case BUTTON: type = "button"; break;
            default: type = "slider_int"; break;
        }
        JSONObject node = new JSONObject().put("id", key).put("key", key)
                .put("category", category).put("title", config.displayName)
                .put("type", type)
                .put("default_value", config.defaultValue)
                .put("min_value", config.minValue).put("max_value", config.maxValue);
        if (!config.dependsOn.isEmpty()) {
            node.put("enabled_when", new JSONArray().put(new JSONObject()
                    .put("key", config.dependsOn).put("op", "truthy")));
        }
        return node;
    }

    private static List<UnifiedMod.ConfigEntry> createConfigs(Context context,
                                                              InbuiltModManager manager,
                                                              String modId) {
        List<UnifiedMod.ConfigEntry> configs = new ArrayList<>();
        if (ModIds.MORE_BUTTONS.equals(modId) || ModIds.UNCAP_FPS.equals(modId) || ModIds.FPS_BOOST.equals(modId) || ModIds.FULLBRIGHT.equals(modId) || ModIds.NO_VIEW_BOBBING.equals(modId) || ModIds.MOTION_BLUR.equals(modId) || ModIds.NO_HURT_CAM.equals(modId) || ModIds.CUSTOM_CROSSHAIR.equals(modId) || ModIds.LOW_GRAPHICS.equals(modId) || ModIds.PARTICLE_OPTIMIZER.equals(modId)) return configs;
        if (ModIds.POJAV_CONTROLS.equals(modId)) {
            configs.add(activationKeybind(context, manager, modId));
            configs.add(config(CFG_EDIT_CONTROLS,
                    context.getString(R.string.mod_config_edit_controls),
                    UnifiedMod.ConfigType.BUTTON, "", "", "", ""));
            return configs;
        }
        if (!ModIds.CHICK_PET.equals(modId)) {
            if (!ModIds.HOTBAR_SLOT.equals(modId)) {
                configs.add(config(CFG_OVERLAY_SIZE,
                        context.getString(ModIds.FPS_DISPLAY.equals(modId) || ModIds.CPS_DISPLAY.equals(modId)
                                ? R.string.mod_config_display_size_dp : R.string.mod_config_overlay_button_size_dp),
                        UnifiedMod.ConfigType.SLIDER_INT,
                        "56", "20", "100",
                        String.valueOf(manager.getOverlayButtonSize(modId))));
                configs.add(config(CFG_OVERLAY_OPACITY,
                        context.getString(R.string.mod_config_overlay_opacity_percent),
                        UnifiedMod.ConfigType.SLIDER_INT,
                        "100", "0", "100",
                        String.valueOf(manager.getOverlayOpacity(modId))));
            }
            configs.add(config(CFG_OVERLAY_LOCK,
                    context.getString(R.string.overlay_button_lock),
                    UnifiedMod.ConfigType.TOGGLE,
                    "false", "", "",
                    String.valueOf(manager.isOverlayLocked(modId))));
            configs.add(config(CFG_OVERLAY_SHOW_EVERYWHERE,
                    context.getString(R.string.mod_config_overlay_show_everywhere),
                    UnifiedMod.ConfigType.TOGGLE,
                    "false", "", "",
                    String.valueOf(manager.isOverlayShowEverywhere(modId))));
        }

        if (ModIds.TOGGLE_HUD.equals(modId)) {
            configs.add(config(CFG_HIDE_LAUNCHER_HUD,
                    context.getString(R.string.mod_config_hide_launcher_hud),
                    UnifiedMod.ConfigType.TOGGLE,
                    "true", "", "",
                    String.valueOf(manager.isLauncherHudHideEnabled())));
        }

        if (ModIds.HOTBAR_SLOT.equals(modId)) {
            configs.add(config(CFG_HOTBAR_ITEM_ICONS,
                    context.getString(R.string.mod_config_hotbar_item_icons),
                    UnifiedMod.ConfigType.TOGGLE,
                    "false", "", "",
                    String.valueOf(manager.isHotbarItemIconsEnabled())));
            configs.add(config(CFG_HOTBAR_ITEM_COUNTS,
                    context.getString(R.string.mod_config_hotbar_item_counts),
                    UnifiedMod.ConfigType.TOGGLE,
                    "false", "", "",
                    String.valueOf(manager.isHotbarItemCountsEnabled())));
            for (int slot = 1; slot <= 9; slot++) {
                String enabledKey = hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_ENABLED);
                String overlayKey = ModIds.HOTBAR_SLOT + ":" + slot;
                configs.add(config(enabledKey,
                        context.getString(R.string.mod_config_hotbar_slot_enabled, slot),
                        UnifiedMod.ConfigType.TOGGLE,
                        "true", "", "",
                        String.valueOf(manager.isHotbarSlotEnabled(slot))));
                configs.add(config(hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_SIZE),
                        context.getString(R.string.mod_config_hotbar_slot_size, slot),
                        UnifiedMod.ConfigType.SLIDER_INT,
                        "56", "20", "100",
                        String.valueOf(manager.getOverlayButtonSize(overlayKey)), enabledKey));
                configs.add(config(hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_OPACITY),
                        context.getString(R.string.mod_config_hotbar_slot_opacity, slot),
                        UnifiedMod.ConfigType.SLIDER_INT,
                        "100", "0", "100",
                        String.valueOf(manager.getOverlayOpacity(overlayKey)), enabledKey));
            }
        }


        if (ModIds.CUSTOM_CROSSHAIR.equals(modId)) {
            configs.add(config("crosshair_style", "Crosshair Shape (0-11, 12 Styles)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "11",
                    String.valueOf(manager.getModInt(modId, "crosshair_style", 0))));
            configs.add(config("crosshair_centered", "Centered Crosshair",
                    UnifiedMod.ConfigType.TOGGLE, "true", "", "",
                    String.valueOf(manager.getModBool(modId, "crosshair_centered", true))));
            configs.add(config("crosshair_size", "Crosshair Size (dp)",
                    UnifiedMod.ConfigType.SLIDER_INT, "18", "8", "48",
                    String.valueOf(manager.getModInt(modId, "crosshair_size", 18))));
            configs.add(config("crosshair_thickness", "Line Thickness (dp)",
                    UnifiedMod.ConfigType.SLIDER_INT, "2", "1", "8",
                    String.valueOf(manager.getModInt(modId, "crosshair_thickness", 2))));
            configs.add(config("crosshair_gap", "Center Gap (dp)",
                    UnifiedMod.ConfigType.SLIDER_INT, "3", "0", "16",
                    String.valueOf(manager.getModInt(modId, "crosshair_gap", 3))));
            configs.add(config("crosshair_color", "Color Preset (0=White,1=Purple,2=Cyan,3=Green,4=Red,5=Gold,6=Pink)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "6",
                    String.valueOf(manager.getModInt(modId, "crosshair_color", 0))));
            configs.add(config("crosshair_outline", "Dark Outline",
                    UnifiedMod.ConfigType.TOGGLE, "true", "", "",
                    String.valueOf(manager.getModBool(modId, "crosshair_outline", true))));
        } else if (ModIds.ARMOR_HUD.equals(modId)) {
            configs.add(config("armor_mode", "Display Mode (0=Bar Mode, 1=Percentage Mode)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "1",
                    String.valueOf(manager.getModInt(modId, "armor_mode", 0))));
        } else if (ModIds.POTION_HUD.equals(modId)) {
            configs.add(config("potion_mode", "Potion Mode (0=Detailed, 1=Compact)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "1",
                    String.valueOf(manager.getModInt(modId, "potion_mode", 0))));
        } else if (ModIds.TARGET_HUD.equals(modId)) {
            configs.add(config("target_style", "Target HUD Style (0=Card, 1=Compact)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "1",
                    String.valueOf(manager.getModInt(modId, "target_style", 0))));
        } else if (ModIds.CUSTOM_NAME_COLOR.equals(modId)) {
            configs.add(config("name_color", "Name Color (0=Purple,1=Cyan,2=Green,3=Gold,4=Red,5=White)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "5",
                    String.valueOf(manager.getModInt(modId, "name_color", 0))));
        } else if (ModIds.UNCAP_FPS.equals(modId)) {
            configs.add(config("gpu_perf_boost", "Force GPU / High CPU-GPU Mode (May be More Fps can heat your device)",
                    UnifiedMod.ConfigType.TOGGLE, "true", "", "",
                    String.valueOf(manager.getModBool(modId, "gpu_perf_boost", true))));
        } else if (ModIds.CUSTOM_PARTICLES.equals(modId)) {
            configs.add(config("particle_density", "Particle View Distance (%)",
                    UnifiedMod.ConfigType.SLIDER_INT, "150", "10", "200",
                    String.valueOf(manager.getModInt(modId, "particle_density", 150))));
        } else if (ModIds.CUSTOM_SKY.equals(modId)) {
            configs.add(config("sky_stars", "Show Stars & Fancy Sky",
                    UnifiedMod.ConfigType.TOGGLE, "true", "", "",
                    String.valueOf(manager.getModBool(modId, "sky_stars", true))));
            configs.add(config("sky_clouds", "Show Clouds",
                    UnifiedMod.ConfigType.TOGGLE, "true", "", "",
                    String.valueOf(manager.getModBool(modId, "sky_clouds", true))));
        } else if (ModIds.CUSTOM_FOG.equals(modId)) {
            configs.add(config("fog_distance", "Fog Distance (Chunks)",
                    UnifiedMod.ConfigType.SLIDER_INT, "12", "4", "32",
                    String.valueOf(manager.getModInt(modId, "fog_distance", 12))));
        } else if (ModIds.TIME_CHANGER.equals(modId)) {
            configs.add(config("time_preset", "Visual Time (0=Day, 1=Sunset, 2=Night, 3=Midnight)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "3",
                    String.valueOf(manager.getModInt(modId, "time_preset", 0))));
        } else if (ModIds.HIT_COLOR.equals(modId)) {
            configs.add(config("hit_color_preset", "Hit Tint (0=Red, 1=Purple, 2=Cyan, 3=Gold, 4=Green)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "4",
                    String.valueOf(manager.getModInt(modId, "hit_color_preset", 0))));
        } else if (ModIds.HIT_ANIMATION.equals(modId)) {
            configs.add(config("hit_anim_style", "Swing Style (0=1.7 Block-Hit, 1=Smooth, 2=Spin)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "2",
                    String.valueOf(manager.getModInt(modId, "hit_anim_style", 0))));
            configs.add(config("hit_anim_speed", "Swing Speed (%)",
                    UnifiedMod.ConfigType.SLIDER_INT, "100", "50", "200",
                    String.valueOf(manager.getModInt(modId, "hit_anim_speed", 100))));
        } else if (ModIds.UI_SCALE.equals(modId)) {
            configs.add(config("ui_scale_percent", "UI Text Scale (%)",
                    UnifiedMod.ConfigType.SLIDER_INT, "100", "85", "135",
                    String.valueOf(new org.levimc.launcher.core.mods.inbuilt.overlay.ModMenuPreferences(context).textScale())));
        } else if (ModIds.CUSTOM_THEME.equals(modId)) {
            configs.add(config("theme_palette", "SkyNox Palette (0=SkyNox, 1=Ocean, 2=Sunset, 3=Emerald, 4=Mono)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "4",
                    String.valueOf(new org.levimc.launcher.core.mods.inbuilt.overlay.ModMenuPreferences(context).palette())));
        } else if (ModIds.BLUR_EFFECT.equals(modId)) {
            configs.add(config("blur_dim_percent", "Backdrop Dim / Blur (%)",
                    UnifiedMod.ConfigType.SLIDER_INT, "30", "0", "60",
                    String.valueOf(new org.levimc.launcher.core.mods.inbuilt.overlay.ModMenuPreferences(context).dim())));
        } else if (ModIds.PROFILE_MANAGER.equals(modId)) {
            configs.add(config("profile_preset", "Active Profile (0=Default, 1=PvP, 2=Survival)",
                    UnifiedMod.ConfigType.SLIDER_INT, "0", "0", "2",
                    String.valueOf(manager.getModInt(modId, "profile_preset", 0))));
            configs.add(config("save_current_profile", "Save Current Layout to Active Profile",
                    UnifiedMod.ConfigType.BUTTON, "", "", "", ""));
        } else if (ModIds.RESET_LAYOUT.equals(modId)) {
            configs.add(config("reset_now", "Reset All HUD Positions Now",
                    UnifiedMod.ConfigType.BUTTON, "", "", "", ""));
        }

        if (ModIds.AUTO_SPRINT.equals(modId)) {
            configs.add(config(CFG_AUTO_SPRINT_KEYBIND,
                    context.getString(R.string.mod_config_auto_sprint_keybind),
                    UnifiedMod.ConfigType.KEYBIND,
                    String.valueOf(manager.getDefaultInbuiltModKeybind(modId)), "", "",
                    String.valueOf(manager.getAutoSprintKeybind())));
        } else if (ModIds.VIRTUAL_CURSOR.equals(modId)) {
            configs.add(config(CFG_CURSOR_SENSITIVITY,
                    context.getString(R.string.mod_config_cursor_sensitivity_percent),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "120", "10", "200",
                    String.valueOf(manager.getCursorSensitivity())));
        } else if (ModIds.ZOOM.equals(modId)) {
            configs.add(config(CFG_ZOOM_LEVEL,
                    context.getString(R.string.mod_config_zoom_level_percent),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "10", "-20", "100",
                    String.valueOf(manager.getZoomLevel())));
            configs.add(config(CFG_ZOOM_TRANSITION,
                    context.getString(R.string.mod_config_zoom_transition),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "150", "0", "1000",
                    String.valueOf(manager.getZoomTransitionDuration())));
            configs.add(config(CFG_ZOOM_KEYBIND,
                    context.getString(R.string.mod_config_zoom_keybind),
                    UnifiedMod.ConfigType.KEYBIND,
                    String.valueOf(manager.getDefaultInbuiltModKeybind(modId)), "", "",
                    String.valueOf(manager.getZoomKeybind())));
        } else if (ModIds.GYRO.equals(modId)) {
            configs.add(config(CFG_GYRO_SENSITIVITY_MULTIPLIER,
                    context.getString(R.string.mod_config_gyro_sensitivity_multiplier),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "100", "25", "5000",
                    String.valueOf(manager.getGyroSensitivityMultiplier())));
            configs.add(config(CFG_GYRO_SENSITIVITY_X,
                    context.getString(R.string.mod_config_gyro_horizontal_speed),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "100", "10", "300",
                    String.valueOf(manager.getGyroSensitivityX())));
            configs.add(config(CFG_GYRO_SENSITIVITY_Y,
                    context.getString(R.string.mod_config_gyro_vertical_speed),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "100", "10", "300",
                    String.valueOf(manager.getGyroSensitivityY())));
            configs.add(config(CFG_GYRO_INVERT_X,
                    context.getString(R.string.mod_config_gyro_invert_x),
                    UnifiedMod.ConfigType.TOGGLE,
                    "false", "", "",
                    String.valueOf(manager.isGyroInvertX())));
            configs.add(config(CFG_GYRO_INVERT_Y,
                    context.getString(R.string.mod_config_gyro_invert_y),
                    UnifiedMod.ConfigType.TOGGLE,
                    "false", "", "",
                    String.valueOf(manager.isGyroInvertY())));
            configs.add(config(CFG_GYRO_DEADZONE,
                    context.getString(R.string.mod_config_gyro_small_movement_filter),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "5", "0", "100",
                    String.valueOf(manager.getGyroDeadzone())));
        }
        if (!ModIds.CHICK_PET.equals(modId) && !ModIds.AUTO_SPRINT.equals(modId) && !ModIds.ZOOM.equals(modId)) {
            configs.add(activationKeybind(context, manager, modId));
        }
        return configs;
    }

    private static UnifiedMod.ConfigEntry activationKeybind(Context context, InbuiltModManager manager, String modId) {
        return config(CFG_ACTIVATION_KEYBIND,
                context.getString(R.string.mod_config_activation_keybind),
                UnifiedMod.ConfigType.KEYBIND,
                String.valueOf(manager.getDefaultInbuiltModKeybind(modId)), "", "",
                String.valueOf(manager.getInbuiltModKeybind(modId)));
    }

    private static UnifiedMod.ConfigEntry config(String key, String displayName,
                                                 UnifiedMod.ConfigType type,
                                                 String defaultValue, String minValue,
                                                 String maxValue, String currentValue) {
        return config(key, displayName, type, defaultValue, minValue, maxValue, currentValue, "");
    }

    private static UnifiedMod.ConfigEntry config(String key, String displayName,
                                                 UnifiedMod.ConfigType type,
                                                 String defaultValue, String minValue,
                                                 String maxValue, String currentValue,
                                                 String dependsOn) {
        return new UnifiedMod.ConfigEntry(
                key, displayName, type, defaultValue, minValue, maxValue,
                currentValue, dependsOn
        );
    }

    private static String hotbarSlotConfigKey(int slot, String setting) {
        return CFG_HOTBAR_SLOT_PREFIX + slot + "_" + setting;
    }

    private static void setEnabled(InbuiltModManager manager, UnifiedMod mod, boolean enabled) {
        manager.setInbuiltModEnabled(mod.getId(), enabled);
        InbuiltOverlayManager overlayManager = InbuiltOverlayManager.getInstance();
        if (overlayManager != null) {
            overlayManager.handleModToggle(mod.getId(), enabled);
        }
    }

    private static void setConfig(Activity activity, InbuiltModManager manager, UnifiedMod mod, UnifiedMod.ConfigEntry config,
                                  String value) {
        if (ModIds.HOTBAR_SLOT.equals(mod.getId()) && setHotbarSlotConfig(manager, config.key, value)) return;
        switch (config.key) {
            case CFG_ACTIVATION_KEYBIND:
                manager.setInbuiltModKeybind(mod.getId(), parseInt(value, manager.getInbuiltModKeybind(mod.getId())));
                break;
            case CFG_EDIT_CONTROLS:
                InbuiltOverlayManager overlayManager = InbuiltOverlayManager.getInstance();
                if (overlayManager != null) overlayManager.openPojavControlsEditor();
                break;
            case CFG_OVERLAY_SIZE:
                manager.setOverlayButtonSize(mod.getId(), parseInt(value, manager.getOverlayButtonSize(mod.getId())));
                if (InbuiltOverlayManager.getInstance() != null) InbuiltOverlayManager.getInstance().refreshSkyNoxModAppearance(mod.getId());
                break;
            case CFG_OVERLAY_OPACITY:
                manager.setOverlayOpacity(mod.getId(), parseInt(value, manager.getOverlayOpacity(mod.getId())));
                if (InbuiltOverlayManager.getInstance() != null) InbuiltOverlayManager.getInstance().refreshSkyNoxModAppearance(mod.getId());
                break;
            case CFG_OVERLAY_LOCK:
                manager.setOverlayLocked(mod.getId(), parseBoolean(value));
                break;
            case CFG_OVERLAY_SHOW_EVERYWHERE:
                manager.setOverlayShowEverywhere(mod.getId(), parseBoolean(value));
                break;
            case CFG_HIDE_LAUNCHER_HUD:
                manager.setLauncherHudHideEnabled(parseBoolean(value));
                InbuiltOverlayManager hudManager = InbuiltOverlayManager.getInstance();
                if (hudManager != null) hudManager.refreshRuntimeVisibility();
                break;
            case CFG_AUTO_SPRINT_KEYBIND:
                manager.setAutoSprintKeybind(parseInt(value, manager.getAutoSprintKeybind()));
                break;
            case CFG_CURSOR_SENSITIVITY:
                manager.setCursorSensitivity(parseInt(value, manager.getCursorSensitivity()));
                break;
            case CFG_ZOOM_LEVEL:
                manager.setZoomLevel(parseInt(value, manager.getZoomLevel()));
                break;
            case CFG_ZOOM_TRANSITION:
                manager.setZoomTransitionDuration(parseInt(value, manager.getZoomTransitionDuration()));
                break;
            case CFG_ZOOM_KEYBIND:
                manager.setZoomKeybind(parseInt(value, manager.getZoomKeybind()));
                break;
            case CFG_GYRO_SENSITIVITY_MULTIPLIER:
                manager.setGyroSensitivityMultiplier(parseInt(value, manager.getGyroSensitivityMultiplier()));
                break;
            case CFG_GYRO_SENSITIVITY_X:
                manager.setGyroSensitivityX(parseInt(value, manager.getGyroSensitivityX()));
                break;
            case CFG_GYRO_SENSITIVITY_Y:
                manager.setGyroSensitivityY(parseInt(value, manager.getGyroSensitivityY()));
                break;
            case CFG_GYRO_INVERT_X:
                manager.setGyroInvertX(parseBoolean(value));
                break;
            case CFG_GYRO_INVERT_Y:
                manager.setGyroInvertY(parseBoolean(value));
                break;
            case CFG_GYRO_DEADZONE:
                manager.setGyroDeadzone(parseInt(value, manager.getGyroDeadzone()));
                break;
            case CFG_HOTBAR_ITEM_ICONS:
                manager.setHotbarItemIconsEnabled(parseBoolean(value));
                break;
            case CFG_HOTBAR_ITEM_COUNTS:
                manager.setHotbarItemCountsEnabled(parseBoolean(value));
                break;
            default:
                if ("save_current_profile".equals(config.key)) {
                    manager.saveProfile(manager.getActiveProfileName());
                } else if ("reset_now".equals(config.key)) {
                    manager.resetAllOverlayLayouts();
                    InbuiltOverlayManager om = InbuiltOverlayManager.getInstance();
                    if (om != null) om.reloadActiveProfile();
                } else if ("ui_scale_percent".equals(config.key)) {
                    new org.levimc.launcher.core.mods.inbuilt.overlay.ModMenuPreferences(activity)
                            .put("text_scale", parseInt(value, 100));
                } else if ("theme_palette".equals(config.key)) {
                    new org.levimc.launcher.core.mods.inbuilt.overlay.ModMenuPreferences(activity)
                            .setPalette(parseInt(value, 0));
                } else if ("blur_dim_percent".equals(config.key)) {
                    new org.levimc.launcher.core.mods.inbuilt.overlay.ModMenuPreferences(activity)
                            .put("dim", parseInt(value, 30));
                } else if ("profile_preset".equals(config.key)) {
                    int idx = parseInt(value, 0);
                    manager.setModInt(mod.getId(), config.key, idx);
                    String[] names = {"Default", "PvP", "Survival"};
                    manager.loadProfile(names[Math.max(0, Math.min(2, idx))]);
                    InbuiltOverlayManager om = InbuiltOverlayManager.getInstance();
                    if (om != null) om.reloadActiveProfile();
                } else if (config.type == UnifiedMod.ConfigType.TOGGLE) {
                    manager.setModBool(mod.getId(), config.key, parseBoolean(value));
                } else if (config.type == UnifiedMod.ConfigType.SLIDER_INT) {
                    manager.setModInt(mod.getId(), config.key, parseInt(value, 0));
                }
                InbuiltOverlayManager omRefresh = InbuiltOverlayManager.getInstance();
                if (omRefresh != null) {
                    omRefresh.refreshSkyNoxModAppearance(mod.getId());
                }
                break;
        }
    }

    private static boolean setHotbarSlotConfig(InbuiltModManager manager, String key, String value) {
        for (int slot = 1; slot <= 9; slot++) {
            String overlayKey = ModIds.HOTBAR_SLOT + ":" + slot;
            if (hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_ENABLED).equals(key)) {
                manager.setHotbarSlotEnabled(slot, parseBoolean(value));
                return true;
            }
            if (hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_SIZE).equals(key)) {
                manager.setOverlayButtonSize(overlayKey, parseInt(value, manager.getOverlayButtonSize(overlayKey)));
                return true;
            }
            if (hotbarSlotConfigKey(slot, CFG_HOTBAR_SLOT_OPACITY).equals(key)) {
                manager.setOverlayOpacity(overlayKey, parseInt(value, manager.getOverlayOpacity(overlayKey)));
                return true;
            }
        }
        return false;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static boolean parseBoolean(String value) {
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }
}
