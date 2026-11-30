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
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxNative;

public class FreecamOverlay {
    private static final float DRAG_THRESHOLD = 10f;
    private static final float STEP_SPEED = 0.35f;

    private final Activity activity;
    private final WindowManager windowManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private LinearLayout rootView;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean isLocked = false;
    private float initialX, initialY, initialTouchX, initialTouchY;
    private boolean isDragging = false;

    private float dx = 0f, dy = 0f, dz = 0f;
    private float vx = 0f, vy = 0f, vz = 0f;
    private boolean tickerRunning = false;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isShowing || !tickerRunning) return;
            if (vx != 0f || vy != 0f || vz != 0f) {
                dx += vx;
                dy += vy;
                dz += vz;
                SkyNoxNative.setFreecam(true, dx, dy, dz);
            }
            handler.postDelayed(this, 16);
        }
    };

    public FreecamOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    public void show(int startX, int startY) {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            dx = 0f; dy = 0f; dz = 0f;
            SkyNoxNative.setFreecam(true, 0f, 0f, 0f);

            rootView = new LinearLayout(activity);
            rootView.setOrientation(LinearLayout.VERTICAL);
            rootView.setGravity(Gravity.CENTER);
            int pad = dp(6);
            rootView.setPadding(pad, pad, pad, pad);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.argb(205, 14, 9, 34));
            bg.setCornerRadius(dp(14));
            bg.setStroke(dp(1), Color.argb(210, 139, 92, 246));
            rootView.setBackground(bg);

            TextView title = new TextView(activity);
            title.setText("FREECAM");
            title.setTextColor(Color.rgb(196, 181, 253));
            title.setTextSize(9f);
            title.setGravity(Gravity.CENTER);
            rootView.addView(title);

            LinearLayout row1 = row();
            row1.addView(holdBtn("UP", 0f, STEP_SPEED, 0f));
            row1.addView(holdBtn("▲", 0f, 0f, -STEP_SPEED));
            row1.addView(holdBtn("DN", 0f, -STEP_SPEED, 0f));
            rootView.addView(row1);

            LinearLayout row2 = row();
            row2.addView(holdBtn("◄", -STEP_SPEED, 0f, 0f));
            TextView resetBtn = makeChip("RST");
            resetBtn.setOnClickListener(v -> {
                dx = 0f; dy = 0f; dz = 0f;
                SkyNoxNative.setFreecam(true, 0f, 0f, 0f);
            });
            row2.addView(resetBtn);
            row2.addView(holdBtn("►", STEP_SPEED, 0f, 0f));
            rootView.addView(row2);

            LinearLayout row3 = row();
            row3.addView(holdBtn("▼", 0f, 0f, STEP_SPEED));
            rootView.addView(row3);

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
            rootView.setOnTouchListener(this::handleDrag);
            windowManager.addView(rootView, wmParams);
            isShowing = true;
            tickerRunning = true;
            handler.post(tickRunnable);
            applyOpacity();
            updateLockState();
        } catch (Exception ignored) {}
    }

    private LinearLayout row() {
        LinearLayout ll = new LinearLayout(activity);
        ll.setOrientation(LinearLayout.HORIZONTAL);
        ll.setGravity(Gravity.CENTER);
        return ll;
    }

    private TextView makeChip(String label) {
        TextView tv = new TextView(activity);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(10f);
        tv.setGravity(Gravity.CENTER);
        int sz = dp(30);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        tv.setLayoutParams(lp);
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.argb(180, 59, 130, 246));
        d.setCornerRadius(dp(8));
        tv.setBackground(d);
        return tv;
    }

    private TextView holdBtn(String label, float sx, float sy, float sz) {
        TextView tv = makeChip(label);
        tv.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    vx = sx; vy = sy; vz = sz;
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    vx = 0f; vy = 0f; vz = 0f;
                    return true;
            }
            return false;
        });
        return tv;
    }

    private boolean handleDrag(View v, MotionEvent event) {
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
                float ddx = event.getRawX() - initialTouchX;
                float ddy = event.getRawY() - initialTouchY;
                if (!isDragging && (ddx * ddx + ddy * ddy) > DRAG_THRESHOLD * DRAG_THRESHOLD) isDragging = true;
                if (isDragging) updatePosition((int) (initialX + ddx), (int) (initialY + ddy));
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (isDragging) {
                    InbuiltModManager.getInstance(activity).setOverlayPosition(ModIds.FREECAM, wmParams.x, wmParams.y);
                }
                isDragging = false;
                return true;
        }
        return false;
    }

    public void setVisibility(int visibility) {
        if (rootView != null) rootView.setVisibility(visibility);
    }

    public void updatePosition(int x, int y) {
        if (wmParams == null || rootView == null) return;
        wmParams.x = x;
        wmParams.y = y;
        try { windowManager.updateViewLayout(rootView, wmParams); } catch (Exception ignored) {}
    }

    public void applyOpacity() {
        if (rootView == null) return;
        int op = InbuiltModManager.getInstance(activity).getOverlayOpacity(ModIds.FREECAM);
        rootView.setAlpha(Math.max(0.2f, Math.min(1f, op / 100f)));
    }

    public void updateLockState() {
        isLocked = InbuiltModManager.getInstance(activity).isOverlayLocked(ModIds.FREECAM);
    }

    public void hide() {
        tickerRunning = false;
        handler.removeCallbacks(tickRunnable);
        SkyNoxNative.setFreecam(false, 0f, 0f, 0f);
        if (isShowing && rootView != null) {
            try { windowManager.removeView(rootView); } catch (Exception ignored) {}
        }
        rootView = null;
        isShowing = false;
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
