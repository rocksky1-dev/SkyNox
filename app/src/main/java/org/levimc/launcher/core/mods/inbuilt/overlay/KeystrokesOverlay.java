package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

public class KeystrokesOverlay {
    private static final float DRAG_THRESHOLD = 10f;

    private final Activity activity;
    private final WindowManager windowManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private LinearLayout rootLayout;
    private TextView keyW, keyA, keyS, keyD, keySpace, keyLmb, keyRmb;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean runtimeActive = true;
    private boolean isDragging = false;
    private boolean isLocked = false;
    private float initialX, initialY, initialTouchX, initialTouchY;
    private Runnable pendingShowRunnable;

    private boolean wDown, aDown, sDown, dDown, spaceDown, lmbDown, rmbDown;

    public KeystrokesOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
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
        buildView();
        try {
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
            rootLayout.setOnTouchListener(this::handleTouch);
            rootLayout.setVisibility(View.GONE);
            windowManager.addView(rootLayout, wmParams);
            isShowing = true;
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
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.leftMargin = Math.max(0, startX);
        params.topMargin = Math.max(0, startY);
        rootLayout.setOnTouchListener(this::handleTouchFallback);
        rootLayout.setVisibility(View.GONE);
        parent.addView(rootLayout, params);
        isShowing = true;
        wmParams = null;
        applyOpacity();
        updateLockState();
        applySize();
        InbuiltOverlayManager mgr = InbuiltOverlayManager.getInstance();
        if (mgr != null) mgr.refreshRuntimeVisibility();
    }

    private void buildView() {
        rootLayout = new LinearLayout(activity);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setGravity(Gravity.CENTER_HORIZONTAL);

        int gap = dp(3);
        int keyWSize = dp(34);
        int keyHSize = dp(32);

        // Row 1: W
        LinearLayout row1 = new LinearLayout(activity);
        row1.setGravity(Gravity.CENTER);
        keyW = makeKey("W", keyWSize, keyHSize);
        row1.addView(keyW);
        rootLayout.addView(row1);

        // Row 2: A S D
        LinearLayout row2 = new LinearLayout(activity);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        r2Lp.topMargin = gap;
        keyA = makeKey("A", keyWSize, keyHSize);
        keyS = makeKey("S", keyWSize, keyHSize);
        keyD = makeKey("D", keyWSize, keyHSize);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(keyWSize, keyHSize);
        sLp.leftMargin = gap;
        sLp.rightMargin = gap;
        row2.addView(keyA);
        row2.addView(keyS, sLp);
        row2.addView(keyD);
        rootLayout.addView(row2, r2Lp);

        // Row 3: LMB | RMB
        LinearLayout row3 = new LinearLayout(activity);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams r3Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        r3Lp.topMargin = gap;
        int halfW = (keyWSize * 3 + gap) / 2;
        keyLmb = makeKey("LMB", halfW, dp(26));
        keyRmb = makeKey("RMB", halfW, dp(26));
        LinearLayout.LayoutParams rmbLp = new LinearLayout.LayoutParams(halfW, dp(26));
        rmbLp.leftMargin = gap;
        row3.addView(keyLmb);
        row3.addView(keyRmb, rmbLp);
        rootLayout.addView(row3, r3Lp);

        // Row 4: SPACE
        keySpace = makeKey("━━━━", keyWSize * 3 + gap * 2, dp(22));
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(keyWSize * 3 + gap * 2, dp(22));
        spLp.topMargin = gap;
        rootLayout.addView(keySpace, spLp);

        refreshKeyStyles();
    }

    private TextView makeKey(String label, int width, int height) {
        TextView tv = new TextView(activity);
        tv.setText(label);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setIncludeFontPadding(false);
        tv.setLayoutParams(new LinearLayout.LayoutParams(width, height));
        return tv;
    }

