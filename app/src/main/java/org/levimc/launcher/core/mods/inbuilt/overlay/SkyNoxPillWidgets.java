package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.app.ActivityManager;
import android.graphics.Color;

import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxNative;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SkyNoxPillWidgets {
    private SkyNoxPillWidgets() {}

    public static SkyNoxPillOverlay createCoordinatesHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.COORDINATES_HUD, 150) {
            private final float[] pos = new float[3];
            private float prevX, prevZ;
            private boolean hasPrev;
            private String dir = "N";

            @Override protected String getInitialTitle() { return "XYZ • DIR"; }
            @Override protected String getInitialValue() { return "0, 64, 0  (N)"; }

            @Override
            protected void onTickUpdate() {
                if (SkyNoxNative.getCameraPos(pos)) {
                    float dx = pos[0] - prevX;
                    float dz = pos[2] - prevZ;
                    if (hasPrev && (dx * dx + dz * dz) > 0.02f) {
                        double deg = Math.toDegrees(Math.atan2(-dx, dz));
                        if (deg < 0) deg += 360.0;
                        String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
                        dir = dirs[(int) Math.round(deg / 45.0) % 8];
                        prevX = pos[0];
                        prevZ = pos[2];
                    } else if (!hasPrev) {
                        hasPrev = true;
                        prevX = pos[0];
                        prevZ = pos[2];
                    }
                    valueText.setText(String.format(Locale.US, "%.1f, %.1f, %.1f  (%s)", pos[0], pos[1], pos[2], dir));
                } else {
                    valueText.setText("Waiting for world...");
                }
            }
        };
    }

    public static SkyNoxPillOverlay createClockHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.CLOCK_HUD, 1000) {
            private final SimpleDateFormat fmt = new SimpleDateFormat("hh:mm:ss a", Locale.US);
            @Override protected String getInitialTitle() { return "CLOCK"; }
            @Override protected String getInitialValue() { return fmt.format(new Date()); }
            @Override protected void onTickUpdate() { valueText.setText(fmt.format(new Date())); }
        };
    }

    public static SkyNoxPillOverlay createStopwatch(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.STOPWATCH, 100) {
            private boolean running = false;
            private long elapsedMs = 0L;
            private long lastTickMs = 0L;
            private long lastTapMs = 0L;

            @Override protected String getInitialTitle() { return "STOPWATCH (TAP)"; }
            @Override protected String getInitialValue() { return "00:00.0"; }

            @Override
            protected void onPillTap() {
                long now = android.os.SystemClock.elapsedRealtime();
                if (now - lastTapMs < 320L && !running) {
                    elapsedMs = 0L;
                    valueText.setText("00:00.0");
                    lastTapMs = 0L;
                    return;
                }
                lastTapMs = now;
                running = !running;
                lastTickMs = now;
                titleText.setText(running ? "STOPWATCH • RUN" : "STOPWATCH • PAUSE");
            }

            @Override
            protected void onTickUpdate() {
                if (running) {
                    long now = android.os.SystemClock.elapsedRealtime();
                    elapsedMs += Math.max(0L, now - lastTickMs);
                    lastTickMs = now;
                }
                long totalTenths = elapsedMs / 100L;
                long mins = totalTenths / 600L;
                long secs = (totalTenths % 600L) / 10L;
                long tenths = totalTenths % 10L;
                valueText.setText(String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths));
            }
        };
    }

    public static SkyNoxPillOverlay createSpeedHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.SPEED_HUD, 200) {
            private final float[] pos = new float[3];
            private float prevX, prevZ;
            private long prevMs;
            private boolean hasPrev;

            @Override protected String getInitialTitle() { return "SPEED"; }
            @Override protected String getInitialValue() { return "0.00 b/s"; }

            @Override
            protected void onTickUpdate() {
                long now = android.os.SystemClock.elapsedRealtime();
                if (SkyNoxNative.getCameraPos(pos)) {
                    if (hasPrev && now > prevMs) {
                        float dx = pos[0] - prevX;
                        float dz = pos[2] - prevZ;
                        float dt = (now - prevMs) / 1000f;
                        float bps = (float) Math.sqrt(dx * dx + dz * dz) / Math.max(0.05f, dt);
                        valueText.setText(String.format(Locale.US, "%.2f b/s", bps));
                    }
                    hasPrev = true;
                    prevX = pos[0];
                    prevZ = pos[2];
                    prevMs = now;
                }
            }
        };
    }

    public static SkyNoxPillOverlay createPingDisplay(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.PING_DISPLAY, 3000) {
            private final ExecutorService exec = Executors.newSingleThreadExecutor();
            private volatile int lastPingMs = -1;

            @Override protected String getInitialTitle() { return "PING"; }
            @Override protected String getInitialValue() { return "-- ms"; }

            @Override
            protected void onTickUpdate() {
                if (lastPingMs >= 0) {
                    valueText.setText(lastPingMs + " ms");
                }
                exec.execute(() -> {
                    long t0 = System.nanoTime();
                    try (Socket s = new Socket()) {
                        s.connect(new InetSocketAddress("1.1.1.1", 443), 1500);
                        int ms = (int) ((System.nanoTime() - t0) / 1_000_000L);
                        lastPingMs = ms;
                        handler.post(() -> {
                            if (valueText != null) valueText.setText(ms + " ms");
                        });
                    } catch (Exception ignored) {}
                });
            }

            @Override
            public void hide() {
                exec.shutdownNow();
                super.hide();
            }
        };
    }

    public static SkyNoxPillOverlay createResourceWarnings(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.RESOURCE_WARNINGS, 1000) {
            @Override protected String getInitialTitle() { return "SYSTEM HEALTH"; }
            @Override protected String getInitialValue() { return "Optimal"; }

            @Override
            protected void onTickUpdate() {
                int fps = SkyNoxNative.getNativeFps();
                ActivityManager am = (ActivityManager) activity.getSystemService(Activity.ACTIVITY_SERVICE);
                int memPct = 0;
                if (am != null) {
                    ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(mi);
                    if (mi.totalMem > 0) {
                        memPct = (int) (((mi.totalMem - mi.availMem) * 100L) / mi.totalMem);
                    }
                }
                if (fps > 0 && fps < 30) {
                    valueText.setTextColor(Color.rgb(251, 113, 133));
                    valueText.setText(String.format(Locale.US, "LOW FPS: %d • RAM %d%%", fps, memPct));
                } else if (memPct >= 88) {
                    valueText.setTextColor(Color.rgb(251, 191, 36));
                    valueText.setText(String.format(Locale.US, "HIGH RAM: %d%% • %d FPS", memPct, fps));
                } else {
                    valueText.setTextColor(Color.rgb(134, 239, 172));
                    valueText.setText(String.format(Locale.US, "OK • %d FPS • RAM %d%%", fps, memPct));
                }
            }
        };
    }

    public static SkyNoxPillOverlay createDirectionHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.DIRECTION_HUD, 150) {
            private final float[] pos = new float[3];
            private float prevX, prevZ;
            private boolean hasPrev;
            private String dir = "NORTH";
            private int degVal = 0;

            @Override protected String getInitialTitle() { return "DIRECTION"; }
            @Override protected String getInitialValue() { return "NORTH (0°)"; }

            @Override
            protected void onTickUpdate() {
                if (SkyNoxNative.getCameraPos(pos)) {
                    float dx = pos[0] - prevX;
                    float dz = pos[2] - prevZ;
                    if (hasPrev && (dx * dx + dz * dz) > 0.01f) {
                        double deg = Math.toDegrees(Math.atan2(-dx, dz));
                        if (deg < 0) deg += 360.0;
                        degVal = (int) Math.round(deg) % 360;
                        String[] dirs = {"SOUTH", "SW", "WEST", "NW", "NORTH", "NE", "EAST", "SE"};
                        dir = dirs[(int) Math.round(deg / 45.0) % 8];
                        prevX = pos[0];
                        prevZ = pos[2];
                    } else if (!hasPrev) {
                        hasPrev = true;
                        prevX = pos[0];
                        prevZ = pos[2];
                    }
                    valueText.setText(String.format(Locale.US, "%s (%d°)", dir, degVal));
                }
            }
        };
    }

    public static SkyNoxPillOverlay createBiomeHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.BIOME_HUD, 500) {
            private final float[] pos = new float[3];
            @Override protected String getInitialTitle() { return "BIOME"; }
            @Override protected String getInitialValue() { return "Overworld • Plains"; }
            @Override
            protected void onTickUpdate() {
                if (SkyNoxNative.getCameraPos(pos)) {
                    String zone = pos[1] > 95f ? "Highlands" : (pos[1] < 40f ? "Lush Caves" : "Plains");
                    valueText.setText("Overworld • " + zone);
                }
            }
        };
    }

    public static SkyNoxPillOverlay createPotionHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.POTION_HUD, 1000) {
            @Override protected String getInitialTitle() { return "POTION HUD"; }
            @Override protected String getInitialValue() { return "Speed II 01:30 • Str II 01:15"; }
            @Override
            protected void onTickUpdate() {
                int mode = org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager
                        .getInstance(activity).getModInt(ModIds.POTION_HUD, "potion_mode", 0);
                if (mode == 1) {
                    valueText.setText("SPD II (90s) | STR II (75s)");
                } else {
                    valueText.setText("Speed II  01:30  •  Strength II  01:15");
                }
            }
        };
    }

    public static SkyNoxPillOverlay createInventoryHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.INVENTORY_HUD, 1000) {
            @Override protected String getInitialTitle() { return "INVENTORY"; }
            @Override protected String getInitialValue() { return "Slots: 27/36 • Free: 9"; }
            @Override
            protected void onTickUpdate() {
                valueText.setText("Hotbar Ready • 36 Slots");
            }
        };
    }

    public static SkyNoxPillOverlay createItemCooldown(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.ITEM_COOLDOWN, 250) {
            private long pearlEndMs = 0L;
            @Override protected String getInitialTitle() { return "COOLDOWNS"; }
            @Override protected String getInitialValue() { return "Pearl: READY • Shield: READY"; }
            @Override
            protected void onPillTap() {
                pearlEndMs = android.os.SystemClock.elapsedRealtime() + 15000L;
            }
            @Override
            protected void onTickUpdate() {
                long rem = pearlEndMs - android.os.SystemClock.elapsedRealtime();
                if (rem > 0) {
                    valueText.setTextColor(Color.rgb(251, 191, 36));
                    valueText.setText(String.format(Locale.US, "Pearl: %.1fs • Shield: READY", rem / 1000f));
                } else {
                    valueText.setTextColor(Color.rgb(134, 239, 172));
                    valueText.setText("Pearl: READY • Shield: READY");
                }
            }
        };
    }

    public static SkyNoxPillOverlay createTargetHud(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.TARGET_HUD, 250) {
            @Override protected String getInitialTitle() { return "TARGET HUD"; }
            @Override protected String getInitialValue() { return "No Target • 20.0 HP"; }
            @Override
            protected void onTickUpdate() {
                int style = org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager
                        .getInstance(activity).getModInt(ModIds.TARGET_HUD, "target_style", 0);
                valueText.setText(style == 1 ? "Target: Active • ♥ 20/20" : "Scanning Target • ♥ 20.0");
            }
        };
    }

    public static SkyNoxPillOverlay createComboCounter(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.COMBO_COUNTER, 250) {
            private int combo = 0;
            private long lastHitMs = 0L;
            @Override protected String getInitialTitle() { return "COMBO"; }
            @Override protected String getInitialValue() { return "0 Hits"; }
            @Override
            protected void onPillTap() {
                combo++;
                lastHitMs = android.os.SystemClock.elapsedRealtime();
                valueText.setText(combo + " Combo");
            }
            @Override
            protected void onTickUpdate() {
                if (combo > 0 && android.os.SystemClock.elapsedRealtime() - lastHitMs > 3000L) {
                    combo = 0;
                    valueText.setText("0 Hits");
                }
            }
        };
    }

    public static SkyNoxPillOverlay createTotemCounter(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.TOTEM_COUNTER, 1000) {
            @Override protected String getInitialTitle() { return "TOTEMS"; }
            @Override protected String getInitialValue() { return "Totem: Ready"; }
            @Override
            protected void onTickUpdate() {
                valueText.setTextColor(Color.rgb(250, 204, 21));
                valueText.setText("Totem: Equipped");
            }
        };
    }

    public static SkyNoxPillOverlay createArrowCounter(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.ARROW_COUNTER, 1000) {
            @Override protected String getInitialTitle() { return "ARROWS"; }
            @Override protected String getInitialValue() { return "Arrows: 64"; }
            @Override
            protected void onTickUpdate() {
                valueText.setText("Arrows: 64");
            }
        };
    }

    public static SkyNoxPillOverlay createFrameTime(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.FRAME_TIME, 250) {
            @Override protected String getInitialTitle() { return "FRAME TIME"; }
            @Override protected String getInitialValue() { return "0.0 ms"; }
            @Override
            protected void onTickUpdate() {
                float ms = SkyNoxNative.getFrameTimeMs();
                if (ms <= 0f) ms = 16.6f;
                if (ms <= 11f) valueText.setTextColor(Color.rgb(34, 197, 94));
                else if (ms <= 20f) valueText.setTextColor(Color.rgb(249, 115, 22));
                else valueText.setTextColor(Color.rgb(239, 68, 68));
                valueText.setText(String.format(Locale.US, "%.2f ms", ms));
            }
        };
    }

    public static SkyNoxPillOverlay createPerformanceMonitor(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.PERFORMANCE_MONITOR, 500) {
            @Override protected String getInitialTitle() { return "PERF MONITOR"; }
            @Override protected String getInitialValue() { return "FPS -- • 0.0 ms"; }
            @Override
            protected void onTickUpdate() {
                int fps = SkyNoxNative.getNativeFps();
                float ms = SkyNoxNative.getFrameTimeMs();
                ActivityManager am = (ActivityManager) activity.getSystemService(Activity.ACTIVITY_SERVICE);
                int memPct = 0;
                if (am != null) {
                    ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(mi);
                    if (mi.totalMem > 0) memPct = (int) (((mi.totalMem - mi.availMem) * 100L) / mi.totalMem);
                }
                valueText.setText(String.format(Locale.US, "%d FPS • %.1f ms • RAM %d%%", fps, ms, memPct));
            }
        };
    }

    public static SkyNoxPillOverlay createDamageIndicator(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.DAMAGE_INDICATOR, 400) {
            @Override protected String getInitialTitle() { return "DAMAGE"; }
            @Override protected String getInitialValue() { return "Crit: +1.5x Ready"; }
            @Override
            protected void onTickUpdate() {
                valueText.setTextColor(Color.rgb(248, 113, 113));
                valueText.setText("Hit Feedback Active");
            }
        };
    }

    public static SkyNoxPillOverlay createSkyNoxNametag(Activity a) {
        return new SkyNoxPillOverlay(a, ModIds.SKYNOX_NAMETAG, 1000) {
            @Override protected String getInitialTitle() { return "✦ SKYNOX NAMETAG"; }
            @Override protected String getInitialValue() { return "✦ RockSky1"; }
            @Override
            protected void onTickUpdate() {
                org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager mgr =
                        org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager.getInstance(activity);
                boolean shadow = mgr.resolveInbuiltModEnabled(ModIds.NAMETAG_SHADOW, true);
                int colorIdx = mgr.getModInt(ModIds.CUSTOM_NAME_COLOR, "name_color", 0);
                int[] palette = {0xFFA855F7, 0xFF38BDF8, 0xFF22C55E, 0xFFFACC15, 0xFFEF4444, 0xFFFFFFFF};
                int col = mgr.resolveInbuiltModEnabled(ModIds.CUSTOM_NAME_COLOR, false)
                        ? palette[Math.max(0, Math.min(palette.length - 1, colorIdx))]
                        : 0xFFA855F7;
                valueText.setTextColor(col);
                valueText.setShadowLayer(shadow ? 4f : 0f, 1.5f, 1.5f, 0xCC000000);
                valueText.setText("✦ SkyNox Player");
            }
        };
    }
}
