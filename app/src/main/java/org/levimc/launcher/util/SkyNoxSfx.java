package org.levimc.launcher.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import org.levimc.launcher.R;

/**
 * Low-latency SoundPool SFX manager for SkyNox Client:
 * - Classic Minecraft-style UI click on launcher Home & Nav buttons
 * - Smooth ascending/descending chime on Mod Menu module toggles
 */
public final class SkyNoxSfx {
    private static SoundPool soundPool;
    private static int clickId;
    private static int modOnId;
    private static int modOffId;
    private static boolean initialized = false;

    private SkyNoxSfx() {}

    public static synchronized void init(Context context) {
        if (initialized || context == null) return;
        try {
            Context app = context.getApplicationContext();
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build();
            clickId = soundPool.load(app, R.raw.sfx_mc_click, 1);
            modOnId = soundPool.load(app, R.raw.sfx_mod_on, 1);
            modOffId = soundPool.load(app, R.raw.sfx_mod_off, 1);
            initialized = true;
        } catch (Throwable ignored) {
        }
    }

    public static void playClick(Context context) {
        init(context);
        if (soundPool != null && clickId != 0) {
            try {
                soundPool.play(clickId, 0.75f, 0.75f, 1, 0, 1.0f);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void playModToggle(Context context, boolean enabled) {
        if (context != null && !org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager.getInstance(context).isToggleSoundsEnabled()) return;
        init(context);
        if (soundPool != null) {
            int id = enabled ? modOnId : modOffId;
            if (id != 0) {
                try {
                    soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f);
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