    private void styleKey(TextView tv, boolean active) {
        if (tv == null) return;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(6));
        if (active) {
            bg.setColors(new int[]{Color.argb(225, 139, 92, 246), Color.argb(225, 59, 130, 246)});
            bg.setOrientation(GradientDrawable.Orientation.TL_BR);
            bg.setStroke(dp(1), Color.rgb(196, 181, 253));
            tv.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.argb(175, 16, 11, 36));
            bg.setStroke(dp(1), Color.argb(120, 76, 54, 148));
            tv.setTextColor(Color.rgb(226, 222, 248));
        }
        tv.setBackground(bg);
    }

    private void refreshKeyStyles() {
        styleKey(keyW, wDown);
        styleKey(keyA, aDown);
        styleKey(keyS, sDown);
        styleKey(keyD, dDown);
        styleKey(keySpace, spaceDown);
        styleKey(keyLmb, lmbDown);
        styleKey(keyRmb, rmbDown);
    }

    public void onKeyInput(int keyCode, boolean down) {
        if (!isShowing) return;
        boolean changed = false;
        switch (keyCode) {
            case KeyEvent.KEYCODE_W: wDown = down; changed = true; break;
            case KeyEvent.KEYCODE_A: aDown = down; changed = true; break;
            case KeyEvent.KEYCODE_S: sDown = down; changed = true; break;
            case KeyEvent.KEYCODE_D: dDown = down; changed = true; break;
            case KeyEvent.KEYCODE_SPACE: spaceDown = down; changed = true; break;
        }
        if (changed) handler.post(this::refreshKeyStyles);
    }

    public void onMouseButtonInput(int button, boolean down) {
        if (!isShowing) return;
        if (button == 1 || button == MotionEvent.BUTTON_PRIMARY) {
            lmbDown = down;
            handler.post(this::refreshKeyStyles);
        } else if (button == 2 || button == MotionEvent.BUTTON_SECONDARY) {
            rmbDown = down;
            handler.post(this::refreshKeyStyles);
        }
    }

    public void onTouchAction(MotionEvent event) {
        if (!isShowing || event == null) return;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lmbDown = true;
            handler.post(this::refreshKeyStyles);
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            lmbDown = false;
            handler.post(this::refreshKeyStyles);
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
                if (isDragging) InbuiltModManager.getInstance(activity).setOverlayPosition(ModIds.KEYSTROKES, wmParams.x, wmParams.y);
                return true;
        }
        return false;
    }

    private boolean handleTouchFallback(View v, MotionEvent event) {
        if (isLocked) return false;
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) rootLayout.getLayoutParams();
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
                    rootLayout.setLayoutParams(params);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (isDragging) InbuiltModManager.getInstance(activity).setOverlayPosition(ModIds.KEYSTROKES, params.leftMargin, params.topMargin);
                return true;
        }
        return false;
    }

    public void updatePosition(int x, int y) {
        if (wmParams != null && windowManager != null && rootLayout != null && isShowing) {
            OverlayBounds.Position pos = OverlayBounds.clampPosition(activity, rootLayout, x, y);
            wmParams.x = pos.x;
            wmParams.y = pos.y;
            try { windowManager.updateViewLayout(rootLayout, wmParams); } catch (Exception ignored) {}
        }
    }

    public void applyOpacity() {
        if (rootLayout == null) return;
        int opacity = InbuiltModManager.getInstance(activity).getOverlayOpacity(ModIds.KEYSTROKES);
        rootLayout.setAlpha(opacity / 100f);
    }

    public void applySize() {
        if (rootLayout == null) return;
        int sizeDp = InbuiltModManager.getInstance(activity).getOverlayButtonSize(ModIds.KEYSTROKES);
        float scale = Math.max(0.6f, Math.min(1.6f, sizeDp / 56f));
        rootLayout.setScaleX(scale);
        rootLayout.setScaleY(scale);
    }

    public void updateLockState() {
        isLocked = InbuiltModManager.getInstance(activity).isOverlayLocked(ModIds.KEYSTROKES);
    }

    public void setRuntimeActive(boolean active) {
        runtimeActive = active;
    }

    public void setVisibility(int visibility) {
        if (rootLayout != null) rootLayout.setVisibility(visibility);
    }

    public void hide() {
        if (pendingShowRunnable != null) {
            handler.removeCallbacks(pendingShowRunnable);
            pendingShowRunnable = null;
        }
        if (!isShowing || rootLayout == null) return;
        try {
            if (wmParams != null && windowManager != null) windowManager.removeView(rootLayout);
            else {
                ViewGroup parent = activity.findViewById(android.R.id.content);
                if (parent != null) parent.removeView(rootLayout);
            }
        } catch (Exception ignored) {}
        rootLayout = null;
        isShowing = false;
    }
}
