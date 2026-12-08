package org.levimc.launcher.core.shaders;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.json.JSONArray;
import org.json.JSONObject;
import org.levimc.launcher.R;
import org.levimc.launcher.core.minecraft.MinecraftLaunchSession;
import org.levimc.launcher.core.minecraft.MinecraftRuntimePreparer;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyLibs;
import org.levimc.launcher.core.versions.GameVersion;
import org.levimc.launcher.core.minecraft.MinecraftLauncher;
import org.levimc.launcher.util.LauncherStorage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Real shader-pack manager for Minecraft Bedrock.
 *
 * <p>Bedrock uses RenderDragon; Java Edition OptiFine/Iris packs contain GLSL shader
 * programs that RenderDragon cannot load. Those packs are listed as UNSUPPORTED with the
 * actual reason instead of being renamed and shipped as if they worked. Bedrock-native
 * RenderDragon packs (compiled {@code .material.bin} materials) can be imported,
 * registered globally and removed again.</p>
 */
public final class ShaderManager {
    public enum Status {
        SUPPORTED,
        EXPERIMENTAL,
        UNSUPPORTED
    }

    public static final class ShaderPack {
        public final String id;
        public final String name;
        public final Status status;
        public final String reason;
        public final boolean removable;

        ShaderPack(String id, String name, Status status, String reason, boolean removable) {
            this.id = id;
            this.name = name;
            this.status = status;
            this.reason = reason;
            this.removable = removable;
        }
    }

    public static final String VANILLA_ID = "vanilla";
    private static final String PREFS = "skynox_shaders";
    private static final String KEY_SELECTED = "selected_shader";
    private static final String KEY_IMPORTED = "imported_shaders";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ShaderManager() {
    }

    public static List<ShaderPack> getPacks(Context context) {
        List<ShaderPack> packs = new ArrayList<>();
        packs.add(new ShaderPack(VANILLA_ID, "Vanilla (Default)", Status.SUPPORTED,
                "Minecraft's own RenderDragon output. No external shader pack is applied.", false));
        packs.add(javaPack(context, "bsl", "BSL Shaders"));
        packs.add(javaPack(context, "complementary_reimagined", "Complementary Reimagined"));
        packs.add(javaPack(context, "bliss", "Bliss"));
        packs.add(javaPack(context, "makeup_ultra_fast", "MakeUp Ultra Fast"));
        packs.addAll(readImported(context));
        return packs;
    }

    private static ShaderPack javaPack(Context context, String id, String name) {
        // The native compatibility contract is authoritative: RenderDragon does not
        // load Java Edition GLSL packs, regardless of the file name.
        boolean supported = SkyLibs.isShaderKindSupported(1);
        return new ShaderPack(id, name,
                supported ? Status.EXPERIMENTAL : Status.UNSUPPORTED,
                context.getString(R.string.skynox_shader_java_unsupported_reason), false);
    }

    public static ShaderPack findPack(Context context, String id) {
        for (ShaderPack pack : getPacks(context)) {
            if (pack.id.equals(id)) return pack;
        }
        return null;
    }

