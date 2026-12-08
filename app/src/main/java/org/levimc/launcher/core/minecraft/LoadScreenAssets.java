package org.levimc.launcher.core.minecraft;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.widget.ImageView;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Loads the user-supplied loading-screen background.
 *
 * <p>The reference image {@code loadscreen.png} is intentionally never loaded or shown;
 * it is a design reference only. The runtime background is {@code load_background.png}
 * (or .jpg/.jpeg/.webp) and is read from the APK assets first, then from the app's
 * external files directory.</p>
 */
public final class LoadScreenAssets {
    private static final String TAG = "SkyNoxLoadScreen";
    private static final String[] ASSET_NAMES = {
            "load_background.png",
            "load_background.jpg",
            "load_background.jpeg",
            "load_background.webp",
            "images/load_background.png",
            "loading/load_background.png"
    };

    private LoadScreenAssets() {
    }

    public static void applyBackground(ImageView imageView) {
        if (imageView == null) return;
        Context context = imageView.getContext();
        int targetWidth = Math.max(1, context.getResources().getDisplayMetrics().widthPixels);
        int targetHeight = Math.max(1, context.getResources().getDisplayMetrics().heightPixels);
        Bitmap bitmap = load(context, targetWidth, targetHeight);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Log.i(TAG, "Loaded " + bitmap.getWidth() + "x" + bitmap.getHeight() + " loading background");
        } else {
            imageView.setImageDrawable(null);
            Log.w(TAG, "load_background.png not found; keeping the dark fallback gradient");
        }
    }

    private static Bitmap load(Context context, int targetWidth, int targetHeight) {
        AssetManager assets = context.getAssets();
        String discovered = findAsset(assets);
        if (discovered != null) {
            Bitmap bitmap = decodeAsset(assets, discovered, targetWidth, targetHeight);
            if (bitmap != null) return bitmap;
        }
        for (String name : ASSET_NAMES) {
            Bitmap bitmap = decodeAsset(assets, name, targetWidth, targetHeight);
            if (bitmap != null) return bitmap;
        }

        File external = context.getExternalFilesDir(null);
        File internal = context.getFilesDir();
        File discoveredFile = findFile(external);
        if (discoveredFile == null) discoveredFile = findFile(internal);
        if (discoveredFile != null) {
            Bitmap bitmap = decodeFile(discoveredFile, targetWidth, targetHeight);
            if (bitmap != null) return bitmap;
        }
        for (String name : ASSET_NAMES) {
            Bitmap bitmap = external == null ? null
                    : decodeFile(new File(external, name), targetWidth, targetHeight);
            if (bitmap == null) {
                bitmap = decodeFile(new File(internal, name), targetWidth, targetHeight);
            }
            if (bitmap != null) return bitmap;
        }
        return null;
    }

    private static String findAsset(AssetManager assets) {
        try {
            String[] names = assets.list("");
            if (names == null) return null;
            for (String name : names) {
                if (isBackgroundName(name) && isImageName(name)) return name;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static File findFile(File directory) {
        if (directory == null) return null;
        File[] files = directory.listFiles();
        if (files == null) return null;
        for (File file : files) {
            if (file.isFile() && isBackgroundName(file.getName()) && isImageName(file.getName())) {
                return file;
            }
        }
        return null;
    }

    private static boolean isBackgroundName(String name) {
        String normalized = name == null ? "" : name.toLowerCase(java.util.Locale.US)
                .replace(" ", "").replace("_", "").replace("-", "");
        return normalized.startsWith("loadbackground.");
    }

    private static boolean isImageName(String name) {
        String lower = name == null ? "" : name.toLowerCase(java.util.Locale.US);
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".webp");
    }

    private static Bitmap decodeAsset(AssetManager assets, String name,
                                      int targetWidth, int targetHeight) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream input = assets.open(name)) {
                BitmapFactory.decodeStream(input, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight,
                    targetWidth, targetHeight);
            try (InputStream input = assets.open(name)) {
                return BitmapFactory.decodeStream(input, null, options);
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Bitmap decodeFile(File file, int targetWidth, int targetHeight) {
        if (file == null || !file.isFile()) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream input = new FileInputStream(file)) {
                BitmapFactory.decodeStream(input, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight,
                    targetWidth, targetHeight);
            try (InputStream input = new FileInputStream(file)) {
                return BitmapFactory.decodeStream(input, null, options);
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static int sampleSize(int width, int height, int targetWidth, int targetHeight) {
        int sample = 1;
        while ((width / (sample * 2)) >= targetWidth
                && (height / (sample * 2)) >= targetHeight) {
            sample *= 2;
        }
        return Math.max(1, sample);
    }
}
