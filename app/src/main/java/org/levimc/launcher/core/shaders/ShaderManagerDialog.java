package org.levimc.launcher.core.shaders;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.widget.Toast;

import org.levimc.launcher.R;
import org.levimc.launcher.core.minecraft.MinecraftLaunchSession;
import org.levimc.launcher.core.minecraft.MinecraftRuntimePreparer;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Shader selection, import and removal UI. Vanilla is always the default. */
public final class ShaderManagerDialog {
    public static final int REQUEST_CODE = 0x4C52;
    private static WeakReference<Activity> pickerActivity = new WeakReference<>(null);

    private ShaderManagerDialog() {
    }

    public static void show(Context context) {
        if (!(context instanceof Activity)) return;
        Activity activity = (Activity) context;
        if (activity.isFinishing() || activity.isDestroyed()) return;

        List<ShaderManager.ShaderPack> packs = ShaderManager.getPacks(activity);
        String selectedId = ShaderManager.getSelectedId(activity);
        String[] labels = new String[packs.size()];
        for (int i = 0; i < packs.size(); i++) {
            ShaderManager.ShaderPack pack = packs.get(i);
            String status;
            switch (pack.status) {
                case SUPPORTED:
                    status = activity.getString(R.string.skynox_shader_status_supported);
                    break;
                case EXPERIMENTAL:
                    status = activity.getString(R.string.skynox_shader_status_experimental);
                    break;
                default:
                    status = activity.getString(R.string.skynox_shader_status_unsupported);
                    break;
            }
            String selected = pack.id.equals(selectedId)
                    ? activity.getString(R.string.skynox_shader_selected_marker) : "";
            labels[i] = pack.name + "  ·  " + status + selected;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(R.string.skynox_shader_title)
                .setMessage(engineSummary(activity))
                .setItems(labels, (dialog, which) -> onPackChosen(activity, packs.get(which)))
                .setPositiveButton(R.string.skynox_shader_import, (dialog, which) -> pickPack(activity))
                .setNeutralButton(R.string.skynox_shader_remove, (dialog, which) -> showRemove(activity))
                .setNegativeButton(android.R.string.cancel, null);
        builder.show();
    }

    private static String engineSummary(Activity activity) {
        MinecraftRuntimePreparer.PreparedRuntime runtime =
                MinecraftLaunchSession.INSTANCE.getPreparedRuntime();
        String version = runtime != null && runtime.getVersion() != null
                ? runtime.getVersion().versionCode : "";
        return ShaderManager.describeEngine(activity, version);
    }

    private static void onPackChosen(Activity activity, ShaderManager.ShaderPack pack) {
        if (pack.status == ShaderManager.Status.UNSUPPORTED) {
            new AlertDialog.Builder(activity)
                    .setTitle(pack.name)
                    .setMessage(pack.reason)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        boolean selected = ShaderManager.select(activity, pack.id);
        if (!selected) {
            Toast.makeText(activity, R.string.skynox_shader_select_failed, Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(activity, R.string.skynox_shader_reload_hint, Toast.LENGTH_LONG).show();
    }

    private static void showRemove(Activity activity) {
        List<ShaderManager.ShaderPack> packs = new ArrayList<>();
        for (ShaderManager.ShaderPack pack : ShaderManager.getPacks(activity)) {
            if (pack.removable) packs.add(pack);
        }
        if (packs.isEmpty()) {
            Toast.makeText(activity, R.string.skynox_shader_none_imported, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[packs.size()];
        for (int i = 0; i < packs.size(); i++) names[i] = packs.get(i).name;
        new AlertDialog.Builder(activity)
                .setTitle(R.string.skynox_shader_remove)
                .setItems(names, (dialog, which) -> {
                    boolean removed = ShaderManager.removePack(activity, packs.get(which).id);
                    Toast.makeText(activity,
                            removed ? R.string.skynox_shader_removed : R.string.skynox_shader_remove_failed,
                            Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void pickPack(Activity activity) {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            pickerActivity = new WeakReference<>(activity);
            activity.startActivityForResult(intent, REQUEST_CODE);
        } catch (Throwable error) {
            Toast.makeText(activity, R.string.skynox_shader_picker_failed, Toast.LENGTH_LONG).show();
        }
    }

    /** Returns true when this result belongs to the shader picker. */
    public static boolean handleActivityResult(Activity activity, int requestCode,
                                               int resultCode, Intent data) {
        if (requestCode != REQUEST_CODE) return false;
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return true;
        }
        Uri uri = data.getData();
        String displayName = queryDisplayName(activity, uri);
        new Thread(() -> {
            String error = null;
            try {
                ShaderManager.importPack(activity.getApplicationContext(), uri, displayName);
            } catch (Throwable throwable) {
                error = throwable.getMessage() == null
                        ? throwable.getClass().getSimpleName() : throwable.getMessage();
            }
            final String message = error;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                Toast.makeText(activity,
                        message == null ? R.string.skynox_shader_imported : R.string.skynox_shader_import_failed,
                        Toast.LENGTH_LONG).show();
                if (message == null) {
                    Toast.makeText(activity, R.string.skynox_shader_reload_hint,
                            Toast.LENGTH_LONG).show();
                }
            });
        }, "SkyNoxShaderImport").start();
        return true;
    }

    private static String queryDisplayName(Activity activity, Uri uri) {
        try (Cursor cursor = activity.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Throwable ignored) {
        }
        return "shader.mcpack";
    }
}
