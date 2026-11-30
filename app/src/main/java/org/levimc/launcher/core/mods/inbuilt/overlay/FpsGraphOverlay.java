package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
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
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxNative;

import java.util.Locale;

public class FpsGraphOverlay {
    private static final int UPDATE_INTERVAL_MS = 250;
    private static final float DRAG_THRESHOLD = 10f;

    private final Activity activity;
    private final WindowManager windowManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private LinearLayout rootView;
    private SparklineView graphView;
    private TextView labelText;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean runtimeActive = true;
    private boolean updatesRunning = false;
    private boolean isLocked = false;
    private float initialX, initialY, initialTouchX, initialTouchY;
    private boolean isDragging = false;

    private final int[] history = new int[40];
    private int histIdx = 0;

    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (!updatesRunning || !isShowing) {
                updatesRunning = false;
                return;
            }
            int fps = SkyNoxNative.getNativeFps();
            float ms = SkyNoxNative.getFrameTimeMs();
            history[histIdx % history.length] = fps;
            histIdx++;
            if (graphView != null) graphView.update(history, histIdx);
            if (labelText != null) {
                labelText.setText(String.format(Locale.US, "%d FPS  •  %.1f ms", fps, ms));
            }
            handler.postDelayed(this, UPDATE_INTERVAL_MS);
        }
    };

    public FpsGraphOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    public void show(int startX, int startY) {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            rootView = new LinearLayout(activity);
            rootView.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(7);
            rootView.setPadding(pad, pad, pad, pad);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.argb(195, 14, 9, 34));
            bg.setCornerRadius(dp(12));
            bg.setStroke(dp(1), Color.argb(200, 139, 92, 246));
            rootView.setBackground(bg);

            labelText = new TextView(activity);
            labelText.setText("0 FPS  •  0.0 ms");
            labelText.setTextColor(Color.rgb(186, 230, 253));
            labelText.setTextSize(10f);
            rootView.addView(labelText);

            graphView = new SparklineView(activity);
            rootView.addView(graphView, new LinearLayout.LayoutParams(dp(124), dp(36)));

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
        if (isLocked) return false;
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
                    InbuiltModManager.getInstance(activity).setOverlayPosition(ModIds.FPS_GRAPH, wmParams.x, wmParams.y);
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

    public void applyOpacity() {
        if (rootView == null) return;
        int op = InbuiltModManager.getInstance(activity).getOverlayOpacity(ModIds.FPS_GRAPH);
        rootView.setAlpha(Math.max(0.2f, Math.min(1f, op / 100f)));
    }

    public void updateLockState() {
        isLocked = InbuiltModManager.getInstance(activity).isOverlayLocked(ModIds.FPS_GRAPH);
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

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }

    private static final class SparklineView extends View {
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private int[] data = new int[40];
        private int count = 0;

        SparklineView(Context ctx) {
            super(ctx);
            linePaint.setColor(Color.rgb(59, 130, 246));
            linePaint.setStrokeWidth(3f);
            linePaint.setStyle(Paint.Style.STROKE);
        }

        void update(int[] hist, int idx) {
            this.data = hist;
            this.count = idx;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            int n = data.length;
            int maxFps = 60;
            for (int v : data) if (v > maxFps) maxFps = v;
            path.reset();
            for (int i = 0; i < n; i++) {
                int idx = (count + i) % n;
                float x = (i / (float) (n - 1)) * w;
                float y = h - Math.min(1f, data[idx] / (float) maxFps) * (h - 6f) - 3f;
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            canvas.drawPath(path, linePaint);
        }
    }
}