    public static String getSelectedId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String id = prefs.getString(KEY_SELECTED, VANILLA_ID);
        if (findPack(context, id) == null) return VANILLA_ID;
        return id;
    }

    public static ShaderPack getSelected(Context context) {
        return findPack(context, getSelectedId(context));
    }

    /** Returns false when the pack cannot actually run on Bedrock. */
    public static boolean select(Context context, String id) {
        ShaderPack pack = findPack(context, id);
        if (pack == null || pack.status == Status.UNSUPPORTED) return false;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_SELECTED, pack.id).apply();
        applySelection(context);
        return true;
    }

    /** Registers only the selected imported pack and removes the others from global packs. */
    public static void applySelection(Context context) {
        List<ImportedRecord> records = readImportedRecords(context);
        String selected = getSelectedId(context);
        for (File gameData : getGameDataDirs(context)) {
            File mcpe = new File(gameData, "minecraftpe");
            //noinspection ResultOfMethodCallIgnored
            mcpe.mkdirs();
            File global = new File(mcpe, "global_resource_packs.json");
            for (ImportedRecord record : records) {
                boolean active = record.id.equals(selected);
                try {
                    if (active) {
                        registerGlobalPack(global, record.uuid, record.version);
                    } else {
                        unregisterGlobalPack(global, record.uuid);
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static String describeEngine(Context context, String minecraftVersion) {
        StringBuilder out = new StringBuilder();
        boolean renderDragon = minecraftVersion != null
                && (SkyLibs.isVersionAtLeast(minecraftVersion, "1.16.200")
                || org.levimc.launcher.core.minecraft.MinecraftVersion.isAtLeast(
                        minecraftVersion, "1.16.200"));
        out.append(renderDragon ? "RenderDragon" : "Legacy renderer");
        out.append(" · Minecraft ").append(minecraftVersion == null ? "unknown" : minecraftVersion);
        String renderer = SkyLibs.getRendererInfo();
        if (!renderer.isEmpty()) out.append(" · ").append(renderer);
        int tier = SkyLibs.getShaderTier();
        if (tier > 0) out.append(" · GLES tier ").append(tier);
        if (hasVulkan(context)) out.append(" · Vulkan capable");
        return out.toString();
    }

    private static boolean hasVulkan(Context context) {
        try {
            return Build.VERSION.SDK_INT >= 24
                    && context.getPackageManager().hasSystemFeature(
                    PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static File[] getGameDataDirs(Context context) {
        MinecraftRuntimePreparer.PreparedRuntime runtime =
                MinecraftLaunchSession.INSTANCE.getPreparedRuntime();
        if (runtime == null || runtime.getVersion() == null) return new File[0];
        GameVersion version = runtime.getVersion();
        String profileId = MinecraftLauncher.getStorageProfileId(version);
        boolean isolation = version.versionIsolation;
        return new File[]{
                LauncherStorage.getStorageGameDataDir(context, profileId, isolation, true),
                LauncherStorage.getStorageGameDataDir(context, profileId, isolation, false)
        };
    }

    /**
     * Imports a Bedrock RenderDragon shader pack and registers it globally. The game reads
     * global packs when it (re)loads resources, so the change applies after a restart or
     * world reload; the dialog says so explicitly.
     */
    public static ShaderPack importPack(Context context, Uri uri, String displayName)
            throws IOException {
        if (uri == null) throw new IOException("No file selected");
        File temp = File.createTempFile("skynox-shader-", ".mcpack", context.getCacheDir());
        try {
            try (InputStream input = context.getContentResolver().openInputStream(uri)) {
                if (input == null) throw new IOException("Unable to read the selected file");
                try (FileOutputStream output = new FileOutputStream(temp)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = input.read(buffer)) > 0) output.write(buffer, 0, read);
                }
            }
            ImportedManifest manifest = validate(temp);
            String safeName = sanitize(displayName == null || displayName.isEmpty()
                    ? manifest.name : displayName);
            String dirName = safeName + "_" + manifest.uuid.substring(0, 8);
            File[] gameDataDirs = getGameDataDirs(context);
            if (gameDataDirs.length == 0) {
                throw new IOException("No Minecraft game data directory is available yet");
            }
            for (File gameData : gameDataDirs) {
                installInto(gameData, temp, dirName);
            }
            ImportedRecord record = new ImportedRecord();
            record.id = "imported:" + manifest.uuid;
            record.name = manifest.name;
            record.uuid = manifest.uuid;
            record.dirName = dirName;
            record.version = manifest.version;
            saveImported(context, record);
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY_SELECTED, record.id).apply();
            applySelection(context);
            return new ShaderPack(record.id, record.name, Status.EXPERIMENTAL,
                    context.getString(R.string.skynox_shader_imported_reason), true);
        } finally {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
        }
    }

    private static ImportedManifest validate(File file) throws IOException {
        if (SkyLibs.isLoaded() && !SkyLibs.isShaderKindSupported(0)) {
            throw new IOException("The current renderer does not accept RenderDragon material packs.");
        }
        try (ZipFile zip = new ZipFile(file)) {
            ZipEntry manifestEntry = zip.getEntry("manifest.json");
            if (manifestEntry == null) throw new IOException("manifest.json is missing");
            JsonObject manifest;
            try (InputStreamReader reader = new InputStreamReader(
                    zip.getInputStream(manifestEntry), StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject()) throw new IOException("manifest.json is not an object");
                manifest = parsed.getAsJsonObject();
            }
            if (!manifest.has("header") || !manifest.get("header").isJsonObject()) {
                throw new IOException("manifest.json has no header");
            }
            JsonObject header = manifest.getAsJsonObject("header");
            String uuid = header.has("uuid") ? header.get("uuid").getAsString() : "";
            if (uuid.isEmpty()) throw new IOException("Pack UUID is missing");
            JsonArray version = header.has("version") && header.get("version").isJsonArray()
                    ? header.getAsJsonArray("version") : new JsonArray();
            if (version.size() < 3) throw new IOException("Pack version is incomplete");
            String name = header.has("name") ? header.get("name").getAsString() : "Imported Shader";

            boolean hasMaterial = false;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                String entryName = entries.nextElement().getName().toLowerCase(Locale.US);
                if (entryName.startsWith("renderer/materials/") && entryName.endsWith(".material.bin")) {
                    hasMaterial = true;
                    break;
                }
                if (entryName.startsWith("materials/") && entryName.endsWith(".material")) {
                    hasMaterial = true;
                    break;
                }
            }
            if (!hasMaterial) {
                throw new IOException(
                        "No RenderDragon materials found. Java Edition OptiFine/Iris shader packs cannot run on Bedrock.");
            }

            ImportedManifest result = new ImportedManifest();
            result.uuid = uuid;
            result.version = new int[3];
            for (int i = 0; i < 3; i++) result.version[i] = version.get(i).getAsInt();
            result.name = name;
            return result;
        } catch (RuntimeException error) {
            throw new IOException("Invalid shader pack: " + error.getMessage(), error);
        }
    }

    private static void installInto(File gameData, File zipFile, String dirName)
            throws IOException {
        File resourcePacks = new File(gameData, "resource_packs");
        File target = new File(resourcePacks, dirName);
        deleteRecursively(target);
        if (!target.mkdirs() && !target.isDirectory()) {
            throw new IOException("Unable to create " + target);
        }
        try (ZipFile zip = new ZipFile(zipFile)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                File out = new File(target, entry.getName());
                if (!out.getCanonicalPath().startsWith(target.getCanonicalPath() + File.separator)) {
                    throw new IOException("Unsafe path in shader pack: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    //noinspection ResultOfMethodCallIgnored
                    out.mkdirs();
                    continue;
                }
                File parent = out.getParentFile();
                if (parent != null) //noinspection ResultOfMethodCallIgnored
                    parent.mkdirs();
                try (InputStream input = zip.getInputStream(entry);
                     FileOutputStream output = new FileOutputStream(out)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = input.read(buffer)) > 0) output.write(buffer, 0, read);
                }
            }
        }
        File mcpe = new File(gameData, "minecraftpe");
        //noinspection ResultOfMethodCallIgnored
        mcpe.mkdirs();
    }

    private static void registerGlobalPack(File globalFile, String uuid, int[] version)
            throws IOException {
        JsonArray entries = new JsonArray();
        if (globalFile.isFile()) {
            try (java.io.FileReader reader = new java.io.FileReader(globalFile)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed != null && parsed.isJsonArray()) {
                    for (JsonElement element : parsed.getAsJsonArray()) {
                        if (element.isJsonObject()) {
                            JsonObject object = element.getAsJsonObject();
                            if (object.has("pack_id")
                                    && uuid.equalsIgnoreCase(object.get("pack_id").getAsString())) {
                                continue;
                            }
                        }
                        entries.add(element.deepCopy());
                    }
                }
            } catch (Exception ignored) {
            }
        }
        JsonObject entry = new JsonObject();
        entry.addProperty("pack_id", uuid);
        JsonArray versionArray = new JsonArray();
        for (int value : version) versionArray.add(value);
        entry.add("version", versionArray);
        JsonArray result = new JsonArray();
        result.add(entry);
        for (JsonElement element : entries) result.add(element);
        try (java.io.FileWriter writer = new java.io.FileWriter(globalFile, false)) {
            GSON.toJson(result, writer);
        }
    }

    public static boolean removePack(Context context, String id) {
        List<ImportedRecord> records = readImportedRecords(context);
        ImportedRecord target = null;
        for (ImportedRecord record : records) {
            if (record.id.equals(id)) {
                target = record;
                break;
            }
        }
        if (target == null) return false;
        for (File gameData : getGameDataDirs(context)) {
            File dir = new File(new File(gameData, "resource_packs"), target.dirName);
            deleteRecursively(dir);
            unregisterGlobalPack(new File(new File(gameData, "minecraftpe"),
                    "global_resource_packs.json"), target.uuid);
        }
        records.remove(target);
        writeImportedRecords(context, records);
        if (getSelectedId(context).equals(id)) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY_SELECTED, VANILLA_ID).apply();
        }
        applySelection(context);
        return true;
    }

    private static void unregisterGlobalPack(File globalFile, String uuid) {
        if (!globalFile.isFile()) return;
        try (java.io.FileReader reader = new java.io.FileReader(globalFile)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (parsed == null || !parsed.isJsonArray()) return;
            JsonArray kept = new JsonArray();
            for (JsonElement element : parsed.getAsJsonArray()) {
                if (element.isJsonObject()) {
                    JsonObject object = element.getAsJsonObject();
                    if (object.has("pack_id")
                            && uuid.equalsIgnoreCase(object.get("pack_id").getAsString())) {
                        continue;
                    }
                }
                kept.add(element.deepCopy());
            }
            try (java.io.FileWriter writer = new java.io.FileWriter(globalFile, false)) {
                GSON.toJson(kept, writer);
            }
        } catch (Exception ignored) {
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private static String sanitize(String value) {
        String safe = value == null ? "shader" : value
                .replaceAll("[^A-Za-z0-9._-]", "_")
                .replaceAll("_+", "_")
                .trim();
        if (safe.isEmpty()) safe = "shader";
        return safe.length() > 48 ? safe.substring(0, 48) : safe;
    }

    private static List<ShaderPack> readImported(Context context) {
        List<ShaderPack> result = new ArrayList<>();
        for (ImportedRecord record : readImportedRecords(context)) {
            result.add(new ShaderPack(record.id, record.name, Status.EXPERIMENTAL,
                    context.getString(R.string.skynox_shader_imported_reason), true));
        }
        return result;
    }

    private static List<ImportedRecord> readImportedRecords(Context context) {
        List<ImportedRecord> result = new ArrayList<>();
        String raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_IMPORTED, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) continue;
                ImportedRecord record = new ImportedRecord();
                record.id = object.optString("id");
                record.name = object.optString("name");
                record.uuid = object.optString("uuid");
                record.dirName = object.optString("dir_name");
                JSONArray version = object.optJSONArray("version");
                record.version = new int[]{
                        version == null ? 1 : version.optInt(0, 1),
                        version == null ? 0 : version.optInt(1, 0),
                        version == null ? 0 : version.optInt(2, 0)
                };
                if (!record.id.isEmpty() && !record.uuid.isEmpty()) result.add(record);
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private static void saveImported(Context context, ImportedRecord record) {
        List<ImportedRecord> records = readImportedRecords(context);
        records.removeIf(existing -> existing.id.equals(record.id));
        records.add(record);
        writeImportedRecords(context, records);
    }

    private static void writeImportedRecords(Context context, List<ImportedRecord> records) {
        JSONArray array = new JSONArray();
        for (ImportedRecord record : records) {
            try {
                JSONObject object = new JSONObject();
                object.put("id", record.id);
                object.put("name", record.name);
                object.put("uuid", record.uuid);
                object.put("dir_name", record.dirName);
                JSONArray versionArray = new JSONArray();
                for (int value : record.version) versionArray.put(value);
                object.put("version", versionArray);
                array.put(object);
            } catch (Exception ignored) {
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_IMPORTED, array.toString()).apply();
    }

    private static final class ImportedManifest {
        String uuid;
        String name;
        int[] version;
    }

    private static final class ImportedRecord {
        String id;
        String name;
        String uuid;
        String dirName;
        int[] version;
    }
}
