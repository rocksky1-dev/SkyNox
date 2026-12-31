package org.levimc.launcher.core.minecraft;

import android.content.Context;
import android.content.res.AssetManager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Installs and syncs the Default SkyNox Resource Pack into Minecraft Bedrock's
 * global_resource_packs.json so SkyNox branding, Glacier-based UI, shader panorama,
 * and modules apply automatically at top priority.
 */
public final class SkyNoxPackInstaller {
    private static final String ASSET_ROOT = "skynox_pack";
    private static final String PACK_DIR_NAME = "skynox_default_pack";
    private static final String PACK_UUID = "f507792b-4da5-4d83-9f90-17cb50e36b7f";
    private static final int[] PACK_VERSION = {1, 0, 1};
    private static final String BUILD_STAMP = ".skynox_pack_build";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SkyNoxPackInstaller() {}

    public static void sync(Context context, File... gameDataDirs) {
        syncContent(context, gameDataDirs);
        registerGlobal(gameDataDirs);
    }

    /**
     * Copies the bundled pack only when its build stamp is missing or stale, then applies
     * module config. This removes a full delete-and-copy of every pack file from every
     * launch while keeping the pack contents deterministic after an app update.
     *
     * @return number of game-data directories that have a usable pack
     */
    public static int syncContent(Context context, File... gameDataDirs) {
        if (context == null || gameDataDirs == null) return 0;
        String stampValue = buildStampValue();
        int synced = 0;

        for (File gameDataDir : gameDataDirs) {
            if (gameDataDir == null) continue;
            try {
                File resourcePacksDir = new File(gameDataDir, "resource_packs");
                File targetPackDir = new File(resourcePacksDir, PACK_DIR_NAME);
                if (!resourcePacksDir.isDirectory() && !resourcePacksDir.mkdirs()) continue;

                File stampFile = new File(targetPackDir, BUILD_STAMP);
                boolean cacheHit = targetPackDir.isDirectory()
                        && new File(targetPackDir, "manifest.json").isFile()
                        && new File(targetPackDir, "config.json").isFile()
                        && stampFile.isFile()
                        && stampValue.equals(new String(Files.readAllBytes(stampFile.toPath()),
                        StandardCharsets.UTF_8).trim());
                if (!cacheHit) {
                    // Wipe stale files from previous pack builds so no old JSONs conflict.
                    deleteRecursively(targetPackDir);
                    copyAssetTree(context.getAssets(), ASSET_ROOT, targetPackDir);
                    //noinspection ResultOfMethodCallIgnored
                    stampFile.getParentFile().mkdirs();
                    Files.write(stampFile.toPath(), stampValue.getBytes(StandardCharsets.UTF_8));
                }
                applyModuleConfig(context, targetPackDir);
                synced++;
            } catch (Throwable ignored) {
            }
        }
        return synced;
    }

    /** Writes the global pack entry only after content sync and after other pack writers. */
    public static void registerGlobal(File... gameDataDirs) {
        if (gameDataDirs == null) return;
        for (File gameDataDir : gameDataDirs) {
            if (gameDataDir == null) continue;
            try {
                File targetPackDir = new File(new File(gameDataDir, "resource_packs"), PACK_DIR_NAME);
                if (!new File(targetPackDir, "manifest.json").isFile()) continue;
                File mcpeDir = new File(gameDataDir, "minecraftpe");
                if (!mcpeDir.isDirectory() && !mcpeDir.mkdirs()) continue;
                ensureGlobalPackRegistered(new File(mcpeDir, "global_resource_packs.json"));
            } catch (Throwable ignored) {
            }
        }
    }

