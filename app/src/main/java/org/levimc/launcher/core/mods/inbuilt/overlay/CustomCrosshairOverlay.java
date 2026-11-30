package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

public class CustomCrosshairOverlay {
    private final Activity activity;
    private final WindowManager windowManager;
    private CrosshairView view;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;

    public CustomCrosshairOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
    }

    public void show() {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        view = new CrosshairView(activity);
        wmParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        wmParams.gravity = Gravity.CENTER;
        try {
            windowManager.addView(view, wmParams);
            isShowing = true;
        } catch (Exception ignored) {
        }
    }

    public void hide() {
        isShowing = false;
        if (view != null) {
            try { windowManager.removeView(view); } catch (Exception ignored) {}
            view = null;
        }
    }

    public void refreshAppearance() {
        if (view != null) view.invalidate();
    }

    public void setVisibility(int visibility) {
        if (view != null) view.setVisibility(visibility);
    }

    private final class CrosshairView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CrosshairView(Context context) {
            super(context);
            paint.setStrokeCap(Paint.Cap.ROUND);
            outlinePaint.setStrokeCap(Paint.Cap.ROUND);
            outlinePaint.setColor(Color.argb(180, 0, 0, 0));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            InbuiltModManager mgr = InbuiltModManager.getInstance(activity);
            int sizeDp = mgr.getOverlayButtonSize(ModIds.CUSTOM_CROSSHAIR);
            int opacity = mgr.getOverlayOpacity(ModIds.CUSTOM_CROSSHAIR);
            float d = getResources().getDisplayMetrics().density;
            float arm = Math.max(4f, sizeDp * 0.22f) * d;
            float gap = Math.max(2f, sizeDp * 0.06f) * d;
            float stroke = Math.max(1.5f, sizeDp * 0.04f) * d;

            int alpha = Math.max(25, Math.round(255 * (opacity / 100f)));
            paint.setColor(Color.argb(alpha, 168, 85, 247));
            paint.setStrokeWidth(stroke);
            outlinePaint.setStrokeWidth(stroke + 2f * d);
            outlinePaint.setAlpha(Math.min(180, alpha));

            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;

            // Outline + SkyNox Purple/Cyan Crosshair
            canvas.drawLine(cx - arm - gap, cy, cx - gap, cy, outlinePaint);
            canvas.drawLine(cx + gap, cy, cx + arm + gap, cy, outlinePaint);
            canvas.drawLine(cx, cy - arm - gap, cx, cy - gap, outlinePaint);
            canvas.drawLine(cx, cy + gap, cx, cy + arm + gap, outlinePaint);

            canvas.drawLine(cx - arm - gap, cy, cx - gap, cy, paint);
            canvas.drawLine(cx + gap, cy, cx + arm + gap, cy, paint);
            canvas.drawLine(cx, cy - arm - gap, cx, cy - gap, paint);
            canvas.drawLine(cx, cy + gap, cx, cy + arm + gap, paint);

            paint.setColor(Color.argb(alpha, 56, 189, 248));
            canvas.drawCircle(cx, cy, stroke * 0.65f, paint);
        }
    }
}
