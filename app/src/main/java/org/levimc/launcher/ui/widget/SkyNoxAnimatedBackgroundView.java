package org.levimc.launcher.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import org.levimc.launcher.R;
import org.levimc.launcher.util.LauncherBackgroundController;

import java.util.Random;

/**
 * Animated Minecraft voxel landscape background with smooth Ken Burns pan/zoom,
 * atmospheric dark-navy/light-blue gradient scrim, and floating glowing sky particles.
 */
public class SkyNoxAnimatedBackgroundView extends View {
    private static final int PARTICLE_COUNT = 26;
    private static final long CYCLE_DURATION_MS = 24_000L;

    private Bitmap backgroundBitmap;
    private final Matrix drawMatrix = new Matrix();
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint scrimPaint = new Paint();
    private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float[] px = new float[PARTICLE_COUNT];
    private final float[] py = new float[PARTICLE_COUNT];
    private final float[] pRadius = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pPhase = new float[PARTICLE_COUNT];
    private final int[] pColor = new int[PARTICLE_COUNT];

    private ValueAnimator animator;
    private float animProgress = 0f;
    private int lastWidth = -1;
    private int lastHeight = -1;

    public SkyNoxAnimatedBackgroundView(Context context) {
        this(context, null);
    }

    public SkyNoxAnimatedBackgroundView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        backgroundBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.bg_minecraft_skynox, opts);

        Random rnd = new Random(20261129L);
        int[] palette = {
                Color.rgb(56, 189, 248),   // Sky Blue
                Color.rgb(125, 211, 252),  // Ice Blue
                Color.rgb(14, 165, 233),   // Cyan Blue
                Color.rgb(186, 230, 253)   // Frost Glow
        };
        float density = context.getResources().getDisplayMetrics().density;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            px[i] = rnd.nextFloat();
            py[i] = rnd.nextFloat();
            pRadius[i] = (1.6f + rnd.nextFloat() * 2.6f) * density;
            pSpeed[i] = 0.08f + rnd.nextFloat() * 0.16f;
            pPhase[i] = rnd.nextFloat() * (float) (Math.PI * 2.0);
            pColor[i] = palette[i % palette.length];
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        if (w != lastWidth || h != lastHeight) {
            lastWidth = w;
            lastHeight = h;
            scrimPaint.setShader(new LinearGradient(
                    0f, 0f, w, h,
                    new int[]{
                            Color.argb(145, 5, 10, 22),
                            Color.argb(120, 8, 20, 42),
                            Color.argb(165, 6, 14, 30)
                    },
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP
            ));
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE && isAttachedToWindow()) {
            startAnimation();
        } else {
            stopAnimation();
        }
    }

    public void startAnimation() {
        if (LauncherBackgroundController.isMinecraftBlocked()) return;
        if (animator != null && animator.isRunning()) return;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(CYCLE_DURATION_MS);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.RESTART);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            if (LauncherBackgroundController.isMinecraftBlocked()) {
                stopAnimation();
                return;
            }
            animProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    public void stopAnimation() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        double angle = animProgress * Math.PI * 2.0;

        if (backgroundBitmap != null && !backgroundBitmap.isRecycled()) {
            float bw = backgroundBitmap.getWidth();
            float bh = backgroundBitmap.getHeight();
            float baseScale = Math.max(w / bw, h / bh);
            // Smooth Ken Burns zoom & gentle pan
            float kenBurnsZoom = 1.06f + 0.05f * (float) Math.sin(angle);
            float scale = baseScale * kenBurnsZoom;
            float scaledW = bw * scale;
            float scaledH = bh * scale;
            float maxOffsetX = Math.max(0f, (scaledW - w) * 0.5f);
            float maxOffsetY = Math.max(0f, (scaledH - h) * 0.5f);
            float dx = (w - scaledW) * 0.5f + maxOffsetX * 0.65f * (float) Math.sin(angle * 0.5 + 0.7);
            float dy = (h - scaledH) * 0.5f + maxOffsetY * 0.65f * (float) Math.cos(angle * 0.5);

            drawMatrix.reset();
            drawMatrix.postScale(scale, scale);
            drawMatrix.postTranslate(dx, dy);
            canvas.drawBitmap(backgroundBitmap, drawMatrix, bitmapPaint);
        } else {
            canvas.drawColor(Color.rgb(7, 11, 20));
        }

        // Atmospheric dark-blue glass readability scrim
        canvas.drawRect(0, 0, w, h, scrimPaint);

        // Floating glowing Minecraft voxel/aurora particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float t = (animProgress * (1f + pSpeed[i] * 4f) + pPhase[i] / 6.283f) % 1f;
            float y = (1f - t) * h;
            float x = px[i] * w + (float) Math.sin(angle * 2.0 + pPhase[i]) * 18f;
            float pulse = 0.45f + 0.55f * (float) Math.sin(angle * 3.0 + pPhase[i]);
            int alpha = Math.max(30, Math.min(200, (int) (175 * pulse)));

            glowPaint.setColor(pColor[i]);
            glowPaint.setAlpha(alpha / 3);
            canvas.drawCircle(x, y, pRadius[i] * 2.6f, glowPaint);

            particlePaint.setColor(pColor[i]);
            particlePaint.setAlpha(alpha);
            float r = pRadius[i];
            // Draw crisp square voxel-style particle
            canvas.drawRect(x - r, y - r, x + r, y + r, particlePaint);
        }
    }
}
