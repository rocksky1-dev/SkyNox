package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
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

/**
 * Small draggable HUD surface backed by real telemetry:
 * camera position and horizontal speed from the level-camera hook, frame time from the
 * EGL swap hook, and key states from Android key events. When a value is not available the
 * element shows a dash instead of a fabricated number.
 */
public class TelemetryHudOverlay {
    public enum Kind {
        COORDINATES,
        SPEED,
        FRAME_TIME,
        KEYSTROKES
    }

    private static final int UPDATE_INTERVAL = 120;
    private static final float DRAG_THRESHOLD = 10f;

    private final Activity activity;
    private final WindowManager windowManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Kind kind;
    private final String modId;
    private final float[] cameraPos = new float[3];

    private View overlayView;
    private TextView statsText;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean runtimeActive = true;
    private boolean updatesRunning = false;
    private boolean isHudEditorMode = false;
    private boolean isLocked = false;
    private String lastKey = "";
    private Runnable pendingShowRunnable;

    private float initialX, initialY;
    private float initialTouchX, initialTouchY;
    private boolean isDragging = false;

    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (!canUpdate()) {
                updatesRunning = false;
                return;
            }
            updateDisplay();
            handler.postDelayed(this, UPDATE_INTERVAL);
        }
    };

    public TelemetryHudOverlay(Activity activity, Kind kind, String modId) {
        this.activity = activity;
        this.kind = kind;
        this.modId = modId;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    public String getModId() {
        return modId;
    }

    /** True when the native telemetry this element needs was actually installed. */
    public static boolean isSupported(String modId) {
        if (modId == null) return false;
        if (ModIds.KEYSTROKES_HUD.equals(modId)) return true;
        if (!SkyNoxNative.isLoaded()) return false;
        int mask = SkyNoxNative.getHookStatusMask();
        switch (modId) {
            case ModIds.COORDINATES_HUD:
            case ModIds.SPEED_HUD:
                return (mask & (1 << 5)) != 0; // LevelRendererCamera hook
            case ModIds.FRAME_TIME_HUD:
                return (mask & (1 << 0)) != 0; // EGL swap hook
            default:
                return false;
        }
    }

    public void show(int startX, int startY) {
        if (isShowing) return;
        if (pendingShowRunnable != null) handler.removeCallbacks(pendingShowRunnable);
        pendingShowRunnable = () -> showInternal(startX, startY);
        handler.postDelayed(pendingShowRunnable, 400);
    }

    private void showInternal(int startX, int startY) {
        pendingShowRunnable = null;
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            overlayView = LayoutInflater.from(activity).inflate(R.layout.overlay_stats_display, null);
            statsText = overlayView.findViewById(R.id.stats_text);
            statsText.setText(defaultText());

            wmParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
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
            refreshRuntimeVisibility();
        } catch (Exception ignored) {
            showFallback(startX, startY);
        }
    }

    private void showFallback(int startX, int startY) {
        if (isShowing) return;
        ViewGroup rootView = activity.findViewById(android.R.id.content);
        if (rootView == null) return;

        overlayView = LayoutInflater.from(activity).inflate(R.layout.overlay_stats_display, null);
        statsText = overlayView.findViewById(R.id.stats_text);
        statsText.setText(defaultText());

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.TOP | Gravity.START;
        OverlayBounds.Position position = OverlayBounds.clampPosition(activity, overlayView, startX, startY);
        params.leftMargin = position.x;
        params.topMargin = position.y;

        overlayView.setOnTouchListener(this::handleTouchFallback);
        overlayView.setVisibility(View.GONE);
        rootView.addView(overlayView, params);
        isShowing = true;
        wmParams = null;

        syncUpdates();
        applyOpacity();
        updateLockState();
        applySize();
        refreshRuntimeVisibility();
    }

    private CharSequence defaultText() {
        return activity.getString(R.string.mod_overlay_value_unavailable);
    }

    private void updateDisplay() {
        if (statsText == null) return;
        String key = "init";
        CharSequence value = defaultText();

        switch (kind) {
            case COORDINATES: {
                if (SkyNoxNative.getCameraPos(cameraPos)) {
                    key = String.format(Locale.US, "%.2f|%.2f|%.2f",
                            cameraPos[0], cameraPos[1], cameraPos[2]);
                    value = activity.getString(R.string.mod_overlay_coordinates_value,
                            cameraPos[0], cameraPos[1], cameraPos[2]);
                } else {
                    key = "unavailable";
                    value = defaultText();
                }
                break;
            }
            case SPEED: {
                if (SkyNoxNative.getCameraPos(cameraPos)) {
                    float bps = SkyNoxNative.getSpeedBps();
                    key = String.format(Locale.US, "%.2f", bps);
                    value = activity.getString(R.string.mod_overlay_speed_value, bps);
                } else {
                    key = "unavailable";
                    value = defaultText();
                }
                break;
            }
            case FRAME_TIME: {
                float ms = SkyNoxNative.getFrameTimeMs();
                if (ms > 0.05f) {
                    key = String.format(Locale.US, "%.2f", ms);
                    value = activity.getString(R.string.mod_overlay_frame_time_value, ms);
                } else {
                    key = "unavailable";
                    value = defaultText();
                }
                break;
            }
            case KEYSTROKES:
            default: {
                key = KeystrokesState.snapshotKey();
                value = renderKeystrokes(activity);
                break;
            }
        }

        if (key.equals(lastKey)) return;
        lastKey = key;
        statsText.setText(value);
        statsText.post(() -> { if (canUpdate()) clampCurrentPosition(false); });
    }

    private void applyOpacity() {
        if (overlayView == null) return;
        int opacity = InbuiltModManager.getInstance(activity).getOverlayOpacity(modId);
        if (overlayView.getBackground() != null) {
            overlayView.getBackground().mutate().setAlpha((int) (opacity * 2.55f));
        }
    }

    private void applySize() {
        if (statsText == null) return;
        int sizeDp = InbuiltModManager.getInstance(activity).getOverlayButtonSize(modId);
        float scale = sizeDp / 56f;
        statsText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, Math.max(8f, 12 * scale));
        float density = activity.getResources().getDisplayMetrics().density;
        int hPad = (int) (8 * scale * density);
        int vPad = (int) (4 * scale * density);
        statsText.setPadding(hPad, vPad, hPad, vPad);
        if (wmParams != null && isShowing) {
            clampCurrentPosition(true);
        }
    }

    private void updateLockState() {
        isLocked = InbuiltModManager.getInstance(activity).isOverlayLocked(modId);
    }

    public void setHudEditorMode(boolean active) {
        this.isHudEditorMode = active;
        if (overlayView != null) {
            overlayView.setBackgroundColor(active ? 0x44FFFFFF : android.graphics.Color.TRANSPARENT);
        }
    }

    private boolean handleTouch(View v, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (isHudEditorMode) {
                    InbuiltOverlayManager manager = InbuiltOverlayManager.getInstance();
                    if (manager != null) manager.selectHudEditorDisplay(modId);
                }
                if (wmParams == null) return false;
                initialX = wmParams.x;
                initialY = wmParams.y;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                isDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - initialTouchX;
                float dy = event.getRawY() - initialTouchY;
                if (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD) {
                    isDragging = true;
                }
                if (isDragging && isHudEditorMode && !isLocked && wmParams != null) {
                    OverlayBounds.Position position = OverlayBounds.clampPosition(
                            activity, overlayView, (int) (initialX + dx), (int) (initialY + dy));
                    wmParams.x = position.x;
                    wmParams.y = position.y;
                    windowManager.updateViewLayout(overlayView, wmParams);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (isDragging && isHudEditorMode && wmParams != null) {
                    InbuiltModManager.getInstance(activity)
                            .setOverlayPosition(modId, wmParams.x, wmParams.y);
                }
                isDragging = false;
                return true;
            default:
                return false;
        }
    }

    private boolean handleTouchFallback(View v, MotionEvent event) {
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) overlayView.getLayoutParams();
        if (params == null) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (isHudEditorMode) {
                    InbuiltOverlayManager manager = InbuiltOverlayManager.getInstance();
                    if (manager != null) manager.selectHudEditorDisplay(modId);
                }
                initialX = params.leftMargin;
                initialY = params.topMargin;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                isDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - initialTouchX;
                float dy = event.getRawY() - initialTouchY;
                if (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD) {
                    isDragging = true;
                }
                if (isDragging && isHudEditorMode && !isLocked) {
                    OverlayBounds.Position position = OverlayBounds.clampPosition(
                            activity, overlayView, (int) (initialX + dx), (int) (initialY + dy));
                    params.leftMargin = position.x;
                    params.topMargin = position.y;
                    overlayView.setLayoutParams(params);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (isDragging && isHudEditorMode) {
                    InbuiltModManager.getInstance(activity)
                            .setOverlayPosition(modId, params.leftMargin, params.topMargin);
                }
                isDragging = false;
                return true;
            default:
                return false;
        }
    }

    private void clampCurrentPosition(boolean save) {
        if (overlayView == null || !isShowing) return;
        if (wmParams != null && windowManager != null) {
            OverlayBounds.Position position = OverlayBounds.clampPosition(
                    activity, overlayView, wmParams.x, wmParams.y);
            if (position.x != wmParams.x || position.y != wmParams.y) {
                wmParams.x = position.x;
                wmParams.y = position.y;
                windowManager.updateViewLayout(overlayView, wmParams);
                if (save) {
                    InbuiltModManager.getInstance(activity)
                            .setOverlayPosition(modId, position.x, position.y);
                }
            }
        } else {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) overlayView.getLayoutParams();
            if (params == null) return;
            OverlayBounds.Position position = OverlayBounds.clampPosition(
                    activity, overlayView, params.leftMargin, params.topMargin);
            if (position.x != params.leftMargin || position.y != params.topMargin) {
                params.leftMargin = position.x;
                params.topMargin = position.y;
                overlayView.setLayoutParams(params);
            }
        }
    }

    private void refreshRuntimeVisibility() {
        InbuiltOverlayManager manager = InbuiltOverlayManager.getInstance();
        if (manager != null) manager.refreshRuntimeVisibility();
    }

    public void hide() {
        updatesRunning = false;
        handler.removeCallbacks(updateRunnable);
        lastKey = "";
        if (pendingShowRunnable != null) {
            handler.removeCallbacks(pendingShowRunnable);
            pendingShowRunnable = null;
        }
        if (!isShowing) return;
        isShowing = false;
        try {
            if (wmParams != null && windowManager != null) {
                windowManager.removeView(overlayView);
            } else {
                ViewGroup rootView = activity.findViewById(android.R.id.content);
                if (rootView != null) rootView.removeView(overlayView);
            }
        } catch (Exception ignored) {
        }
        overlayView = null;
        statsText = null;
    }

    public void applyConfigurationChanges() {
        if (!isShowing || overlayView == null) return;
        applyOpacity();
        updateLockState();
        applySize();
    }

    /** Moves the overlay from layout code (HUD-editor reset, profile restore). */
    public void updatePosition(int x, int y) {
        if (!isShowing || overlayView == null) return;
        try {
            if (wmParams != null && windowManager != null) {
                OverlayBounds.Position position =
                        OverlayBounds.clampPosition(activity, overlayView, x, y);
                wmParams.x = position.x;
                wmParams.y = position.y;
                windowManager.updateViewLayout(overlayView, wmParams);
            } else {
                FrameLayout.LayoutParams params =
                        (FrameLayout.LayoutParams) overlayView.getLayoutParams();
                if (params == null) return;
                OverlayBounds.Position position =
                        OverlayBounds.clampPosition(activity, overlayView, x, y);
                params.leftMargin = position.x;
                params.topMargin = position.y;
                overlayView.setLayoutParams(params);
            }
        } catch (Exception ignored) {
            // Window token can disappear during activity teardown; ignore position updates.
        }
    }

    public void setVisibility(int visibility) {
        if (overlayView != null && overlayView.getVisibility() != visibility) {
            overlayView.setVisibility(visibility);
        }
        syncUpdates();
    }

    public void setRuntimeActive(boolean active) {
        runtimeActive = active;
        syncUpdates();
    }

    private boolean canUpdate() {
        return isShowing && runtimeActive && overlayView != null
                && overlayView.getVisibility() == View.VISIBLE;
    }

    private void syncUpdates() {
        if (!canUpdate()) {
            updatesRunning = false;
            handler.removeCallbacks(updateRunnable);
        } else if (!updatesRunning) {
            updatesRunning = true;
            handler.post(updateRunnable);
        }
    }

    /** Keeps keystroke state rendering in one place for the HUD surface. */
    public static CharSequence renderKeystrokes(Activity activity) {
        int active = 0xFF9CFF9C;
        int idle = 0xFFDDDDDD;
        SpannableStringBuilder out = new SpannableStringBuilder();
        appendRow(out, new String[]{"W"}, new int[]{android.view.KeyEvent.KEYCODE_W}, active, idle);
        out.append('\n');
        appendRow(out, new String[]{"A", "S", "D"},
                new int[]{android.view.KeyEvent.KEYCODE_A, android.view.KeyEvent.KEYCODE_S,
                        android.view.KeyEvent.KEYCODE_D}, active, idle);
        out.append('\n');
        appendRow(out, new String[]{"SPACE", "SHIFT", "CTRL"},
                new int[]{android.view.KeyEvent.KEYCODE_SPACE, android.view.KeyEvent.KEYCODE_SHIFT_LEFT,
                        android.view.KeyEvent.KEYCODE_CTRL_LEFT}, active, idle);
        return out;
    }

    private static void appendRow(SpannableStringBuilder out, String[] labels, int[] keyCodes,
                                  int active, int idle) {
        for (int i = 0; i < labels.length; i++) {
            if (i > 0) out.append("  ");
            int start = out.length();
            out.append(labels[i]);
            int color = KeystrokesState.isPressed(keyCodes[i]) ? active : idle;
            out.setSpan(new ForegroundColorSpan(color), start, out.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
}
