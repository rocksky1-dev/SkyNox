package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;

public abstract class SkyNoxPillOverlay {
    private static final float DRAG_THRESHOLD = 10f;

    protected final Activity activity;
    private final WindowManager windowManager;
    protected final Handler handler = new Handler(Looper.getMainLooper());
    private final String modId;
    private final int intervalMs;

    private LinearLayout rootView;
    protected TextView titleText;
    protected TextView valueText;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean runtimeActive = true;
    private boolean updatesRunning = false;
    private boolean isLocked = false;
    private float initialX, initialY, initialTouchX, initialTouchY;
    private boolean isDragging = false;

    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (!updatesRunning || !isShowing) {
                updatesRunning = false;
                return;
            }
            onTickUpdate();
            handler.postDelayed(this, intervalMs);
        }
    };

    protected SkyNoxPillOverlay(Activity activity, String modId, int intervalMs) {
        this.activity = activity;
        this.modId = modId;
        this.intervalMs = intervalMs;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    protected abstract String getInitialTitle();
    protected abstract String getInitialValue();
    protected abstract void onTickUpdate();

    protected void onPillTap() {}

    public void show(int startX, int startY) {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            rootView = new LinearLayout(activity);
            rootView.setOrientation(LinearLayout.VERTICAL);
            rootView.setGravity(Gravity.CENTER_VERTICAL);
            int padH = dp(10);
            int padV = dp(5);
            rootView.setPadding(padH, padV, padH, padV);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.argb(195, 14, 9, 34));
            bg.setCornerRadius(dp(11));
            bg.setStroke(dp(1), Color.argb(200, 139, 92, 246));
            rootView.setBackground(bg);

            titleText = new TextView(activity);
            titleText.setText(getInitialTitle());
            titleText.setTextColor(Color.rgb(196, 181, 253));
            titleText.setTextSize(8.5f);
            rootView.addView(titleText);

            valueText = new TextView(activity);
            valueText.setText(getInitialValue());
            valueText.setTextColor(Color.rgb(186, 230, 253));
            valueText.setTextSize(11.5f);
            rootView.addView(valueText);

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
            rootView.setOnTouchListener(this::handleTouch);
            rootView.setVisibility(View.GONE);
            windowManager.addView(rootView, wmParams);
            isShowing = true;
            syncUpdates();
            applyOpacity();
            updateLockState();
            InbuiltOverlayManager mgr = InbuiltOverlayManager.getInstance();
            if (mgr != null) mgr.refreshRuntimeVisibility();
        } catch (Exception ignored) {}
    }

    private boolean handleTouch(View v, MotionEvent event) {
        if (isLocked) {
            if (event.getAction() == MotionEvent.ACTION_UP) onPillTap();
            return false;
        }
        switch (event.getAction()) {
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
                if (!isDragging && (dx * dx + dy * dy) > DRAG_THRESHOLD * DRAG_THRESHOLD) isDragging = true;
                if (isDragging) updatePosition((int) (initialX + dx), (int) (initialY + dy));
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (isDragging) {
                    InbuiltModManager.getInstance(activity).setOverlayPosition(modId, wmParams.x, wmParams.y);
                } else if (event.getAction() == MotionEvent.ACTION_UP) {
                    onPillTap();
                }
                isDragging = false;
                return true;
        }
        return false;
    }

    private void syncUpdates() {
        boolean shouldRun = isShowing && runtimeActive;
        if (shouldRun && !updatesRunning) {
            updatesRunning = true;
            handler.post(updateRunnable);
        } else if (!shouldRun && updatesRunning) {
            updatesRunning = false;
            handler.removeCallbacks(updateRunnable);
        }
    }

    public void setVisibility(int visibility) {
        runtimeActive = visibility == View.VISIBLE;
        if (rootView != null) rootView.setVisibility(visibility);
        syncUpdates();
    }

    public void updatePosition(int x, int y) {
        if (wmParams == null || rootView == null) return;
        wmParams.x = x;
        wmParams.y = y;
        try { windowManager.updateViewLayout(rootView, wmParams); } catch (Exception ignored) {}
    }

    public void refreshAppearance() {
        applyOpacity();
    }

    public void applyOpacity() {
        if (rootView == null) return;
        int op = InbuiltModManager.getInstance(activity).getOverlayOpacity(modId);
        rootView.setAlpha(Math.max(0.2f, Math.min(1f, op / 100f)));
    }

    public void updateLockState() {
        isLocked = InbuiltModManager.getInstance(activity).isOverlayLocked(modId);
    }

    public void hide() {
        updatesRunning = false;
        handler.removeCallbacks(updateRunnable);
        if (isShowing && rootView != null) {
            try { windowManager.removeView(rootView); } catch (Exception ignored) {}
        }
        rootView = null;
        isShowing = false;
    }

    protected int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
