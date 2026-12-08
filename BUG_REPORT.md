# SkyNox BUG_REPORT

**Date:** 2026-12-07
**Scope:** Loading screen redesign, launch-speed work, shader compatibility investigation.
**Rule applied:** no success is claimed without a build or device run. Every status below is honest.

## Open blockers

| ID | Severity | Issue | Status |
|---|---|---|---|
| B1 | Critical | No JDK on PATH (`which java` exit 1, no output) | BLOCKED |
| B2 | Critical | No `adb` / Android device tooling | BLOCKED |
| B3 | Critical | `ANDROID_HOME` / `ANDROID_SDK_ROOT` diagnostics could not execute (safety-classifier outage); no SDK found in known locations | BLOCKED |
| B4 | Critical | `app/src/main/cpp/preloader/` missing | BLOCKED |
| B5 | Critical | `app/src/main/cpp/libHttpClient/` missing | BLOCKED |
| B6 | High | `local.properties`, `app/google-services.json`, `app/libs/discord_partner_sdk.aar` absent | BLOCKED |
| B7 | High | Auto-mode Bash classifier outage prevented installing a toolchain or running Gradle | BLOCKED |
| B8 | Resolved | `load_background.png` added to `app/src/main/assets/load_background.png`; root duplicate removed | Background present; runtime rendering NOT TESTED |
| B9 | Resolved | `Load Screen.png` reference viewed and moved to `docs/loadscreen-reference.png`; layout adapted to it | Reference preserved outside APK; device comparison NOT TESTED |

## Known limitations / risks

1. **Java shader packs (BSL, Complementary Reimagined, Bliss, MakeUp Ultra Fast)** are intentionally marked UNSUPPORTED. RenderDragon cannot load OptiFine/Iris GLSL programs; see `SHADER_COMPATIBILITY.md`. This is a technical limitation, not a bug to “fix” by renaming files.
2. **Armor HUD and Custom Crosshair** are drawn by the bundled SkyNox JSON UI pack (`armor_items` collection / crosshair presets). Config changes are written at runtime preparation and apply after the world/pack UI reloads. They are experimental until device-tested. **Instant in-game on/off is not possible for this pack-rendered HUD**: Bedrock loads JSON UI definitions with the resource pack, so changing `config.json` at runtime cannot redraw an already-loaded UI. A true instant overlay would require reading the player's armor inventory through native game offsets (not present in this repo) and rendering a Java overlay.
3. **Java Hand Swing** is implemented as a real primary-input module: while enabled, its configured activation key sends one primary mouse/attack press+release through the same preloader bridge Pojav Controls uses. In air this produces the game's hand swing; on a block/entity it is a normal attack, so it is not cosmetic-only. A cosmetic animation that cannot attack would require a verified `Player::swing` hook/offset; that is not available for this build. Device behavior is NOT TESTED.
4. **Uncap FPS** writes `gfx_vsync=0` and `gfx_max_framerate=<target>` to `options.txt` and changes the EGL swap interval in-world. If Minecraft still caps at 60, the FPS counter will show the measured cap rather than a fake unlock. Device verification is pending.
4. **Loading screen background** is loaded from assets at runtime; if `load_background.png` is missing, the dark fallback gradient is shown. The reference image `loadscreen.png` is never used as the screen.
5. **Launch timing instrumentation** (`LaunchMetrics`) writes real stage timings to `filesDir/launch_metrics.log`. No timing numbers are reported here because no build/device run happened.
6. **Static compile review only.** New Kotlin/Java/C++ code has not been compiled. Treat compile errors as possible until Gradle is run.
7. **Android safety/compatibility checks** (Play Store validation, version checks, native image guard) were not removed.

## Reproduction notes

- Build attempt: cannot start without JDK/SDK/NDK and the two CMake submodules. CI (`.github/workflows/android.yml`) contains the known-good provisioning steps.
- Loading screen test: `app/src/main/assets/load_background.png` is now present (copied from the user's `Load Background.png`); build and launch to verify runtime decoding. `docs/loadscreen-reference.png` is the design reference; it is not packaged or loaded.
- Shader test: open Mod Menu → Shader Packs. Vanilla must be selected by default; Java presets must show Unsupported with the reason; importing a Bedrock RenderDragon pack must validate and register it.
