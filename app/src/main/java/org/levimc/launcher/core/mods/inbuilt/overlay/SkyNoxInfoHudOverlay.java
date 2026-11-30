package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.TextView;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Draggable SkyNox HUD widget used for Clock HUD and Device Info / Ping HUD.
 */
public class SkyNoxInfoHudOverlay {
    public enum Mode { CLOCK, DEVICE_INFO, KEYSTROKES }

    private final Activity activity;
    private final WindowManager windowManager;
    private final String modId;
    private final Mode mode;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView textView;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean isLocked = false;
    private float initialX, initialY, initialTouchX, initialTouchY;
    private boolean isDragging = false;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!isShowing || textView == null) return;
            updateText();
            handler.postDelayed(this, 1000);
        }
    };

    public SkyNoxInfoHudOverlay(Activity activity, String modId, Mode mode) {
        this.activity = activity;
        this.modId = modId;
        this.mode = mode;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    public void show(int startX, int startY) {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        ModMenuTheme theme = new ModMenuTheme(activity);
        InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
        isLocked = mgr.isOverlayLocked(modId);

        textView = new TextView(activity);
        textView.setTextColor(Color.rgb(245, 243, 255));
        textView.setTextSize(12f);
        textView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        int padH = theme.dp(10);
        int padV = theme.dp(6);
        textView.setPadding(padH, padV, padH, padV);

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.argb(190, 18, 12, 41), Color.argb(200, 11, 20, 56)}
        );
        bg.setCornerRadius(theme.dp(8));
        bg.setStroke(theme.dp(1), Color.argb(140, 168, 85, 247));
        textView.setBackground(bg);
        textView.setAlpha(Math.max(0.15f, mgr.getOverlayOpacity(modId) / 100f));

        wmParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        wmParams.gravity = Gravity.TOP | Gravity.START;
        wmParams.x = startX;
        wmParams.y = startY;

        textView.setOnTouchListener((v, event) -> {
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
                    if (Math.hypot(dx, dy) > 10f) isDragging = true;
                    if (isDragging) {
                        wmParams.x = Math.round(initialX + dx);
                        wmParams.y = Math.round(initialY + dy);
                        try { windowManager.updateViewLayout(textView, wmParams); } catch (Exception ignored) {}
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (isDragging) mgr.setOverlayPosition(modId, wmParams.x, wmParams.y);
                    return true;
            }
            return false;
        });

        try {
            windowManager.addView(textView, wmParams);
            isShowing = true;
            updateText();
            handler.postDelayed(ticker, 1000);
        } catch (Exception ignored) {
        }
    }

    private void updateText() {
        if (textView == null) return;
        if (mode == Mode.CLOCK) {
            String time = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date());
            textView.setText("Clock  " + time);
        } else if (mode == Mode.DEVICE_INFO) {
            int bat = getBatteryPercent();
            long freeMb = getAvailRamMb();
            textView.setText("Bat " + bat + "%  |  RAM " + freeMb + "MB");
        } else {
            textView.setText("[W] [A] [S] [D]  |  LMB / RMB");
        }
    }

    private int getBatteryPercent() {
        try {
            Intent i = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return 100;
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            return scale > 0 ? Math.round((level * 100f) / scale) : 100;
        } catch (Exception e) {
            return 100;
        }
    }

    private long getAvailRamMb() {
        try {
            ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return mi.availMem / (1024L * 1024L);
        } catch (Exception e) {
            return 0;
        }
    }

    public void hide() {
        isShowing = false;
        handler.removeCallbacks(ticker);
        if (textView != null) {
            try { windowManager.removeView(textView); } catch (Exception ignored) {}
            textView = null;
        }
    }

    public void refreshAppearance() {
        if (!isShowing || textView == null) return;
        InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
        isLocked = mgr.isOverlayLocked(modId);
        textView.setAlpha(Math.max(0.15f, mgr.getOverlayOpacity(modId) / 100f));
    }

    public void setVisibility(int visibility) {
        if (textView != null) textView.setVisibility(visibility);
    }
}
