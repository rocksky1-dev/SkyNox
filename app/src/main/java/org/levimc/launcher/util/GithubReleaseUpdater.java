package org.levimc.launcher.util;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.levimc.launcher.R;
import org.levimc.launcher.ui.dialogs.CustomAlertDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class GithubReleaseUpdater {
    private static final String TAG = "GithubReleaseUpdater";
    private static final String GITHUB_LATEST_API = "https://api.github.com/repos/%s/%s/releases?per_page=1";
    private static final String APK_ASSET_KEYWORD = ".apk";
    private static final String PREF_IGNORED_VERSION = "update_ignored_version";
    private final Activity activity;
    private final String owner;
    private final String repo;
    private final OkHttpClient client = new OkHttpClient();
    private ActivityResultLauncher<Intent> permissionResultLauncher;

    public GithubReleaseUpdater(Activity activity, String owner, String repo,
                                ActivityResultLauncher<Intent> permissionResultLauncher) {
        this.activity = activity;
        this.owner = owner;
        this.repo = repo;
        this.permissionResultLauncher = permissionResultLauncher;
    }

    private static int parsePart(String part) {
        if (part == null) return 0;
        String digits = part.replaceAll("[^0-9].*$", "");
        if (digits.isEmpty()) return 0;
        try { return Integer.parseInt(digits); } catch (NumberFormatException e) { return 0; }
    }

    public static int compareVersion(String a, String b) {
        a = a == null ? "0" : (a.startsWith("v") || a.startsWith("V") ? a.substring(1) : a);
        b = b == null ? "0" : (b.startsWith("v") || b.startsWith("V") ? b.substring(1) : b);
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        int len = Math.max(x.length, y.length);
        for (int i = 0; i < len; i++) {
            int vi = i < x.length ? parsePart(x[i]) : 0;
            int vj = i < y.length ? parsePart(y[i]) : 0;
            if (vi > vj) return 1;
            if (vi < vj) return -1;
        }
        return 0;
    }

    public void checkUpdate() {
        String url = String.format(GITHUB_LATEST_API, owner, repo);
        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Request failed: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) {
                try {
                    String body = response.body().string();
                    JSONObject json = body.trim().startsWith("[")
                            ? new JSONArray(body).getJSONObject(0)
                            : new JSONObject(body);
                    String latestVersion = json.getString("tag_name");
                    String releaseTitle = json.optString("name", "").trim();
                    String releaseNotes = json.optString("body", "").trim();
                    JSONArray assets = json.getJSONArray("assets");
                    String downloadUrl = null;
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.getJSONObject(i);
                        String name = asset.getString("name");
                        if (name.endsWith(APK_ASSET_KEYWORD)) {
                            downloadUrl = asset.getString("browser_download_url");
                            break;
                        }
                    }
                    if (downloadUrl == null) {
                        Log.e(TAG, "No APK asset found in release.");
                        return;
                    }
                    String localVersion = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
                    if (compareVersion(latestVersion, localVersion) > 0) {
                        showUpdateDialog(latestVersion, releaseTitle, releaseNotes, downloadUrl);
                    } else {
                        activity.runOnUiThread(() ->
                                Toast.makeText(activity, activity.getString(R.string.already_latest_version, localVersion), Toast.LENGTH_SHORT).show());
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parse error: " + e.getMessage());
                }
            }
        });
    }

    public void checkUpdateOnLaunch() {
        String url = String.format(GITHUB_LATEST_API, owner, repo);
        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Request failed: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) {
                try {
                    String body = response.body().string();
                    JSONObject json = body.trim().startsWith("[")
                            ? new JSONArray(body).getJSONObject(0)
                            : new JSONObject(body);
                    String latestVersion = json.getString("tag_name");
                    String releaseTitle = json.optString("name", "").trim();
                    String releaseNotes = json.optString("body", "").trim();
                    JSONArray assets = json.getJSONArray("assets");
                    String downloadUrl = null;
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.getJSONObject(i);
                        String name = asset.getString("name");
                        if (name.endsWith(APK_ASSET_KEYWORD)) {
                            downloadUrl = asset.getString("browser_download_url");
                            break;
                        }
                    }
                    if (downloadUrl == null) {
                        Log.e(TAG, "No APK asset found in release.");
                        return;
                    }
                    String localVersion = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
                    SharedPreferences prefs = activity.getSharedPreferences("no_update_version", Context.MODE_PRIVATE);
                    String ignoredVersion = prefs.getString(PREF_IGNORED_VERSION, "");

                    if (compareVersion(latestVersion, localVersion) > 0
                            && !ignoredVersion.equals(latestVersion)) {
                        showUpdateDialogWithIgnore(latestVersion, releaseTitle, releaseNotes, downloadUrl);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parse error: " + e.getMessage());
                }
            }
        });
    }

    private String formatUpdateMessage(String version, String releaseTitle, String releaseNotes) {
        StringBuilder sb = new StringBuilder();
        sb.append("SkyNox Client ").append(version);
        if (releaseTitle != null && !releaseTitle.isEmpty() && !releaseTitle.equals(version)) {
            sb.append(" - ").append(releaseTitle);
        }
        sb.append("\n\nCHANGELOG & RELEASE NOTES:\n");
        if (releaseNotes != null && !releaseNotes.isEmpty()) {
            sb.append(releaseNotes);
        } else {
            sb.append(activity.getString(R.string.update_question));
        }
        return sb.toString();
    }

    private void showUpdateDialog(String version, String releaseTitle, String releaseNotes, String url) {
        activity.runOnUiThread(() -> {
            CustomAlertDialog dialog = new CustomAlertDialog(activity);
            dialog.setTitleText("NEW VERSION AVAILABLE");
            dialog.setMessage(formatUpdateMessage(version, releaseTitle, releaseNotes));
            dialog.setPositiveButton("Update Now", (d) -> downloadApk(version, url));
            dialog.setNegativeButton("Not Now", null);
            dialog.show();
        });
    }

    private void showUpdateDialogWithIgnore(String version, String releaseTitle, String releaseNotes, String url) {
        activity.runOnUiThread(() -> {
            CustomAlertDialog dialog = new CustomAlertDialog(activity);
            dialog.setTitleText("NEW VERSION AVAILABLE");
            dialog.setMessage(formatUpdateMessage(version, releaseTitle, releaseNotes));
            dialog.setPositiveButton("Update Now", (d) -> downloadApk(version, url));
            dialog.setNegativeButton("Not Now", null);
            dialog.setNeutralButton(activity.getString(R.string.ignore_this_version), (d) -> ignoreThisVersion(version));
            dialog.show();
        });
    }

    private void ignoreThisVersion(String version) {
        SharedPreferences prefs = activity.getSharedPreferences("no_update_version", Context.MODE_PRIVATE);
        prefs.edit().putString(PREF_IGNORED_VERSION, version).apply();
        activity.runOnUiThread(() -> Toast.makeText(activity, activity.getString(R.string.version_ignored), Toast.LENGTH_SHORT).show());
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
        return String.format(Locale.US, "%.2f MB", kb / 1024.0);
    }

    private static String formatSpeed(double bytesPerSec) {
        if (bytesPerSec <= 0) return "0 KB/s";
        double kb = bytesPerSec / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB/s", kb);
        return String.format(Locale.US, "%.2f MB/s", kb / 1024.0);
    }

    private void downloadApk(String version, String url) {
        final Dialog progressDialog = new Dialog(activity);
        final ProgressBar[] barHolder = new ProgressBar[1];
        final TextView[] percentView = new TextView[1];
        final TextView[] speedView = new TextView[1];
        final TextView[] sizeView = new TextView[1];

        activity.runOnUiThread(() -> {
            progressDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            progressDialog.setCancelable(false);
            if (progressDialog.getWindow() != null) {
                progressDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(20), dp(18), dp(20), dp(18));
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.rgb(22, 14, 48), Color.rgb(11, 18, 46)}
            );
            bg.setCornerRadius(dp(16));
            bg.setStroke(dp(1), Color.argb(170, 168, 85, 247));
            card.setBackground(bg);

            TextView title = new TextView(activity);
            title.setText("Updating SkyNox Client " + version);
            title.setTextColor(Color.rgb(196, 181, 253));
            title.setTextSize(16f);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            card.addView(title);

            TextView sub = new TextView(activity);
            sub.setText("Downloading update package...");
            sub.setTextColor(Color.rgb(184, 178, 216));
            sub.setTextSize(12f);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = dp(4);
            card.addView(sub, subLp);

            ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress(0);
            bar.setProgressTintList(ColorStateList.valueOf(Color.rgb(139, 92, 246)));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(Color.rgb(46, 35, 89)));
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    dp(320), dp(10));
            barLp.topMargin = dp(14);
            card.addView(bar, barLp);
            barHolder[0] = bar;

            LinearLayout statsRow = new LinearLayout(activity);
            statsRow.setOrientation(LinearLayout.HORIZONTAL);
            statsRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = dp(10);

            TextView pct = new TextView(activity);
            pct.setText("0%");
            pct.setTextColor(Color.WHITE);
            pct.setTextSize(13f);
            pct.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            statsRow.addView(pct);
            percentView[0] = pct;

            TextView size = new TextView(activity);
            size.setText("0 MB / -- MB");
            size.setTextColor(Color.rgb(203, 213, 225));
            size.setTextSize(12f);
            size.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams sizeLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            statsRow.addView(size, sizeLp);
            sizeView[0] = size;

            TextView spd = new TextView(activity);
            spd.setText("0 KB/s");
            spd.setTextColor(Color.rgb(56, 189, 248));
            spd.setTextSize(12f);
            spd.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            statsRow.addView(spd);
            speedView[0] = spd;

            card.addView(statsRow, rowLp);
            progressDialog.setContentView(card);
            progressDialog.show();
        });

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                activity.runOnUiThread(() -> {
                    try { progressDialog.dismiss(); } catch (Exception ignored) {}
                    Toast.makeText(activity, activity.getString(R.string.update_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) {
                InputStream is = null;
                FileOutputStream fos = null;
                try {
                    if (!response.isSuccessful() || response.body() == null) {
                        throw new IOException("HTTP " + response.code());
                    }
                    byte[] buf = new byte[16384];
                    int len;
                    long downloaded = 0;
                    long total = response.body().contentLength();
                    is = response.body().byteStream();
                    File apkFile = new File(activity.getExternalCacheDir(), "update_apk.apk");
                    fos = new FileOutputStream(apkFile);

                    long lastUiTime = SystemClock.elapsedRealtime();
                    long lastBytes = 0;
                    double speedBps = 0;

                    while ((len = is.read(buf)) > 0) {
                        fos.write(buf, 0, len);
                        downloaded += len;

                        long now = SystemClock.elapsedRealtime();
                        long dt = now - lastUiTime;
                        if (dt >= 250) {
                            speedBps = ((downloaded - lastBytes) * 1000.0) / Math.max(1L, dt);
                            lastUiTime = now;
                            lastBytes = downloaded;
                            final int percent = total > 0 ? (int) Math.min(100, (downloaded * 100L / total)) : 0;
                            final String sizeStr = total > 0
                                    ? formatBytes(downloaded) + " / " + formatBytes(total)
                                    : formatBytes(downloaded);
                            final String speedStr = formatSpeed(speedBps);
                            activity.runOnUiThread(() -> {
                                if (barHolder[0] != null) barHolder[0].setProgress(percent);
                                if (percentView[0] != null) percentView[0].setText(percent + "%");
                                if (sizeView[0] != null) sizeView[0].setText(sizeStr);
                                if (speedView[0] != null) speedView[0].setText(speedStr);
                            });
                        }
                    }
                    fos.flush();
                    activity.runOnUiThread(() -> {
                        if (barHolder[0] != null) barHolder[0].setProgress(100);
                        if (percentView[0] != null) percentView[0].setText("100%");
                        try { progressDialog.dismiss(); } catch (Exception ignored) {}
                    });
                    installApk(apkFile);
                } catch (Exception e) {
                    activity.runOnUiThread(() -> {
                        try { progressDialog.dismiss(); } catch (Exception ignored) {}
                        Toast.makeText(activity, activity.getString(R.string.update_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                    });
                } finally {
                    try { if (is != null) is.close(); } catch (Exception ignored) {}
                    try { if (fos != null) fos.close(); } catch (Exception ignored) {}
                }
            }
        });
    }

    private void installApk(File apkFile) {
        PermissionsHandler handler = PermissionsHandler.getInstance();
        handler.setActivity(activity, permissionResultLauncher);
        handler.requestPermission(PermissionsHandler.PermissionType.UNKNOWN_SOURCES,
                new PermissionsHandler.PermissionResultCallback() {
                    @Override
                    public void onPermissionGranted(PermissionsHandler.PermissionType type) {
                        activity.runOnUiThread(() -> {
                            try {
                                Intent intent = new Intent(Intent.ACTION_VIEW);
                                Uri apkUri;
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    apkUri = FileProvider.getUriForFile(
                                            activity,
                                            activity.getPackageName() + ".fileprovider",
                                            apkFile
                                    );
                                    intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                                } else {
                                    apkUri = Uri.fromFile(apkFile);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                }
                                intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
                                activity.startActivity(intent);
                            } catch (Exception e) {
                                Toast.makeText(activity, activity.getString(R.string.install_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                            }
                        });
                    }

                    @Override
                    public void onPermissionDenied(PermissionsHandler.PermissionType type, boolean permanentlyDenied) {
                        activity.runOnUiThread(() ->
                                Toast.makeText(activity, activity.getString(R.string.unknown_sources_permission_message), Toast.LENGTH_LONG).show()
                        );
                    }
                }
        );
    }
}