package org.levimc.launcher.core.mods.inbuilt;

import android.app.Activity;
import android.content.Context;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import org.levimc.launcher.R;
import org.levimc.launcher.core.compat.ModuleCategory;
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxModules;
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

    private static final String CFG_ARMOR_NUMBER_MODE = "armor_number_mode";
    private static final String CFG_ARMOR_ANCHOR = "armor_anchor";
    private static final String CFG_ARMOR_OFFSET_X = "armor_offset_x";
    private static final String CFG_ARMOR_OFFSET_Y = "armor_offset_y";
    private static final String CFG_ARMOR_SIZE = "armor_size";
    private static final String CFG_CROSSHAIR_PRESET = "crosshair_preset";
    private static final String CFG_CROSSHAIR_COLOR = "crosshair_color";
    private static final String CFG_CROSSHAIR_OUTLINES = "crosshair_outlines";
    private static final String CFG_PACK_ANCHOR = "anchor";
    private static final String CFG_PACK_OFFSET_X = "offset_x";
    private static final String CFG_PACK_OFFSET_Y = "offset_y";
    private static final String CFG_PACK_OPACITY = "opacity";
    private static final String CFG_PACK_ROTATION = "rotation";

    private InbuiltModuleProvider() {
    }

    public static List<UnifiedMod> load(Activity activity) {
        InbuiltModManager manager = InbuiltModManager.getInstance(activity);
        InbuiltOverlayManager overlayManager = InbuiltOverlayManager.getInstance();
        String groupName = activity.getString(R.string.mod_menu_group_inbuilt);
        List<UnifiedMod> mods = new ArrayList<>();

        mods.add(create(activity, manager, overlayManager, ModIds.QUICK_DROP,
                R.string.inbuilt_mod_quick_drop, R.string.inbuilt_mod_quick_drop_desc,
                groupName, ModuleCategory.UTILITY));
        mods.add(create(activity, manager, overlayManager, ModIds.CAMERA_PERSPECTIVE,
                R.string.inbuilt_mod_camera, R.string.inbuilt_mod_camera_desc,
                groupName, ModuleCategory.VISUALS));
        mods.add(create(activity, manager, overlayManager, ModIds.TOGGLE_HUD,
                R.string.inbuilt_mod_hud, R.string.inbuilt_mod_hud_desc,
                groupName, ModuleCategory.INTERFACE));
        mods.add(create(activity, manager, overlayManager, ModIds.AUTO_SPRINT,
                R.string.inbuilt_mod_autosprint, R.string.inbuilt_mod_autosprint_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.CHICK_PET,
                R.string.inbuilt_mod_chick_pet, R.string.inbuilt_mod_chick_pet_desc,
                groupName, ModuleCategory.VISUALS));
        mods.add(create(activity, manager, overlayManager, ModIds.ZOOM,
                R.string.inbuilt_mod_zoom, R.string.inbuilt_mod_zoom_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.FPS_DISPLAY,
                R.string.inbuilt_mod_fps_display, R.string.inbuilt_mod_fps_display_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.CPS_DISPLAY,
                R.string.inbuilt_mod_cps_display, R.string.inbuilt_mod_cps_display_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.SNAPLOOK,
                R.string.inbuilt_mod_snaplook, R.string.inbuilt_mod_snaplook_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.VIRTUAL_CURSOR,
                R.string.inbuilt_mod_virtual_cursor, R.string.inbuilt_mod_virtual_cursor_desc,
                groupName, ModuleCategory.INTERFACE));
        mods.add(create(activity, manager, overlayManager, ModIds.GYRO,
                R.string.inbuilt_mod_gyro, R.string.inbuilt_mod_gyro_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.POJAV_CONTROLS,
                R.string.inbuilt_mod_pojav_controls, R.string.inbuilt_mod_pojav_controls_desc,
                groupName, ModuleCategory.INTERFACE));
        mods.add(create(activity, manager, overlayManager, ModIds.MORE_BUTTONS,
                R.string.inbuilt_mod_more_buttons, R.string.inbuilt_mod_more_buttons_desc,
                groupName, ModuleCategory.INTERFACE));
        mods.add(create(activity, manager, overlayManager, ModIds.HOTBAR_SLOT,
                R.string.inbuilt_mod_hotbar_slot, R.string.inbuilt_mod_hotbar_slot_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.UNCAP_FPS,
                R.string.skynox_mod_uncap_fps, R.string.skynox_mod_uncap_fps_desc,
                groupName, ModuleCategory.OPTIMIZATION));
        mods.add(create(activity, manager, overlayManager, ModIds.MOTION_BLUR,
                R.string.skynox_mod_motion_blur, R.string.skynox_mod_motion_blur_desc,
                groupName, ModuleCategory.VISUALS));
        mods.add(create(activity, manager, overlayManager, ModIds.NO_HURT_CAM,
                R.string.skynox_mod_no_hurt_cam, R.string.skynox_mod_no_hurt_cam_desc,
                groupName, ModuleCategory.VISUALS));
        mods.add(create(activity, manager, overlayManager, ModIds.PARTICLE_OPTIMIZER,
                R.string.skynox_mod_particle_optimizer, R.string.skynox_mod_particle_optimizer_desc,
                groupName, ModuleCategory.OPTIMIZATION));
        mods.add(create(activity, manager, overlayManager, ModIds.FULLBRIGHT,
                R.string.skynox_mod_fullbright, R.string.skynox_mod_fullbright_desc,
                groupName, ModuleCategory.VISUALS));
        mods.add(create(activity, manager, overlayManager, ModIds.ARMOR_HUD,
                R.string.skynox_mod_armor_hud, R.string.skynox_mod_armor_hud_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.CUSTOM_CROSSHAIR,
                R.string.skynox_mod_custom_crosshair, R.string.skynox_mod_custom_crosshair_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.DIRECTION_HUD,
                R.string.skynox_mod_direction_hud, R.string.skynox_mod_direction_hud_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.BOW_INDICATOR,
                R.string.skynox_mod_bow_indicator, R.string.skynox_mod_bow_indicator_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.CLOCK_COMPASS,
                R.string.skynox_mod_clock_compass, R.string.skynox_mod_clock_compass_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.JAVA_HAND_SWING,
                R.string.skynox_mod_java_hand_swing, R.string.skynox_mod_java_hand_swing_desc,
                groupName, ModuleCategory.PVP));
        mods.add(create(activity, manager, overlayManager, ModIds.SHADER_PACKS,
                R.string.skynox_mod_shader_packs, R.string.skynox_mod_shader_packs_desc,
                groupName, ModuleCategory.VISUALS));
        mods.add(create(activity, manager, overlayManager, ModIds.COORDINATES_HUD,
                R.string.skynox_mod_coordinates_hud, R.string.skynox_mod_coordinates_hud_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.SPEED_HUD,
                R.string.skynox_mod_speed_hud, R.string.skynox_mod_speed_hud_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.FRAME_TIME_HUD,
                R.string.skynox_mod_frame_time_hud, R.string.skynox_mod_frame_time_hud_desc,
                groupName, ModuleCategory.HUD));
        mods.add(create(activity, manager, overlayManager, ModIds.KEYSTROKES_HUD,
                R.string.skynox_mod_keystrokes_hud, R.string.skynox_mod_keystrokes_hud_desc,
                groupName, ModuleCategory.HUD));

        return mods;
    }

    private static UnifiedMod create(Activity activity, InbuiltModManager manager,
                                     InbuiltOverlayManager overlayManager, String id,
                                     int nameRes, int descRes, String groupName,
                                     ModuleCategory category) {
        UnifiedMod result = create(activity, manager, overlayManager, id, nameRes, descRes, groupName);
        result.setCategory(category);
        return result;
    }

    private static UnifiedMod create(Activity activity, InbuiltModManager manager,
                                     InbuiltOverlayManager overlayManager, String id,
                                     int nameRes, int descRes, String groupName) {
        boolean active;
        if (SkyNoxModules.isSkyNoxModule(id)) {
            // These modules have no overlay button; their state lives in the module manager.
            active = manager.resolveInbuiltModEnabled(id, false);
        } else {
            active = overlayManager != null
                    ? overlayManager.isModActive(id)
                    : manager.resolveInbuiltModEnabled(id, false);
        }
        boolean customConfig = ModIds.MORE_BUTTONS.equals(id) || ModIds.SHADER_PACKS.equals(id);
        UnifiedMod.ConfigOpenHandler openHandler = null;
        if (ModIds.MORE_BUTTONS.equals(id)) {
            openHandler = mod -> MoreButtonsEditor.show(activity);
        } else if (ModIds.SHADER_PACKS.equals(id)) {
            openHandler = mod -> org.levimc.launcher.core.shaders.ShaderManagerDialog.show(activity);
        }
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
                (mod, enabled) -> setEnabled(activity, manager, mod, enabled),
                (mod, config, value) -> setConfig(activity, manager, mod, config, value),
                openHandler
        );
        if (!result.getConfigEntries().isEmpty()) {
            result.setLocalConfigSchema(createLocalConfigSchema(activity, result));
        }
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
        if (ModIds.MORE_BUTTONS.equals(modId) || ModIds.SHADER_PACKS.equals(modId)) return configs;
        if (SkyNoxModules.isSkyNoxModule(modId)) {
            if (ModIds.MOTION_BLUR.equals(modId)) {
                configs.add(config(SkyNoxModules.CONFIG_INTENSITY,
                        context.getString(R.string.skynox_mod_motion_blur_intensity),
                        UnifiedMod.ConfigType.SLIDER_INT,
                        "35", "5", "85",
                        String.valueOf(manager.getModInt(modId, SkyNoxModules.CONFIG_INTENSITY, 35))));
            } else if (ModIds.FULLBRIGHT.equals(modId)) {
                configs.add(config(SkyNoxModules.CONFIG_STRENGTH,
                        context.getString(R.string.skynox_mod_fullbright_strength),
                        UnifiedMod.ConfigType.SLIDER_INT,
                        "60", "0", "100",
                        String.valueOf(manager.getModInt(modId, SkyNoxModules.CONFIG_STRENGTH, 60))));
            } else if (ModIds.UNCAP_FPS.equals(modId)) {
                int maxFps = Math.max(60,
                        org.levimc.launcher.core.minecraft.FpsLimitController
                                .getMaxRefreshRate(context));
                configs.add(config(SkyNoxModules.CONFIG_TARGET_FPS,
                        context.getString(R.string.skynox_mod_uncap_fps_target),
                        UnifiedMod.ConfigType.SLIDER_INT,
                        String.valueOf(Math.min(120, maxFps)), "60", String.valueOf(maxFps),
                        String.valueOf(Math.min(
                                manager.getModInt(modId, SkyNoxModules.CONFIG_TARGET_FPS, 120),
                                maxFps))));
            }
            return configs;
        }
        if (ModIds.ARMOR_HUD.equals(modId)) {
            configs.add(config(CFG_ARMOR_NUMBER_MODE,
                    context.getString(R.string.skynox_armor_number_mode),
                    UnifiedMod.ConfigType.TOGGLE, "false", "", "",
                    String.valueOf(manager.getModBool(modId, CFG_ARMOR_NUMBER_MODE, false))));
            configs.add(config(CFG_ARMOR_ANCHOR,
                    context.getString(R.string.skynox_armor_anchor),
                    UnifiedMod.ConfigType.SLIDER_INT, "7", "0", "8",
                    String.valueOf(manager.getModInt(modId, CFG_ARMOR_ANCHOR, 7))));
            configs.add(config(CFG_ARMOR_OFFSET_X,
                    context.getString(R.string.skynox_armor_offset_x),
                    UnifiedMod.ConfigType.SLIDER_INT, "-128", "-400", "400",
                    String.valueOf(manager.getModInt(modId, CFG_ARMOR_OFFSET_X, -128))));
            configs.add(config(CFG_ARMOR_OFFSET_Y,
                    context.getString(R.string.skynox_armor_offset_y),
                    UnifiedMod.ConfigType.SLIDER_INT, "-28", "-400", "400",
                    String.valueOf(manager.getModInt(modId, CFG_ARMOR_OFFSET_Y, -28))));
            configs.add(config(CFG_ARMOR_SIZE,
                    context.getString(R.string.skynox_armor_size),
                    UnifiedMod.ConfigType.SLIDER_INT, "18", "12", "28",
                    String.valueOf(manager.getModInt(modId, CFG_ARMOR_SIZE, 18))));
            return configs;
        }
        if (ModIds.CUSTOM_CROSSHAIR.equals(modId)) {
            configs.add(config(CFG_CROSSHAIR_PRESET,
                    context.getString(R.string.skynox_crosshair_preset),
                    UnifiedMod.ConfigType.SLIDER_INT, "1", "1", "33",
                    String.valueOf(manager.getModInt(modId, CFG_CROSSHAIR_PRESET, 1))));
            configs.add(config(CFG_CROSSHAIR_COLOR,
                    context.getString(R.string.skynox_crosshair_color),
                    UnifiedMod.ConfigType.SLIDER_INT, "1", "1", "9",
                    String.valueOf(manager.getModInt(modId, CFG_CROSSHAIR_COLOR, 1))));
            configs.add(config(CFG_CROSSHAIR_OUTLINES,
                    context.getString(R.string.skynox_crosshair_outlines),
                    UnifiedMod.ConfigType.TOGGLE, "false", "", "",
                    String.valueOf(manager.getModBool(modId, CFG_CROSSHAIR_OUTLINES, false))));
            return configs;
        }
        if (isPackHudModule(modId)) {
            configs.add(config(CFG_PACK_ANCHOR,
                    context.getString(R.string.skynox_pack_anchor),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    String.valueOf(defaultPackAnchor(modId)), "0", "8",
                    String.valueOf(manager.getModInt(modId, CFG_PACK_ANCHOR, defaultPackAnchor(modId)))));
            configs.add(config(CFG_PACK_OFFSET_X,
                    context.getString(R.string.skynox_pack_offset_x),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    String.valueOf(defaultPackOffsetX(modId)), "-400", "400",
                    String.valueOf(manager.getModInt(modId, CFG_PACK_OFFSET_X, defaultPackOffsetX(modId)))));
            configs.add(config(CFG_PACK_OFFSET_Y,
                    context.getString(R.string.skynox_pack_offset_y),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    String.valueOf(defaultPackOffsetY(modId)), "-400", "400",
                    String.valueOf(manager.getModInt(modId, CFG_PACK_OFFSET_Y, defaultPackOffsetY(modId)))));
            configs.add(config(CFG_PACK_OPACITY,
                    context.getString(R.string.skynox_pack_opacity),
                    UnifiedMod.ConfigType.SLIDER_INT,
                    "70", "0", "100",
                    String.valueOf(manager.getModInt(modId, CFG_PACK_OPACITY, 70))));
            if (ModIds.DIRECTION_HUD.equals(modId)) {
                configs.add(config(CFG_PACK_ROTATION,
                        context.getString(R.string.skynox_pack_direction_rotation),
                        UnifiedMod.ConfigType.TOGGLE, "false", "", "",
                        String.valueOf(manager.getModBool(modId, CFG_PACK_ROTATION, false))));
            }
            return configs;
        }
        if (ModIds.JAVA_HAND_SWING.equals(modId)) {
            configs.add(activationKeybind(context, manager, modId));
            return configs;
        }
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

        if (ModIds.CPS_DISPLAY.equals(modId)) {
            configs.add(config("show_left",
                    context.getString(R.string.skynox_cps_show_left),
                    UnifiedMod.ConfigType.TOGGLE, "true", "", "",
                    String.valueOf(manager.getModBool(ModIds.CPS_DISPLAY, "show_left", true))));
            configs.add(config("show_right",
                    context.getString(R.string.skynox_cps_show_right),
                    UnifiedMod.ConfigType.TOGGLE, "true", "", "",
                    String.valueOf(manager.getModBool(ModIds.CPS_DISPLAY, "show_right", true))));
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
        if (!ModIds.CHICK_PET.equals(modId) && !ModIds.AUTO_SPRINT.equals(modId)
                && !ModIds.ZOOM.equals(modId) && !isTelemetryHudMod(modId)) {
            configs.add(activationKeybind(context, manager, modId));
        }
        return configs;
    }

    private static boolean isTelemetryHudMod(String modId) {
        return ModIds.COORDINATES_HUD.equals(modId)
                || ModIds.SPEED_HUD.equals(modId)
                || ModIds.FRAME_TIME_HUD.equals(modId)
                || ModIds.KEYSTROKES_HUD.equals(modId);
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

    private static void setEnabled(android.content.Context context, InbuiltModManager manager,
                                   UnifiedMod mod, boolean enabled) {
        if (ModIds.SHADER_PACKS.equals(mod.getId())) {
            manager.setInbuiltModEnabled(mod.getId(), false);
            org.levimc.launcher.core.shaders.ShaderManagerDialog.show(context);
            return;
        }
        if (SkyNoxModules.isSkyNoxModule(mod.getId())) {
            boolean applied = SkyNoxModules.setEnabled(context, mod.getId(), enabled);
            if (enabled && !applied) {
                manager.setInbuiltModEnabled(mod.getId(), false);
                Toast.makeText(context, R.string.skynox_module_apply_failed,
                        Toast.LENGTH_SHORT).show();
                if (mod.isEnabled()) {
                    mod.applyEnabled(false);
                }
                return;
            }
            manager.setInbuiltModEnabled(mod.getId(), enabled);
            return;
        }
        manager.setInbuiltModEnabled(mod.getId(), enabled);
        if (isPackModule(mod.getId())) {
            // The bundled resource pack owns these visuals. Minecraft reloads UI definitions
            // when a world is entered, so tell the user instead of pretending it is live.
            Toast.makeText(context, R.string.skynox_pack_reload_hint,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        InbuiltOverlayManager overlayManager = InbuiltOverlayManager.getInstance();
        if (overlayManager != null) {
            overlayManager.handleModToggle(mod.getId(), enabled);
        }
    }

    private static boolean isPackModule(String modId) {
        return ModIds.ARMOR_HUD.equals(modId) || ModIds.CUSTOM_CROSSHAIR.equals(modId)
                || isPackHudModule(modId);
    }

    private static boolean isPackHudModule(String modId) {
        return ModIds.DIRECTION_HUD.equals(modId)
                || ModIds.BOW_INDICATOR.equals(modId)
                || ModIds.CLOCK_COMPASS.equals(modId);
    }

    private static int defaultPackAnchor(String modId) {
        if (ModIds.DIRECTION_HUD.equals(modId)) return 1;
        if (ModIds.BOW_INDICATOR.equals(modId)) return 3;
        return 6;
    }

    private static int defaultPackOffsetX(String modId) {
        if (ModIds.DIRECTION_HUD.equals(modId)) return 9;
        if (ModIds.BOW_INDICATOR.equals(modId)) return 2;
        return 62;
    }

    private static int defaultPackOffsetY(String modId) {
        if (ModIds.DIRECTION_HUD.equals(modId)) return 20;
        if (ModIds.BOW_INDICATOR.equals(modId)) return 0;
        return -76;
    }

    private static void setConfig(android.content.Context context, InbuiltModManager manager,
                                  UnifiedMod mod, UnifiedMod.ConfigEntry config, String value) {
        if (SkyNoxModules.isSkyNoxModule(mod.getId())) {
            SkyNoxModules.applyConfig(context, mod.getId(), config.key, value);
            return;
        }
        if (ModIds.ARMOR_HUD.equals(mod.getId())) {
            switch (config.key) {
                case CFG_ARMOR_NUMBER_MODE:
                    manager.setModBool(mod.getId(), CFG_ARMOR_NUMBER_MODE, parseBoolean(value));
                    break;
                case CFG_ARMOR_ANCHOR:
                    manager.setModInt(mod.getId(), CFG_ARMOR_ANCHOR,
                            clamp(parseInt(value, 7), 0, 8));
                    break;
                case CFG_ARMOR_OFFSET_X:
                    manager.setModInt(mod.getId(), CFG_ARMOR_OFFSET_X,
                            clamp(parseInt(value, -128), -400, 400));
                    break;
                case CFG_ARMOR_OFFSET_Y:
                    manager.setModInt(mod.getId(), CFG_ARMOR_OFFSET_Y,
                            clamp(parseInt(value, -28), -400, 400));
                    break;
                case CFG_ARMOR_SIZE:
                    manager.setModInt(mod.getId(), CFG_ARMOR_SIZE,
                            clamp(parseInt(value, 18), 12, 28));
                    break;
                default:
                    break;
            }
            Toast.makeText(context, R.string.skynox_pack_reload_hint,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (ModIds.CUSTOM_CROSSHAIR.equals(mod.getId())) {
            switch (config.key) {
                case CFG_CROSSHAIR_PRESET:
                    manager.setModInt(mod.getId(), CFG_CROSSHAIR_PRESET,
                            clamp(parseInt(value, 1), 1, 33));
                    break;
                case CFG_CROSSHAIR_COLOR:
                    manager.setModInt(mod.getId(), CFG_CROSSHAIR_COLOR,
                            clamp(parseInt(value, 1), 1, 9));
                    break;
                case CFG_CROSSHAIR_OUTLINES:
                    manager.setModBool(mod.getId(), CFG_CROSSHAIR_OUTLINES, parseBoolean(value));
                    break;
                default:
                    break;
            }
            Toast.makeText(context, R.string.skynox_pack_reload_hint,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (isPackHudModule(mod.getId())) {
            switch (config.key) {
                case CFG_PACK_ANCHOR:
                    manager.setModInt(mod.getId(), CFG_PACK_ANCHOR,
                            clamp(parseInt(value, defaultPackAnchor(mod.getId())), 0, 8));
                    break;
                case CFG_PACK_OFFSET_X:
                    manager.setModInt(mod.getId(), CFG_PACK_OFFSET_X,
                            clamp(parseInt(value, defaultPackOffsetX(mod.getId())), -400, 400));
                    break;
                case CFG_PACK_OFFSET_Y:
                    manager.setModInt(mod.getId(), CFG_PACK_OFFSET_Y,
                            clamp(parseInt(value, defaultPackOffsetY(mod.getId())), -400, 400));
                    break;
                case CFG_PACK_OPACITY:
                    manager.setModInt(mod.getId(), CFG_PACK_OPACITY,
                            clamp(parseInt(value, 70), 0, 100));
                    break;
                case CFG_PACK_ROTATION:
                    manager.setModBool(mod.getId(), CFG_PACK_ROTATION, parseBoolean(value));
                    break;
                default:
                    break;
            }
            Toast.makeText(context, R.string.skynox_pack_reload_hint,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (ModIds.CPS_DISPLAY.equals(mod.getId())
                && ("show_left".equals(config.key) || "show_right".equals(config.key))) {
            manager.setModBool(ModIds.CPS_DISPLAY, config.key, parseBoolean(value));
            InbuiltOverlayManager cpsManager = InbuiltOverlayManager.getInstance();
            if (cpsManager != null) cpsManager.applyConfigurationChanges(ModIds.CPS_DISPLAY);
            return;
        }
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
                break;
            case CFG_OVERLAY_OPACITY:
                manager.setOverlayOpacity(mod.getId(), parseInt(value, manager.getOverlayOpacity(mod.getId())));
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static boolean parseBoolean(String value) {
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }
}