    private static String buildStampValue() {
        return PACK_VERSION[0] + "." + PACK_VERSION[1] + "." + PACK_VERSION[2];
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private static void copyAssetTree(AssetManager assets, String assetPath, File targetDir) throws IOException {
        String[] children = assets.list(assetPath);
        if (children == null || children.length == 0) {
            File parent = targetDir.getParentFile();
            if (parent != null && !parent.isDirectory()) {
                //noinspection ResultOfMethodCallIgnored
                parent.mkdirs();
            }
            try (InputStream in = assets.open(assetPath);
                 FileOutputStream out = new FileOutputStream(targetDir, false)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            return;
        }
        if (!targetDir.isDirectory()) {
            //noinspection ResultOfMethodCallIgnored
            targetDir.mkdirs();
        }
        for (String child : children) {
            copyAssetTree(assets, assetPath + "/" + child, new File(targetDir, child));
        }
    }

    private static void ensureGlobalPackRegistered(File globalFile) throws IOException {
        JsonArray others = new JsonArray();
        JsonElement current = null;
        if (globalFile.isFile()) {
            try (FileReader reader = new FileReader(globalFile)) {
                current = JsonParser.parseReader(reader);
                if (current != null && current.isJsonArray()) {
                    for (JsonElement el : current.getAsJsonArray()) {
                        if (el.isJsonObject()) {
                            JsonObject obj = el.getAsJsonObject();
                            if (obj.has("pack_id")
                                    && PACK_UUID.equalsIgnoreCase(obj.get("pack_id").getAsString().trim().toLowerCase(Locale.ROOT))) {
                                continue; // Always re-insert at index 0 (Top Priority)
                            }
                        }
                        others.add(el.deepCopy());
                    }
                }
            } catch (Exception ignored) {
            }
        }
        JsonArray entries = new JsonArray();
        JsonObject packEntry = new JsonObject();
        packEntry.addProperty("pack_id", PACK_UUID);
        JsonArray ver = new JsonArray();
        for (int v : PACK_VERSION) {
            ver.add(v);
        }
        packEntry.add("version", ver);
        entries.add(packEntry);
        for (JsonElement el : others) {
            entries.add(el);
        }
        if (current != null && current.equals(entries)) {
            return; // Already at top priority with the expected version.
        }
        try (FileWriter writer = new FileWriter(globalFile, false)) {
            GSON.toJson(entries, writer);
        }
    }

    private static final String[] ARMOR_ANCHORS = {
            "top_left", "top_middle", "top_right",
            "left_middle", "center", "right_middle",
            "bottom_left", "bottom_middle", "bottom_right"
    };

    /**
     * Writes the Java module selections into the bundled pack's config before Minecraft
     * loads it. Armor HUD and the custom crosshair are rendered by Minecraft's JSON UI
     * with real inventory bindings (armor_items collection), not by a fake overlay.
     */
    private static void applyModuleConfig(Context context, File packDir) {
        File configFile = new File(packDir, "config.json");
        if (!configFile.isFile()) return;
        try {
            String text = new String(Files.readAllBytes(configFile.toPath()), StandardCharsets.UTF_8);
            String original = text;
            InbuiltModManager manager = InbuiltModManager.getInstance(context.getApplicationContext());

            boolean armorEnabled = manager.resolveInbuiltModEnabled(ModIds.ARMOR_HUD, false);
            int anchor = clamp(manager.getModInt(ModIds.ARMOR_HUD, "armor_anchor", 7), 0, 8);
            int offsetX = clamp(manager.getModInt(ModIds.ARMOR_HUD, "armor_offset_x", -128), -400, 400);
            int offsetY = clamp(manager.getModInt(ModIds.ARMOR_HUD, "armor_offset_y", -28), -400, 400);
            int size = clamp(manager.getModInt(ModIds.ARMOR_HUD, "armor_size", 18), 12, 28);
            boolean numberMode = manager.getModBool(ModIds.ARMOR_HUD, "armor_number_mode", false);

            text = replaceBool(text, "\\$armorhud", armorEnabled);
            text = replaceString(text, "\\$armorhud_anchor\\|default", ARMOR_ANCHORS[anchor]);
            text = replaceArray(text, "\\$armorhud_offset\\|default", offsetX + ", " + offsetY);
            text = replaceBool(text, "\\$armorhud_show_numbers\\|default", numberMode);
            text = replaceNumber(text, "\\$armorhud_size\\|default", size);

            boolean crosshairEnabled = manager.resolveInbuiltModEnabled(ModIds.CUSTOM_CROSSHAIR, false);
            int preset = crosshairEnabled
                    ? clamp(manager.getModInt(ModIds.CUSTOM_CROSSHAIR, "crosshair_preset", 1), 1, 33)
                    : 1;
            int color = crosshairEnabled
                    ? clamp(manager.getModInt(ModIds.CUSTOM_CROSSHAIR, "crosshair_color", 1), 1, 9)
                    : 1;
            boolean outlines = crosshairEnabled
                    && manager.getModBool(ModIds.CUSTOM_CROSSHAIR, "crosshair_outlines", false);
            text = replaceNumber(text, "\\$crosshair_default_preset_index", preset);
            text = replaceNumber(text, "\\$crosshair_color_default_preset_index", color);
            text = replaceBool(text, "\\$show_crosshair_outlines", outlines);

            text = applyDirectionHudConfig(text, manager);
            text = applyPackHudConfig(text, manager, ModIds.BOW_INDICATOR, "bowindicator",
                    3, 2, 0, 70);
            text = applyPackHudConfig(text, manager, ModIds.CLOCK_COMPASS, "clockcompass",
                    6, 62, -76, 70);

            if (!text.equals(original)) {
                Files.write(configFile.toPath(), text.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {
            // The bundled pack still works with its shipped defaults.
        }
    }

    private static String applyDirectionHudConfig(String text, InbuiltModManager manager) {
        boolean enabled = manager.resolveInbuiltModEnabled(ModIds.DIRECTION_HUD, false);
        boolean rotation = manager.getModBool(ModIds.DIRECTION_HUD, "rotation", false);
        int anchor = clamp(manager.getModInt(ModIds.DIRECTION_HUD, "anchor", 1), 0, 8);
        int offsetX = clamp(manager.getModInt(ModIds.DIRECTION_HUD, "offset_x", 9), -400, 400);
        int offsetY = clamp(manager.getModInt(ModIds.DIRECTION_HUD, "offset_y", 20), -400, 400);
        int opacity = clamp(manager.getModInt(ModIds.DIRECTION_HUD, "opacity", 70), 0, 100);
        String offset = offsetX + ", " + offsetY;
        text = replaceBool(text, "\\$directionhud", enabled);
        text = replaceBool(text, "\\$directionhud_rotation", rotation);
        text = replaceString(text, "\\$directionhud_anchor\\|default", ARMOR_ANCHORS[anchor]);
        text = replaceArray(text, "\\$directionhud_touch_offset", offset);
        text = replaceArray(text, "\\$directionhud_mouse_controller_offset", offset);
        return replaceNumberValue(text, "\\$directionhud_opacity\\|default",
                String.format(Locale.ROOT, "%.2f", opacity / 100f));
    }

    private static String applyPackHudConfig(String text, InbuiltModManager manager, String modId,
                                             String key, int defaultAnchor, int defaultOffsetX,
                                             int defaultOffsetY, int defaultOpacity) {
        boolean enabled = manager.resolveInbuiltModEnabled(modId, false);
        int anchor = clamp(manager.getModInt(modId, "anchor", defaultAnchor), 0, 8);
        int offsetX = clamp(manager.getModInt(modId, "offset_x", defaultOffsetX), -400, 400);
        int offsetY = clamp(manager.getModInt(modId, "offset_y", defaultOffsetY), -400, 400);
        int opacity = clamp(manager.getModInt(modId, "opacity", defaultOpacity), 0, 100);
        text = replaceBool(text, "\\$" + key, enabled);
        text = replaceString(text, "\\$" + key + "_anchor\\|default", ARMOR_ANCHORS[anchor]);
        text = replaceArray(text, "\\$" + key + "_offset\\|default", offsetX + ", " + offsetY);
        return replaceNumberValue(text, "\\$" + key + "_opacity\\|default",
                String.format(Locale.ROOT, "%.2f", opacity / 100f));
    }

    private static String replaceBool(String text, String key, boolean value) {
        return replaceGroups(text, "(\"" + key + "\"\\s*:\\s*)(true|false)",
                String.valueOf(value), false);
    }

    private static String replaceNumber(String text, String key, int value) {
        return replaceNumberValue(text, key, String.valueOf(value));
    }

    private static String replaceNumberValue(String text, String key, String value) {
        return replaceGroups(text, "(\"" + key + "\"\\s*:\\s*)[0-9.]+",
                value, false);
    }

    private static String replaceString(String text, String key, String value) {
        return replaceGroups(text, "(\"" + key + "\"\\s*:\\s*\")[^\"]*(\")", value, true);
    }

    private static String replaceArray(String text, String key, String value) {
        return replaceGroups(text, "(\"" + key + "\"\\s*:\\s*\\[)[^\\]]*(\\])", value, true);
    }

    private static String replaceGroups(String text, String regex, String value,
                                        boolean keepSuffixGroup) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        if (!matcher.find()) return text;
        StringBuilder result = new StringBuilder(text.length() + 16);
        result.append(text, 0, matcher.start());
        result.append(matcher.group(1)).append(value);
        if (keepSuffixGroup && matcher.groupCount() >= 2) {
            result.append(matcher.group(2));
        }
        result.append(text, matcher.end(), text.length());
        return result.toString();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
