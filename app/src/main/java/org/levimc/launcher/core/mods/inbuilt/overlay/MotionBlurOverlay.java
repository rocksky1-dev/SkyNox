package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

/**
 * Hardware-accelerated directional + radial Motion Blur overlay compatible with
 * all Android devices and Minecraft Bedrock 1.26.60+ (RenderDragon & legacy).
 * Driven by device gyroscope/motion sensors with live 0-100% intensity slider.
 */
public class MotionBlurOverlay implements SensorEventListener {
    private final Activity activity;
    private final WindowManager windowManager;
    private final SensorManager sensorManager;
    private final Sensor gyroSensor;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private BlurCanvasView overlayView;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;

    private float intensityPercent = 50f;
    private float velX = 0f;
    private float velY = 0f;
    private float smoothX = 0f;
    private float smoothY = 0f;
    private long lastFrameNs = 0L;

    private final Runnable decayLoop = new Runnable() {
        @Override
        public void run() {
            if (!isShowing || overlayView == null) return;
            long now = System.nanoTime();
            if (lastFrameNs == 0L) lastFrameNs = now;
            lastFrameNs = now;

            smoothX = smoothX * 0.82f + velX * 0.18f;
            smoothY = smoothY * 0.82f + velY * 0.18f;
            velX *= 0.88f;
            velY *= 0.88f;

            overlayView.invalidate();
            handler.postDelayed(this, 16);
        }
    };

    public MotionBlurOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
        this.sensorManager = (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
        this.gyroSensor = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) : null;
    }

    public void show() {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;
        refreshIntensity();

        overlayView = new BlurCanvasView(activity);
        wmParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );
        wmParams.gravity = Gravity.TOP | Gravity.START;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            wmParams.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        try {
            windowManager.addView(overlayView, wmParams);
            isShowing = true;
            if (sensorManager != null && gyroSensor != null) {
                sensorManager.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_GAME);
            }
            handler.post(decayLoop);
        } catch (Exception ignored) {
        }
    }

    public void hide() {
        isShowing = false;
        handler.removeCallbacks(decayLoop);
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (overlayView != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Exception ignored) {
            }
            overlayView = null;
        }
    }

    public void refreshIntensity() {
        int saved = InbuiltModManager.getInstance(activity).getOverlayOpacity(ModIds.MOTION_BLUR);
        intensityPercent = Math.max(0, Math.min(100, saved));
        if (overlayView != null) overlayView.invalidate();
    }

    public void setVisibility(int visibility) {
        if (overlayView != null) {
            overlayView.setVisibility(visibility);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            // Yaw & pitch angular velocity drive directional blur streak
            velX = Math.max(-4f, Math.min(4f, velX + event.values[1] * 0.65f));
            velY = Math.max(-4f, Math.min(4f, velY + event.values[0] * 0.65f));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private final class BlurCanvasView extends View {
        private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint streakPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int lastW = -1, lastH = -1;
        private float lastStrength = -1f;

        BlurCanvasView(Context context) {
            super(context);
            streakPaint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float strength = intensityPercent / 100f;
            if (strength <= 0.01f) return;

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            float speed = (float) Math.hypot(smoothX, smoothY);
            float activeMotion = Math.min(1f, 0.22f + speed * 0.45f);
            float effective = strength * activeMotion;

            if (w != lastW || h != lastH || Math.abs(effective - lastStrength) > 0.01f) {
                lastW = w;
                lastH = h;
                lastStrength = effective;
                int outerAlpha = Math.min(155, Math.round(95 * effective));
                int midAlpha = Math.min(80, Math.round(40 * effective));
                edgePaint.setShader(new RadialGradient(
                        w * 0.5f, h * 0.5f, Math.max(w, h) * 0.65f,
                        new int[]{
                                Color.TRANSPARENT,
                                Color.argb(midAlpha, 12, 16, 36),
                                Color.argb(outerAlpha, 8, 10, 26)
                        },
                        new float[]{0.48f, 0.80f, 1.0f},
                        Shader.TileMode.CLAMP
                ));
            }
            canvas.drawRect(0, 0, w, h, edgePaint);

            // Subtle directional radial motion streaks around screen periphery
            int streakAlpha = Math.min(90, Math.round(55 * strength * (0.35f + speed * 0.5f)));
            if (streakAlpha > 3) {
                float cx = w * 0.5f;
                float cy = h * 0.5f;
                float dx = smoothX * 14f * strength;
                float dy = smoothY * 14f * strength;
                streakPaint.setColor(Color.argb(streakAlpha, 210, 225, 255));
                streakPaint.setStrokeWidth(2.2f * getResources().getDisplayMetrics().density);
                int count = 16;
                for (int i = 0; i < count; i++) {
                    double a = (Math.PI * 2.0 * i) / count;
                    float cos = (float) Math.cos(a);
                    float sin = (float) Math.sin(a);
                    float r1 = Math.min(w, h) * 0.42f;
                    float r2 = Math.max(w, h) * 0.62f;
                    canvas.drawLine(
                            cx + cos * r1, cy + sin * r1,
                            cx + cos * r2 - dx, cy + sin * r2 - dy,
                            streakPaint
                    );
                }
            }
        }
    }
}
