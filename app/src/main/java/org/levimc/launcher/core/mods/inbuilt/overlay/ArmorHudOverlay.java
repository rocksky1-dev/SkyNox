package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

/**
 * Draggable Armor HUD overlay for Minecraft Bedrock 1.26.60+.
 * Displays Helmet, Chestplate, Leggings, and Boots slots in SkyNox Liquid Glass style.
 */
public class ArmorHudOverlay {
    private static final float DRAG_THRESHOLD = 10f;

    private final Activity activity;
    private final WindowManager windowManager;
    private LinearLayout container;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean isLocked = false;

    private float initialX, initialY;
    private float initialTouchX, initialTouchY;
    private boolean isDragging = false;

    public ArmorHudOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    public void show(int startX, int startY) {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;

        ModMenuTheme theme = new ModMenuTheme(activity);
        InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
        int sizeDp = mgr.getOverlayButtonSize(ModIds.ARMOR_HUD);
        int opacity = mgr.getOverlayOpacity(ModIds.ARMOR_HUD);
        isLocked = mgr.isOverlayLocked(ModIds.ARMOR_HUD);

        container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setGravity(Gravity.CENTER_VERTICAL);
        int pad = theme.dp(6);
        container.setPadding(pad, pad, pad, pad);

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.argb(190, 18, 12, 41), Color.argb(200, 11, 20, 56)}
        );
        bg.setCornerRadius(theme.dp(10));
        bg.setStroke(theme.dp(1), Color.argb(140, 168, 85, 247));
        container.setBackground(bg);
        container.setAlpha(Math.max(0.15f, opacity / 100f));

        int iconSize = theme.dp(Math.max(18, Math.round(sizeDp * 0.42f)));
        int[] icons = {
                R.drawable.ic_armor_helmet,
                R.drawable.ic_armor_chestplate,
                R.drawable.ic_armor_leggings,
                R.drawable.ic_armor_boots
        };
        for (int i = 0; i < icons.length; i++) {
            LinearLayout slot = new LinearLayout(activity);
            slot.setOrientation(LinearLayout.VERTICAL);
            slot.setGravity(Gravity.CENTER_HORIZONTAL);
            if (i > 0) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMarginStart(theme.dp(6));
                slot.setLayoutParams(lp);
            }

            ImageView iv = new ImageView(activity);
            iv.setImageResource(icons[i]);
            iv.setColorFilter(Color.rgb(125, 211, 252));
            slot.addView(iv, new LinearLayout.LayoutParams(iconSize, iconSize));

            View bar = new View(activity);
            GradientDrawable barBg = new GradientDrawable();
            barBg.setColor(Color.rgb(168, 85, 247));
            barBg.setCornerRadius(theme.dp(2));
            bar.setBackground(barBg);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(iconSize, theme.dp(3));
            barLp.topMargin = theme.dp(3);
            slot.addView(bar, barLp);

            container.addView(slot);
        }

        wmParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        wmParams.gravity = Gravity.TOP | Gravity.START;
        wmParams.x = startX;
        wmParams.y = startY;

        container.setOnTouchListener((v, event) -> {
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
                    if (Math.hypot(dx, dy) > DRAG_THRESHOLD) isDragging = true;
                    if (isDragging) {
                        wmParams.x = Math.round(initialX + dx);
                        wmParams.y = Math.round(initialY + dy);
                        try { windowManager.updateViewLayout(container, wmParams); } catch (Exception ignored) {}
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (isDragging) {
                        mgr.setOverlayPosition(ModIds.ARMOR_HUD, wmParams.x, wmParams.y);
                    }
                    return true;
            }
            return false;
        });

        try {
            windowManager.addView(container, wmParams);
            isShowing = true;
        } catch (Exception ignored) {
        }
    }

    public void hide() {
        isShowing = false;
        if (container != null) {
            try { windowManager.removeView(container); } catch (Exception ignored) {}
            container = null;
        }
    }

    public void refreshAppearance() {
        if (!isShowing || container == null) return;
        InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
        isLocked = mgr.isOverlayLocked(ModIds.ARMOR_HUD);
        container.setAlpha(Math.max(0.15f, mgr.getOverlayOpacity(ModIds.ARMOR_HUD) / 100f));
    }

    public void setVisibility(int visibility) {
        if (container != null) container.setVisibility(visibility);
    }
}
