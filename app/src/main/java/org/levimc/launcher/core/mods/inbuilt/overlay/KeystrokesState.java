package org.levimc.launcher.core.mods.inbuilt.overlay;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks physical key states for the Keystrokes HUD. Only events that actually reach the
 * launcher activity are tracked; on-screen Minecraft controls are drawn by the game itself and
 * are not synthesised here.
 */
public final class KeystrokesState {
    private static final Set<Integer> TRACKED = new HashSet<>(Arrays.asList(
            android.view.KeyEvent.KEYCODE_W,
            android.view.KeyEvent.KEYCODE_A,
            android.view.KeyEvent.KEYCODE_S,
            android.view.KeyEvent.KEYCODE_D,
            android.view.KeyEvent.KEYCODE_SPACE,
            android.view.KeyEvent.KEYCODE_SHIFT_LEFT,
            android.view.KeyEvent.KEYCODE_SHIFT_RIGHT,
            android.view.KeyEvent.KEYCODE_CTRL_LEFT,
            android.view.KeyEvent.KEYCODE_CTRL_RIGHT));

    private static final Set<Integer> pressed = ConcurrentHashMap.newKeySet();

    private KeystrokesState() {
    }

    public static void onKeyEvent(int keyCode, boolean down) {
        if (!TRACKED.contains(keyCode)) return;
        if (down) pressed.add(keyCode);
        else pressed.remove(keyCode);
    }

    public static boolean isPressed(int keyCode) {
        if (!TRACKED.contains(keyCode)) return false;
        if (pressed.contains(keyCode)) return true;
        if (keyCode == android.view.KeyEvent.KEYCODE_SHIFT_LEFT) {
            return pressed.contains(android.view.KeyEvent.KEYCODE_SHIFT_RIGHT);
        }
        if (keyCode == android.view.KeyEvent.KEYCODE_CTRL_LEFT) {
            return pressed.contains(android.view.KeyEvent.KEYCODE_CTRL_RIGHT);
        }
        return false;
    }

    public static void reset() {
        pressed.clear();
    }

    public static String snapshotKey() {
        int[] keys = {
                android.view.KeyEvent.KEYCODE_W,
                android.view.KeyEvent.KEYCODE_A,
                android.view.KeyEvent.KEYCODE_S,
                android.view.KeyEvent.KEYCODE_D,
                android.view.KeyEvent.KEYCODE_SPACE,
                android.view.KeyEvent.KEYCODE_SHIFT_LEFT,
                android.view.KeyEvent.KEYCODE_CTRL_LEFT
        };
        StringBuilder builder = new StringBuilder(keys.length);
        for (int key : keys) {
            builder.append(isPressed(key) ? '1' : '0');
        }
        return builder.toString();
    }
}
