package org.levimc.launcher.core.minecraft;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Per-launch timing recorder. It separates cold and warm starts and appends the real
 * stage durations to {@code filesDir/launch_metrics.log}. The loading screen reads the
 * summary only after the preparer finishes; nothing here fabricates progress.
 */
public final class LaunchMetrics {
    private static final String TAG = "SkyNoxLaunchMetrics";
    private static final String PREFS = "skynox_launch_metrics";
    private static final String KEY_COUNT = "launch_count";
    private static final String METRICS_FILE = "launch_metrics.log";
    private static final long MAX_LOG_BYTES = 512 * 1024;

    private static final Object LOCK = new Object();
    private static final LinkedHashMap<String, Long> stages = new LinkedHashMap<>();
    private static String sessionId = "";
    private static long startedElapsedMs;
    private static long stageStartedElapsedMs;
    private static long totalMs;
    private static int successfulLaunchesBefore;
    private static boolean coldStart;
    private static boolean finished;

    private LaunchMetrics() {
    }

    public static void begin(Context context, LaunchTrace trace) {
        synchronized (LOCK) {
            String requestedSession = trace == null ? "" : trace.getSessionId();
            if (!finished && !sessionId.isEmpty() && requestedSession.equals(sessionId)) {
                return;
            }
            sessionId = trace == null ? "unknown" : trace.getSessionId();
            long now = SystemClock.elapsedRealtime();
            long traceStart = trace == null ? 0L : trace.getStartedElapsedMs();
            startedElapsedMs = traceStart > 0L && traceStart <= now ? traceStart : now;
            stageStartedElapsedMs = now;
            totalMs = 0L;
            finished = false;
            stages.clear();
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            successfulLaunchesBefore = prefs.getInt(KEY_COUNT, 0);
            coldStart = successfulLaunchesBefore == 0;
            Log.i(TAG, "Launch " + sessionId + " (" + (coldStart ? "cold" : "warm") + ") started");
        }
    }

    /** Records the duration of the previous stage (or the start). */
    public static void stage(String name) {
        synchronized (LOCK) {
            if (finished || name == null || name.isEmpty()) return;
            long now = SystemClock.elapsedRealtime();
            stages.put(name, Math.max(0L, now - stageStartedElapsedMs));
            stageStartedElapsedMs = now;
        }
    }

    public static void finish(Context context) {
        synchronized (LOCK) {
            if (finished) return;
            finished = true;
            totalMs = Math.max(0L, SystemClock.elapsedRealtime() - startedElapsedMs);
            writeRecord(context, "ok", "");
            context.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putInt(KEY_COUNT, successfulLaunchesBefore + 1).apply();
            Log.i(TAG, "Launch " + sessionId + " ready in " + totalMs + "ms ("
                    + (coldStart ? "cold" : "warm") + ") " + formatStages());
        }
    }

    public static void fail(Context context, Throwable error) {
        synchronized (LOCK) {
            if (finished) return;
            finished = true;
            totalMs = Math.max(0L, SystemClock.elapsedRealtime() - startedElapsedMs);
            String message = error == null ? "unknown" : (error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage());
            writeRecord(context, "failed", message);
            Log.w(TAG, "Launch " + sessionId + " failed after " + totalMs + "ms: " + message);
        }
    }

    public static boolean isColdStart() {
        synchronized (LOCK) {
            return coldStart;
        }
    }

    public static long totalMs() {
        synchronized (LOCK) {
            return finished ? totalMs : Math.max(0L, SystemClock.elapsedRealtime() - startedElapsedMs);
        }
    }

    public static String summary() {
        synchronized (LOCK) {
            long elapsed = finished ? totalMs : Math.max(0L, SystemClock.elapsedRealtime() - startedElapsedMs);
            return String.format(Locale.US, "Ready in %.1fs (%s start)",
                    elapsed / 1000f, coldStart ? "cold" : "warm");
        }
    }

    public static String formatStages() {
        synchronized (LOCK) {
            if (stages.isEmpty()) return "";
            StringBuilder out = new StringBuilder();
            for (Map.Entry<String, Long> entry : stages.entrySet()) {
                if (out.length() > 0) out.append(", ");
                out.append(entry.getKey()).append('=').append(entry.getValue()).append("ms");
            }
            return out.toString();
        }
    }

    private static void writeRecord(Context context, String result, String detail) {
        try {
            File file = new File(context.getApplicationContext().getFilesDir(), METRICS_FILE);
            if (file.isFile() && file.length() > MAX_LOG_BYTES) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
            String line = String.format(Locale.US, "%d %s %s %dms stages[%s]%s%n",
                    System.currentTimeMillis(), sessionId, result, totalMs, formatStages(),
                    detail.isEmpty() ? "" : " error=" + detail.replace('\n', ' '));
            try (FileWriter writer = new FileWriter(file, true)) {
                writer.write(line);
            }
        } catch (IOException error) {
            Log.w(TAG, "Unable to write launch metrics", error);
        }
    }
}
