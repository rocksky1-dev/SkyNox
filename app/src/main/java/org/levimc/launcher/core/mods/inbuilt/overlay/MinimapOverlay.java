package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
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

import java.util.ArrayDeque;
import java.util.Locale;

public class MinimapOverlay {
    private static final int UPDATE_INTERVAL_MS = 100;
    private static final float DRAG_THRESHOLD = 10f;

    private final Activity activity;
    private final WindowManager windowManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private LinearLayout rootView;
    private MinimapRadarView radarView;
    private TextView coordText;
    private WindowManager.LayoutParams wmParams;
    private boolean isShowing = false;
    private boolean runtimeActive = true;
    private boolean updatesRunning = false;
    private Runnable pendingShowRunnable;
    private float initialX, initialY, initialTouchX, initialTouchY;
    private boolean isDragging = false;
    private boolean isLocked = false;

    private final float[] camPos = new float[3];
    private final ArrayDeque<float[]> trail = new ArrayDeque<>();
    private float lastX = 0f, lastZ = 0f;
    private float headingRad = 0f;
    private boolean hasPrev = false;

    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (!updatesRunning || !isShowing) {
                updatesRunning = false;
                return;
            }
            updateRadar();
            handler.postDelayed(this, UPDATE_INTERVAL_MS);
        }
    };

    public MinimapOverlay(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Activity.WINDOW_SERVICE);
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
        try {
            rootView = new LinearLayout(activity);
            rootView.setOrientation(LinearLayout.VERTICAL);
            rootView.setGravity(Gravity.CENTER_HORIZONTAL);
            int pad = dp(6);
            rootView.setPadding(pad, pad, pad, pad);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.argb(200, 14, 9, 34));
            bg.setCornerRadius(dp(14));
            bg.setStroke(dp(1), Color.argb(210, 139, 92, 246));
            rootView.setBackground(bg);

            radarView = new MinimapRadarView(activity);
            int mapPx = dp(112);
            rootView.addView(radarView, new LinearLayout.LayoutParams(mapPx, mapPx));

            coordText = new TextView(activity);
            coordText.setTextColor(Color.rgb(186, 230, 253));
            coordText.setTextSize(10f);
            coordText.setGravity(Gravity.CENTER);
            coordText.setPadding(0, dp(4), 0, 0);
            coordText.setText("X 0  Y 64  Z 0");
            rootView.addView(coordText);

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
            rootView.setOnTouchListener(this::handleTouch);
            rootView.setVisibility(View.GONE);
            windowManager.addView(rootView, wmParams);
            isShowing = true;
            syncUpdates();
            applyOpacity();
            updateLockState();
            applySize();
            updatePosition(wmParams.x, wmParams.y);
            InbuiltOverlayManager mgr = InbuiltOverlayManager.getInstance();
            if (mgr != null) mgr.refreshRuntimeVisibility();
        } catch (Exception ignored) {}
    }

    private void updateRadar() {
        if (!isShowing || radarView == null) return;
        if (SkyNoxNative.getCameraPos(camPos)) {
            float x = camPos[0];
            float y = camPos[1];
            float z = camPos[2];
            if (hasPrev) {
                float dx = x - lastX;
                float dz = z - lastZ;
                if (dx * dx + dz * dz > 0.04f) {
                    headingRad = (float) Math.atan2(dx, -dz);
                    trail.addLast(new float[]{x, z});
                    if (trail.size() > 48) trail.removeFirst();
                    lastX = x;
                    lastZ = z;
                }
            } else {
                hasPrev = true;
                lastX = x;
                lastZ = z;
                trail.addLast(new float[]{x, z});
            }
            radarView.setState(x, z, headingRad, trail);
            int cx = (int) Math.floor(x) >> 4;
            int cz = (int) Math.floor(z) >> 4;
            coordText.setText(String.format(Locale.US, "%.0f, %.0f, %.0f  [%d,%d]", x, y, z, cx, cz));
        } else {
            coordText.setText("Waiting for world...");
        }
    }

    private boolean handleTouch(View v, MotionEvent event) {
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
                if (!isDragging && (dx * dx + dy * dy) > DRAG_THRESHOLD * DRAG_THRESHOLD) isDragging = true;
                if (isDragging) updatePosition((int) (initialX + dx), (int) (initialY + dy));
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (isDragging) {
                    InbuiltModManager.getInstance(activity).setOverlayPosition(ModIds.MINIMAP, wmParams.x, wmParams.y);
                }
                isDragging = false;
                return true;
        }
        return false;
    }

    private void syncUpdates() {
        boolean shouldRun = isShowing && runtimeActive;
        if (shouldRun && !updatesRunning) {
            updatesRunning = true;
            handler.post(updateRunnable);
        } else if (!shouldRun && updatesRunning) {
            updatesRunning = false;
            handler.removeCallbacks(updateRunnable);
        }
    }

    public void setVisibility(int visibility) {
        runtimeActive = visibility == View.VISIBLE;
        if (rootView != null) rootView.setVisibility(visibility);
        syncUpdates();
    }

    public void updatePosition(int x, int y) {
        if (wmParams == null || rootView == null) return;
        wmParams.x = x;
        wmParams.y = y;
        try { windowManager.updateViewLayout(rootView, wmParams); } catch (Exception ignored) {}
    }

    public void applyOpacity() {
        if (rootView == null) return;
        int op = InbuiltModManager.getInstance(activity).getOverlayOpacity(ModIds.MINIMAP);
        rootView.setAlpha(Math.max(0.2f, Math.min(1f, op / 100f)));
    }

    public void applySize() {
        if (radarView == null) return;
        int size = InbuiltModManager.getInstance(activity).getOverlaySize(ModIds.MINIMAP);
        float scale = Math.max(0.75f, Math.min(1.6f, size / 100f));
        int px = (int) (dp(112) * scale);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) radarView.getLayoutParams();
        lp.width = px;
        lp.height = px;
        radarView.setLayoutParams(lp);
    }

    public void updateLockState() {
        isLocked = InbuiltModManager.getInstance(activity).isOverlayLocked(ModIds.MINIMAP);
    }

    public void hide() {
        if (pendingShowRunnable != null) {
            handler.removeCallbacks(pendingShowRunnable);
            pendingShowRunnable = null;
        }
        updatesRunning = false;
        handler.removeCallbacks(updateRunnable);
        if (isShowing && rootView != null) {
            try { windowManager.removeView(rootView); } catch (Exception ignored) {}
        }
        rootView = null;
        isShowing = false;
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }

    private static final class MinimapRadarView extends View {
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint chunkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arrowPath = new Path();
        private final RectF clipRect = new RectF();
        private float playerX, playerZ, heading;
        private ArrayDeque<float[]> trailRef;

        MinimapRadarView(Context ctx) {
            super(ctx);
            gridPaint.setColor(Color.argb(45, 139, 92, 246));
            gridPaint.setStrokeWidth(1.5f);
            chunkPaint.setColor(Color.argb(115, 59, 130, 246));
            chunkPaint.setStrokeWidth(2.5f);
            trailPaint.setColor(Color.argb(190, 56, 189, 248));
            trailPaint.setStrokeWidth(3f);
            trailPaint.setStyle(Paint.Style.STROKE);
            arrowPaint.setColor(Color.rgb(244, 244, 255));
            arrowPaint.setStyle(Paint.Style.FILL);
            textPaint.setColor(Color.argb(190, 196, 181, 253));
            textPaint.setTextSize(22f);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        void setState(float x, float z, float headingRad, ArrayDeque<float[]> trail) {
            this.playerX = x;
            this.playerZ = z;
            this.heading = headingRad;
            this.trailRef = trail;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float pxPerBlock = w / 48f; // 48x48 blocks visible

            clipRect.set(0, 0, w, h);
            canvas.save();
            Path clip = new Path();
            clip.addRoundRect(clipRect, 18f, 18f, Path.Direction.CW);
            canvas.clipPath(clip);
            canvas.drawColor(Color.argb(180, 9, 6, 24));

            // 8-block minor grid & 16-block chunk grid
            int minBx = (int) Math.floor(playerX - 24);
            int maxBx = (int) Math.ceil(playerX + 24);
            for (int bx = minBx; bx <= maxBx; bx++) {
                if ((bx & 7) == 0) {
                    float sx = cx + (bx - playerX) * pxPerBlock;
                    canvas.drawLine(sx, 0, sx, h, (bx & 15) == 0 ? chunkPaint : gridPaint);
                }
            }
            int minBz = (int) Math.floor(playerZ - 24);
            int maxBz = (int) Math.ceil(playerZ + 24);
            for (int bz = minBz; bz <= maxBz; bz++) {
                if ((bz & 7) == 0) {
                    float sy = cy + (bz - playerZ) * pxPerBlock;
                    canvas.drawLine(0, sy, w, sy, (bz & 15) == 0 ? chunkPaint : gridPaint);
                }
            }

            // Movement trail
            if (trailRef != null && trailRef.size() > 1) {
                Path tp = new Path();
                boolean first = true;
                for (float[] pt : trailRef) {
                    float sx = cx + (pt[0] - playerX) * pxPerBlock;
                    float sy = cy + (pt[1] - playerZ) * pxPerBlock;
                    if (first) { tp.moveTo(sx, sy); first = false; }
                    else tp.lineTo(sx, sy);
                }
                canvas.drawPath(tp, trailPaint);
            }

            // Compass N indicator
            canvas.drawText("N", cx, 22f, textPaint);

            // Center player arrow
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate((float) Math.toDegrees(heading));
            arrowPath.reset();
            arrowPath.moveTo(0f, -11f);
            arrowPath.lineTo(8f, 9f);
            arrowPath.lineTo(0f, 4f);
            arrowPath.lineTo(-8f, 9f);
            arrowPath.close();
            canvas.drawPath(arrowPath, arrowPaint);
            canvas.restore();

            canvas.restore();
        }
    }
}
