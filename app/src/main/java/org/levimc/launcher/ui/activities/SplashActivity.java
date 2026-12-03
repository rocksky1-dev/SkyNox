package org.levimc.launcher.ui.activities;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import org.levimc.launcher.R;
import org.levimc.launcher.databinding.ActivitySplashBinding;
import org.levimc.launcher.preloader.PreloaderSignatureRulesManager;
import org.levimc.launcher.util.LauncherStorage;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends BaseActivity {
    private static final long SPLASH_TIMEOUT_MS = 3400L;

    private ActivitySplashBinding binding;
    private boolean navigated;
    private boolean ready;
    private boolean resumed;
    private boolean videoCompleted;
    private ViewTreeObserver.OnPreDrawListener firstFrame;
    private final Runnable openLauncher = this::navigateToMain;

    @Override protected boolean shouldSkipNavBar() { return true; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Context app = getApplicationContext();
        new Thread(() -> LauncherStorage.ensureNoMedia(app), "launcher-storage-warmup").start();
        PreloaderSignatureRulesManager.refreshOnLauncherStart(app);

        setupSplashVideo();

        binding.splashRoot.setOnClickListener(v -> {
            videoCompleted = true;
            navigateToMain();
        });

        firstFrame = () -> {
            removeFirstFrameListener();
            ready = true;
            if (videoCompleted) {
                binding.getRoot().postOnAnimation(openLauncher);
            }
            return true;
        };
        binding.getRoot().getViewTreeObserver().addOnPreDrawListener(firstFrame);
    }

    private void setupSplashVideo() {
        try {
            Uri videoUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.skynox_splash);
            binding.splashVideoView.setVideoURI(videoUri);
            binding.splashVideoView.setOnPreparedListener(mp -> {
                mp.setVolume(0f, 0f);
                mp.setLooping(false);
                binding.splashVideoView.start();
            });
            binding.splashVideoView.setOnCompletionListener(mp -> {
                videoCompleted = true;
                navigateToMain();
            });
            binding.splashVideoView.setOnErrorListener((mp, what, extra) -> {
                binding.imgFallbackLogo.setVisibility(View.VISIBLE);
                videoCompleted = true;
                navigateToMain();
                return true;
            });
            binding.getRoot().postDelayed(() -> {
                videoCompleted = true;
                navigateToMain();
            }, SPLASH_TIMEOUT_MS);
        } catch (Throwable ignored) {
            binding.imgFallbackLogo.setVisibility(View.VISIBLE);
            videoCompleted = true;
        }
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (!videoCompleted && !binding.splashVideoView.isPlaying()) {
            try {
                binding.splashVideoView.start();
            } catch (Throwable ignored) {
            }
        }
        if (ready && videoCompleted) {
            binding.getRoot().postOnAnimation(openLauncher);
        }
    }

    @Override protected void onPause() {
        resumed = false;
        binding.getRoot().removeCallbacks(openLauncher);
        super.onPause();
    }

    @Override protected void onDestroy() {
        removeFirstFrameListener();
        binding.getRoot().removeCallbacks(openLauncher);
        try {
            binding.splashVideoView.stopPlayback();
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    private void removeFirstFrameListener() {
        if (firstFrame != null && binding.getRoot().getViewTreeObserver().isAlive()) {
            binding.getRoot().getViewTreeObserver().removeOnPreDrawListener(firstFrame);
        }
        firstFrame = null;
    }

    private void navigateToMain() {
        if (!resumed || !ready || !videoCompleted || navigated || isFinishing() || isDestroyed() || !hasWindowFocus()) return;
        navigated = true;
        startActivity(new Intent(this, MainActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && ready && videoCompleted && !navigated) {
            binding.getRoot().postOnAnimation(openLauncher);
        }
    }
}
