package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxNative;

import java.util.Locale;

public class DeviceStatsOverlay {
    private static final int UPDATE_INTERVAL = 1000;
    private static final float DRAG_THRESHOLD = 10f;

    private final Activity activity;
    private final WindowManager windowManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private View overlayView;
    private TextView statsText;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean runtimeActive = true;
    private boolean updatesRunning = false;
    private Runnable pendingShowRunnable;
    private float initialX, initialY, initialTouchX, initialTouchY;
    private boolean isDragging = false;
    private boolean isLocked = false;

    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (!updatesRunning || !isShowing) {
                updatesRunning = false;
                return;
            }
            updateDisplay();
            handler.postDelayed(this, UPDATE_INTERVAL);
        }
    };

    public DeviceStatsOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    public void show(int startX, int startY) {
        if (isShowing) return;
        if (pendingShowRunnable != null) handler.removeCallbacks(pendingShowRunnable);
        pendingShowRunnable = () -> showInternal(startX, startY);
        handler.postDelayed(pendingShowRunnable, 350);
    }

    private void showInternal(int startX, int startY) {
        pendingShowRunnable = null;
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            overlayView = LayoutInflater.from(activity).inflate(R.layout.overlay_stats_display, null);
            statsText = overlayView.findViewById(R.id.stats_text);
            statsText.setTextColor(Color.rgb(186, 230, 253));
            wmParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
            );
            wmParams.gravity = Gravity.TOP | Gravity.START;
            wmParams.x = startX;
            wmParams.y = startY;
            wmParams.token = activity.getWindow().getDecorView().getWindowToken();
            overlayView.setOnTouchListener(this::handleTouch);
            overlayView.setVisibility(View.GONE);
            windowManager.addView(overlayView, wmParams);
            isShowing = true;
            syncUpdates();
            applyOpacity();
            updateLockState();
            applySize();
            updatePosition(wmParams.x, wmParams.y);
            InbuiltOverlayManager mgr = InbuiltOverlayManager.getInstance();
            if (mgr != null) mgr.refreshRuntimeVisibility();
        } catch (Exception e) {
            showFallback(startX, startY);
        }
    }

    private void showFallback(int startX, int startY) {
        if (isShowing) return;
        ViewGroup parent = activity.findViewById(android.R.id.content);
        if (parent == null) return;
        overlayView = LayoutInflater.from(activity).inflate(R.layout.overlay_stats_display, null);
        statsText = overlayView.findViewById(R.id.stats_text);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.leftMargin = Math.max(0, startX);
        params.topMargin = Math.max(0, startY);
        overlayView.setOnTouchListener(this::handleTouchFallback);
        overlayView.setVisibility(View.GONE);
        parent.addView(overlayView, params);
        isShowing = true;
        wmParams = null;
        syncUpdates();
        applyOpacity();
        updateLockState();
        applySize();
        InbuiltOverlayManager mgr = InbuiltOverlayManager.getInstance();
        if (mgr != null) mgr.refreshRuntimeVisibility();
    }

    private void updateDisplay() {
        if (statsText == null) return;
        int batteryPct = 0;
        float tempC = 0f;
        try {
            Intent bat = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bat != null) {
                int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) batteryPct = Math.round((level * 100f) / scale);
                int temp = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
                if (temp > 0) tempC = temp / 10f;
            }
        } catch (Throwable ignored) {}

        float frameMs = SkyNoxNative.getFrameTimeMs();
        if (frameMs > 0.1f) {
            statsText.setText(String.format(Locale.US, "%d%% · %.1f°C · %.1fms", batteryPct, tempC, frameMs));
        } else {
            statsText.setText(String.format(Locale.US, "%d%% · %.1f°C", batteryPct, tempC));
        }
    }

    private boolean handleTouch(View v, MotionEvent event) {
        if (isLocked) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                initialX = wmParams.x;
                initialY = wmParams.y;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                isDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - initialTouchX;
                float dy = event.getRawY() - initialTouchY;
                if (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD) isDragging = true;
                if (isDragging) updatePosition((int) (initialX + dx), (int) (initialY + dy));
                return true;
            case MotionEvent.ACTION_UP:
                if (isDragging) InbuiltModManager.getInstance(activity).setOverlayPosition(ModIds.DEVICE_STATS, wmParams.x, wmParams.y);
                return true;
        }
        return false;
    }

    private boolean handleTouchFallback(View v, MotionEvent event) {
        if (isLocked) return false;
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) overlayView.getLayoutParams();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                initialX = params.leftMargin;
                initialY = params.topMargin;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                isDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - initialTouchX;
                float dy = event.getRawY() - initialTouchY;
                if (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD) isDragging = true;
                if (isDragging) {
                    params.leftMargin = Math.max(0, (int) (initialX + dx));
                    params.topMargin = Math.max(0, (int) (initialY + dy));
                    overlayView.setLayoutParams(params);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (isDragging) InbuiltModManager.getInstance(activity).setOverlayPosition(ModIds.DEVICE_STATS, params.leftMargin, params.topMargin);
                return true;
        }
        return false;
    }

    public void updatePosition(int x, int y) {
        if (wmParams != null && windowManager != null && overlayView != null && isShowing) {
            OverlayBounds.Position pos = OverlayBounds.clampPosition(activity, overlayView, x, y);
            wmParams.x = pos.x;
            wmParams.y = pos.y;
            try { windowManager.updateViewLayout(overlayView, wmParams); } catch (Exception ignored) {}
        }
    }

    public void applyOpacity() {
        if (overlayView == null) return;
        int opacity = InbuiltModManager.getInstance(activity).getOverlayOpacity(ModIds.DEVICE_STATS);
        overlayView.setAlpha(opacity / 100f);
    }

    public void applySize() {
        if (statsText == null) return;
        int sizeDp = InbuiltModManager.getInstance(activity).getOverlayButtonSize(ModIds.DEVICE_STATS);
        float textSize = Math.max(10f, Math.min(24f, sizeDp * 0.25f));
        statsText.setTextSize(textSize);
    }

    public void updateLockState() {
        isLocked = InbuiltModManager.getInstance(activity).isOverlayLocked(ModIds.DEVICE_STATS);
    }

    private void syncUpdates() {
        if (isShowing && runtimeActive && !updatesRunning) {
            updatesRunning = true;
            handler.post(updateRunnable);
        } else if ((!isShowing || !runtimeActive) && updatesRunning) {
            updatesRunning = false;
            handler.removeCallbacks(updateRunnable);
        }
    }

    public void setRuntimeActive(boolean active) {
        runtimeActive = active;
        syncUpdates();
    }

    public void setVisibility(int visibility) {
        if (overlayView != null) overlayView.setVisibility(visibility);
    }

    public void hide() {
        if (pendingShowRunnable != null) {
            handler.removeCallbacks(pendingShowRunnable);
            pendingShowRunnable = null;
        }
        updatesRunning = false;
        handler.removeCallbacks(updateRunnable);
        if (!isShowing || overlayView == null) return;
        try {
            if (wmParams != null && windowManager != null) windowManager.removeView(overlayView);
            else {
                ViewGroup parent = activity.findViewById(android.R.id.content);
                if (parent != null) parent.removeView(overlayView);
            }
        } catch (Exception ignored) {}
        overlayView = null;
        isShowing = false;
    }
}
