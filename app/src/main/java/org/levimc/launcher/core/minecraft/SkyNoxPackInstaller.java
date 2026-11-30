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
import java.util.Locale;

/**
 * Installs and syncs the Default SkyNox Resource Pack into Minecraft Bedrock's
 * global_resource_packs.json so SkyNox branding, custom crosshair replacement
 * (hiding vanilla crosshair when Custom Crosshair is enabled), and UI tweaks apply automatically.
 */
public final class SkyNoxPackInstaller {
    private static final String ASSET_ROOT = "skynox_pack";
    private static final String PACK_DIR_NAME = "skynox_default_pack";
    private static final String PACK_UUID = "a4f8b1c2-5d3e-4f9a-8b1c-7e2d3f4a5b6c";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SkyNoxPackInstaller() {}

    public static void sync(Context context, File... gameDataDirs) {
        if (context == null || gameDataDirs == null) return;
        boolean hideVanillaCrosshair = InbuiltModManager.getInstance(context)
                .resolveInbuiltModEnabled(ModIds.CUSTOM_CROSSHAIR, false);

        for (File gameDataDir : gameDataDirs) {
            if (gameDataDir == null) continue;
            try {
                File resourcePacksDir = new File(gameDataDir, "resource_packs");
                File targetPackDir = new File(resourcePacksDir, PACK_DIR_NAME);
                File mcpeDir = new File(gameDataDir, "minecraftpe");
                if (!resourcePacksDir.isDirectory() && !resourcePacksDir.mkdirs()) continue;
                if (!mcpeDir.isDirectory() && !mcpeDir.mkdirs()) continue;

                copyAssetTree(context.getAssets(), ASSET_ROOT, targetPackDir);

                // If Custom Crosshair is disabled, remove transparent cross_hair.png override so vanilla crosshair shows
                File crosshairPng = new File(targetPackDir, "textures/ui/cross_hair.png");
                if (!hideVanillaCrosshair && crosshairPng.isFile()) {
                    //noinspection ResultOfMethodCallIgnored
                    crosshairPng.delete();
                }

                ensureGlobalPackRegistered(new File(mcpeDir, "global_resource_packs.json"));
            } catch (Throwable ignored) {
            }
        }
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
        if (globalFile.isFile()) {
            try (FileReader reader = new FileReader(globalFile)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed != null && parsed.isJsonArray()) {
                    for (JsonElement el : parsed.getAsJsonArray()) {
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
        ver.add(1);
        ver.add(0);
        ver.add(0);
        packEntry.add("version", ver);
        entries.add(packEntry);
        for (JsonElement el : others) {
            entries.add(el);
        }
        try (FileWriter writer = new FileWriter(globalFile, false)) {
            GSON.toJson(entries, writer);
        }
    }
}
