package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

/**
 * SkyNox Custom Crosshair — replaces vanilla crosshair (via SkyNox Default Resource Pack)
 * with 12 customizable crosshair shapes, Centered Crosshair lock, custom color, size, gap,
 * thickness, and outline.
 */
public class CustomCrosshairOverlay {
    public static final String[] STYLE_NAMES = {
            "Plus (+)", "Dot (•)", "Cross (X)", "Circle (○)",
            "T-Shape (⊤)", "Chevron (^)", "Diamond (◇)", "Square (□)",
            "Brackets ([ ])", "SkyNox Star (✦)", "Hollow Cross", "Dynamic Gap"
    };

    private static final int[] COLOR_PRESETS = {
            0xFFFFFFFF, // White
            0xFFA855F7, // SkyNox Purple
            0xFF38BDF8, // Cyan
            0xFF22C55E, // Green
            0xFFEF4444, // Red
            0xFFFACC15, // Gold
            0xFFF472B6  // Pink
    };

    private final Activity activity;
    private final WindowManager windowManager;
    private CrosshairView view;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;

    public CustomCrosshairOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
    }

    public void show() {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        activity.runOnUiThread(() -> {
            if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
            view = new CrosshairView(activity);
            wmParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
            );
            wmParams.gravity = Gravity.CENTER;
            wmParams.x = 0;
            wmParams.y = 0;
            try {
                windowManager.addView(view, wmParams);
                isShowing = true;
                refreshAppearance();
            } catch (Exception ignored) {
            }
        });
    }

    public void hide() {
        if (!isShowing || view == null) return;
        activity.runOnUiThread(() -> {
            try {
                if (view != null && view.isAttachedToWindow()) {
                    windowManager.removeView(view);
                }
            } catch (Exception ignored) {
            }
            view = null;
            isShowing = false;
        });
    }

    public void setVisibility(int visibility) {
        if (view != null) {
            activity.runOnUiThread(() -> {
                if (view != null) view.setVisibility(visibility);
            });
        }
    }

    public void refreshAppearance() {
        if (view == null) return;
        InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
        int sizeDp = mgr.getModInt(ModIds.CUSTOM_CROSSHAIR, "crosshair_size", 18);
        int thickness = mgr.getModInt(ModIds.CUSTOM_CROSSHAIR, "crosshair_thickness", 2);
        int gap = mgr.getModInt(ModIds.CUSTOM_CROSSHAIR, "crosshair_gap", 3);
        int style = mgr.getModInt(ModIds.CUSTOM_CROSSHAIR, "crosshair_style", 0);
        int colorIdx = mgr.getModInt(ModIds.CUSTOM_CROSSHAIR, "crosshair_color", 0);
        boolean outline = mgr.getModBool(ModIds.CUSTOM_CROSSHAIR, "crosshair_outline", true);
        boolean centered = mgr.getModBool(ModIds.CUSTOM_CROSSHAIR, "crosshair_centered", true);
        int opacity = mgr.getOverlayOpacity(ModIds.CUSTOM_CROSSHAIR);

        int color = COLOR_PRESETS[Math.max(0, Math.min(COLOR_PRESETS.length - 1, colorIdx))];
        activity.runOnUiThread(() -> {
            if (view != null) {
                view.configure(sizeDp, thickness, gap, style, color, outline, centered, opacity);
            }
            if (wmParams != null && view != null && view.isAttachedToWindow()) {
                wmParams.gravity = Gravity.CENTER;
                wmParams.x = 0;
                wmParams.y = centered ? 0 : -dp(12);
                try {
                    windowManager.updateViewLayout(view, wmParams);
                } catch (Exception ignored) {
                }
            }
        });
    }

    private int dp(float v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }

    private static final class CrosshairView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int sizePx;
        private int thicknessPx;
        private int gapPx;
        private int style;
        private int color = Color.WHITE;
        private boolean outline = true;
        private boolean centered = true;
        private int alpha = 255;

        CrosshairView(Context context) {
            super(context);
            configure(18, 2, 3, 0, Color.WHITE, true, true, 100);
        }

        void configure(int sizeDp, int thicknessDp, int gapDp, int style, int color,
                       boolean outline, boolean centered, int opacityPct) {
            float d = getResources().getDisplayMetrics().density;
            this.sizePx = Math.max(Math.round(8 * d), Math.round(sizeDp * d));
            this.thicknessPx = Math.max(2, Math.round(thicknessDp * d));
            this.gapPx = Math.max(0, Math.round(gapDp * d));
            this.style = Math.max(0, Math.min(STYLE_NAMES.length - 1, style));
            this.color = color;
            this.outline = outline;
            this.centered = centered;
            this.alpha = Math.max(25, Math.min(255, Math.round(opacityPct * 2.55f)));
            requestLayout();
            invalidate();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int box = sizePx * 2 + gapPx * 2 + thicknessPx * 4 + 16;
            setMeasuredDimension(box, box);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float r = sizePx * 0.5f;
            float g = gapPx;

            outlinePaint.setColor(Color.argb(Math.min(alpha, 210), 10, 10, 16));
            outlinePaint.setStrokeWidth(thicknessPx + 3f);
            outlinePaint.setStrokeCap(Paint.Cap.ROUND);
            outlinePaint.setStrokeJoin(Paint.Join.ROUND);

            paint.setColor(Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)));
            paint.setStrokeWidth(thicknessPx);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            if (outline) drawShape(canvas, outlinePaint, cx, cy, r, g, true);
            drawShape(canvas, paint, cx, cy, r, g, false);
        }

        private void drawShape(Canvas canvas, Paint p, float cx, float cy, float r, float g, boolean isOutline) {
            p.setStyle(Paint.Style.STROKE);
            switch (style) {
                case 1: // Dot
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(cx, cy, Math.max(2.5f, thicknessPx * 0.9f) + (isOutline ? 1.5f : 0f), p);
                    break;
                case 2: // Cross X
                    canvas.drawLine(cx - r, cy - r, cx - g, cy - g, p);
                    canvas.drawLine(cx + g, cy + g, cx + r, cy + r, p);
                    canvas.drawLine(cx + r, cy - r, cx + g, cy - g, p);
                    canvas.drawLine(cx - g, cy + g, cx - r, cy + r, p);
                    break;
                case 3: // Circle
                    canvas.drawCircle(cx, cy, r, p);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(cx, cy, Math.max(2f, thicknessPx * 0.6f), p);
                    break;
                case 4: // T-Shape
                    canvas.drawLine(cx - r, cy, cx + r, cy, p);
                    canvas.drawLine(cx, cy + g, cx, cy + r, p);
                    break;
                case 5: // Chevron
                    canvas.drawLine(cx - r, cy + r * 0.45f, cx, cy - r * 0.45f, p);
                    canvas.drawLine(cx, cy - r * 0.45f, cx + r, cy + r * 0.45f, p);
                    break;
                case 6: { // Diamond
                    Path d = new Path();
                    d.moveTo(cx, cy - r);
                    d.lineTo(cx + r, cy);
                    d.lineTo(cx, cy + r);
                    d.lineTo(cx - r, cy);
                    d.close();
                    canvas.drawPath(d, p);
                    break;
                }
                case 7: // Square
                    canvas.drawRect(cx - r, cy - r, cx + r, cy + r, p);
                    break;
                case 8: // Brackets [ ]
                    float br = r * 0.85f;
                    canvas.drawLine(cx - br, cy - br, cx - br * 0.45f, cy - br, p);
                    canvas.drawLine(cx - br, cy - br, cx - br, cy + br, p);
                    canvas.drawLine(cx - br, cy + br, cx - br * 0.45f, cy + br, p);
                    canvas.drawLine(cx + br, cy - br, cx + br * 0.45f, cy - br, p);
                    canvas.drawLine(cx + br, cy - br, cx + br, cy + br, p);
                    canvas.drawLine(cx + br, cy + br, cx + br * 0.45f, cy + br, p);
                    break;
                case 9: { // SkyNox Star
                    float s = r * 0.9f;
                    canvas.drawLine(cx, cy - s, cx, cy + s, p);
                    canvas.drawLine(cx - s, cy, cx + s, cy, p);
                    float d = s * 0.6f;
                    canvas.drawLine(cx - d, cy - d, cx + d, cy + d, p);
                    canvas.drawLine(cx + d, cy - d, cx - d, cy + d, p);
                    break;
                }
                case 10: // Hollow Cross
                    canvas.drawRect(cx - r, cy - thicknessPx, cx - g, cy + thicknessPx, p);
                    canvas.drawRect(cx + g, cy - thicknessPx, cx + r, cy + thicknessPx, p);
                    canvas.drawRect(cx - thicknessPx, cy - r, cx + thicknessPx, cy - g, p);
                    canvas.drawRect(cx - thicknessPx, cy + g, cx + thicknessPx, cy + r, p);
                    break;
                case 11: // Dynamic Gap (plus + outer ticks)
                    canvas.drawLine(cx - r - 3, cy, cx - g - 2, cy, p);
                    canvas.drawLine(cx + g + 2, cy, cx + r + 3, cy, p);
                    canvas.drawLine(cx, cy - r - 3, cx, cy - g - 2, p);
                    canvas.drawLine(cx, cy + g + 2, cx, cy + r + 3, p);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(cx, cy, Math.max(1.8f, thicknessPx * 0.55f), p);
                    break;
                case 0: // Plus (+)
                default:
                    canvas.drawLine(cx - r, cy, cx - g, cy, p);
                    canvas.drawLine(cx + g, cy, cx + r, cy, p);
                    canvas.drawLine(cx, cy - r, cx, cy - g, p);
                    canvas.drawLine(cx, cy + g, cx, cy + r, p);
                    break;
            }
        }
    }
}
