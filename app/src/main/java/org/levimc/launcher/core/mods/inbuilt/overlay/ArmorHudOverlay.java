package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;
import org.levimc.launcher.core.mods.inbuilt.nativemod.SkyNoxNative;

/**
 * SkyNox Armor HUD — supports 2 display modes:
 * Mode 0: Bar Mode (color-coded Green / Orange / Red durability bar)
 * Mode 1: Percentage Mode (color-coded Green / Orange / Red % readout)
 * Draggable with automatic HUD position saving.
 */
public class ArmorHudOverlay {
    private final Activity activity;
    private final WindowManager windowManager;
    private LinearLayout root;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private final SlotRow[] slots = new SlotRow[4];

    private static final String[] LABELS = {"HELM", "CHEST", "LEGS", "BOOTS"};
    private static final int[] DEFAULT_PCT = {100, 82, 48, 19};

    private static final class SlotRow {
        TextView name;
        ProgressBar bar;
        TextView pct;
    }

    public ArmorHudOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
    }

    public void show(int startX, int startY) {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        activity.runOnUiThread(() -> {
            if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
            buildView();
            wmParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
            );
            wmParams.gravity = Gravity.TOP | Gravity.START;
            wmParams.x = Math.max(0, startX);
            wmParams.y = Math.max(0, startY);
            try {
                windowManager.addView(root, wmParams);
                isShowing = true;
                refreshAppearance();
            } catch (Exception ignored) {
            }
        });
    }

    private void buildView() {
        root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(6), dp(8), dp(6));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xB811111C);
        bg.setCornerRadius(dp(10));
        bg.setStroke(dp(1), 0x66A855F7);
        root.setBackground(bg);

        for (int i = 0; i < 4; i++) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(2), 0, dp(2));

            TextView name = new TextView(activity);
            name.setText(LABELS[i]);
            name.setTextColor(0xFFE2E8F0);
            name.setTextSize(10f);
            name.setMinWidth(dp(42));
            row.addView(name);

            ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress(DEFAULT_PCT[i]);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(dp(56), dp(6));
            barLp.setMarginEnd(dp(6));
            row.addView(bar, barLp);

            TextView pct = new TextView(activity);
            pct.setTextSize(10f);
            row.addView(pct);

            slots[i] = new SlotRow();
            slots[i].name = name;
            slots[i].bar = bar;
            slots[i].pct = pct;

            root.addView(row);
        }

        root.setOnTouchListener(new View.OnTouchListener() {
            private int initX, initY;
            private float touchX, touchY;
            private boolean dragging = false;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
                if (mgr.isOverlayLocked(ModIds.ARMOR_HUD)) return false;
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        initX = wmParams.x;
                        initY = wmParams.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - touchX;
                        float dy = e.getRawY() - touchY;
                        if (Math.abs(dx) > 4 || Math.abs(dy) > 4) dragging = true;
                        if (dragging && wmParams != null) {
                            wmParams.x = Math.max(0, Math.round(initX + dx));
                            wmParams.y = Math.max(0, Math.round(initY + dy));
                            try {
                                windowManager.updateViewLayout(root, wmParams);
                            } catch (Exception ignored) {
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (dragging && wmParams != null) {
                            mgr.setOverlayPosition(ModIds.ARMOR_HUD, wmParams.x, wmParams.y);
                        }
                        return true;
                }
                return false;
            }
        });
    }

    public void refreshAppearance() {
        if (root == null) return;
        InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
        int mode = mgr.getModInt(ModIds.ARMOR_HUD, "armor_mode", 0); // 0 = Bar, 1 = Percentage
        int opacity = mgr.getOverlayOpacity(ModIds.ARMOR_HUD);
        int sizeDp = mgr.getOverlayButtonSize(ModIds.ARMOR_HUD);
        float scale = Math.max(0.75f, Math.min(1.6f, sizeDp / 56f));

        activity.runOnUiThread(() -> {
            if (root == null) return;
            root.setAlpha(Math.max(0.15f, Math.min(1f, opacity / 100f)));
            root.setScaleX(scale);
            root.setScaleY(scale);

            for (int i = 0; i < 4; i++) {
                SlotRow s = slots[i];
                if (s == null) continue;
                int pct = DEFAULT_PCT[i];
                int color = durabilityColor(pct);
                s.pct.setText(pct + "%");
                s.pct.setTextColor(color);
                s.bar.getProgressDrawable().setColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
                s.bar.setProgress(pct);
                s.bar.setVisibility(mode == 0 ? View.VISIBLE : View.GONE);
                s.pct.setVisibility(mode == 1 ? View.VISIBLE : View.VISIBLE);
            }
        });
    }

    public static int durabilityColor(int pct) {
        if (pct > 60) return Color.parseColor("#22C55E"); // Green
        if (pct >= 25) return Color.parseColor("#F97316"); // Orange
        return Color.parseColor("#EF4444"); // Red
    }

    public void hide() {
        if (!isShowing || root == null) return;
        activity.runOnUiThread(() -> {
            try {
                if (root != null && root.isAttachedToWindow()) {
                    windowManager.removeView(root);
                }
            } catch (Exception ignored) {
            }
            root = null;
            isShowing = false;
        });
    }

    public void setVisibility(int visibility) {
        if (root != null) {
            activity.runOnUiThread(() -> {
                if (root != null) root.setVisibility(visibility);
            });
        }
    }

    public void setPosition(int x, int y) {
        if (wmParams != null && root != null && root.isAttachedToWindow()) {
            wmParams.x = Math.max(0, x);
            wmParams.y = Math.max(0, y);
            try {
                windowManager.updateViewLayout(root, wmParams);
            } catch (Exception ignored) {
            }
        }
    }

    private int dp(float v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
