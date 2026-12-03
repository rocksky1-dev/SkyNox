package org.levimc.launcher.ui.activities;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import org.levimc.launcher.databinding.ActivitySplashBinding;
import org.levimc.launcher.preloader.PreloaderSignatureRulesManager;
import org.levimc.launcher.util.LauncherStorage;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends BaseActivity {
    private static final long SPLASH_HOLD_MS = 2650L;

    private ActivitySplashBinding binding;
    private AnimatorSet introSet;
    private boolean navigated;
    private final Runnable fadeAndOpen = this::startExitTransition;

    @Override protected boolean shouldSkipNavBar() { return true; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Context app = getApplicationContext();
        new Thread(() -> LauncherStorage.ensureNoMedia(app), "launcher-storage-warmup").start();
        PreloaderSignatureRulesManager.refreshOnLauncherStart(app);

        startLogoAnimation();

        binding.splashRoot.setOnClickListener(v -> navigateToMain());
        binding.splashRoot.postDelayed(fadeAndOpen, SPLASH_HOLD_MS);
    }

    private void startLogoAnimation() {
        ObjectAnimator logoAlpha = ObjectAnimator.ofFloat(binding.splashLogoCard, "alpha", 0f, 1f);
        logoAlpha.setDuration(420L);

        ObjectAnimator logoScaleX = ObjectAnimator.ofFloat(binding.splashLogoCard, "scaleX", 0.55f, 1f);
        logoScaleX.setDuration(820L);
        logoScaleX.setInterpolator(new OvershootInterpolator(1.25f));

        ObjectAnimator logoScaleY = ObjectAnimator.ofFloat(binding.splashLogoCard, "scaleY", 0.55f, 1f);
        logoScaleY.setDuration(820L);
        logoScaleY.setInterpolator(new OvershootInterpolator(1.25f));

        ObjectAnimator glowAlpha = ObjectAnimator.ofFloat(binding.splashGlow, "alpha", 0f, 0.95f);
        glowAlpha.setDuration(750L);

        ObjectAnimator glowPulseX = ObjectAnimator.ofFloat(binding.splashGlow, "scaleX", 0.85f, 1.12f, 0.96f);
        glowPulseX.setDuration(2200L);
        glowPulseX.setInterpolator(new AccelerateDecelerateInterpolator());

        ObjectAnimator glowPulseY = ObjectAnimator.ofFloat(binding.splashGlow, "scaleY", 0.85f, 1.12f, 0.96f);
        glowPulseY.setDuration(2200L);
        glowPulseY.setInterpolator(new AccelerateDecelerateInterpolator());

        float floatPx = -6f * getResources().getDisplayMetrics().density;
        ObjectAnimator floatY = ObjectAnimator.ofFloat(binding.splashLogoCard, "translationY", 0f, floatPx, 0f);
        floatY.setStartDelay(750L);
        floatY.setDuration(1900L);
        floatY.setInterpolator(new AccelerateDecelerateInterpolator());

        introSet = new AnimatorSet();
        introSet.playTogether(logoAlpha, logoScaleX, logoScaleY, glowAlpha, glowPulseX, glowPulseY, floatY);
        introSet.start();
    }

    private void startExitTransition() {
        if (navigated || isFinishing() || isDestroyed()) return;
        binding.splashLogoCard.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f).setDuration(280L).start();
        binding.splashGlow.animate().alpha(0f).setDuration(280L).setListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                navigateToMain();
            }
        }).start();
    }

    @Override protected void onDestroy() {
        binding.splashRoot.removeCallbacks(fadeAndOpen);
        if (introSet != null) {
            introSet.cancel();
        }
        super.onDestroy();
    }

    private void navigateToMain() {
        if (navigated || isFinishing() || isDestroyed()) return;
        navigated = true;
        startActivity(new Intent(this, MainActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
