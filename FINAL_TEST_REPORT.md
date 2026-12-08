# SkyNox FINAL_TEST_REPORT

**Date:** 2026-12-07
**Environment:** PRoot Debian inside Android; project at `/mnt/sdcard/SkyNox Client`.
**Honesty rule:** a check is PASS only when it actually ran and produced evidence. No build or device test is claimed.

## 1. Environment diagnostics (actual output)

| Command | Actual result |
|---|---|
| `which java` | exit code 1, no stdout → Java is not installed/on PATH |
| `java -version` | BLOCKED at tool level: “auto mode cannot determine the safety of Bash”; no output produced |
| `echo "$ANDROID_HOME"` | BLOCKED at tool level; no output produced |
| `echo "$ANDROID_SDK_ROOT"` | BLOCKED at tool level; no output produced |
| `ls app/src/main/cpp/` | `CMakeLists.txt`, `discord_stub.cpp`, `skylibs`, `skynox_mods.cpp`, `worldtools` |

The `ls` result confirms `preloader/` and `libHttpClient/` are absent.

## 2. Deliverable status

| Area | Status | Evidence / reason |
|---|---|---|
| Loading screen layout redesign | PASS (source-level) | `activity_minecraft_loading.xml` rewritten to match the reference: centered logo/wordmark, status + %, progress, log panel with header, footer brand |
| SkyNox branding + pink accents | PASS (source-level) | `ic_leaf_logo`, `SkyNox` wordmark, `skynox_pink` colors, scrim/log/return drawables |
| Background asset present | PASS (file-level) | `app/src/main/assets/load_background.png` exists (copied from the user's `Load Background.png`); image opened successfully |
| Background rendering in app | NOT TESTED | requires APK/device; loader has downsampling + fallback |
| Reference image not used as screen | PASS (source-level + file-level) | reference moved to `docs/loadscreen-reference.png`; `LoadScreenAssets` only loads `load_background.*` |
| Responsive layout | PASS (source-level) | ConstraintLayout, max width 700dp, 0dp log panel, 20dp/14dp margins |
| Launch progress/log reflect real events | PASS (source-level) | progress from `ProgressListener`; percent label + real `onLog` events + elapsed time |
| Launch timing instrumented | PASS (source-level) | `LaunchMetrics` stages + cold/warm split + `launch_metrics.log` |
| Pack copy moved off critical path | PASS (source-level) | `CompletableFuture` starts `syncContent` during auth; joined with 30s timeout |
| Incremental resource-pack sync | PASS (source-level) | build stamp skips full delete/copy; config/global JSON written only when changed |
| Optional hotbar/gyro work gated | PASS (source-level) | only runs when those modules are enabled |
| Background media shutdown bounded | PASS (source-level) | 250ms timeout instead of `Long.MAX_VALUE` |
| Auth/game-file work parallelized | PASS (source-level) | `GamePackageManager` future runs concurrently with Microsoft account prep |
| FPS option work skipped when irrelevant | PASS (source-level) | early return when module disabled and no originals stored |
| Java shader compatibility | FAIL (technical) | RenderDragon cannot load OptiFine/Iris GLSL; documented in `SHADER_COMPATIBILITY.md` |
| Bedrock RenderDragon pack manager | NOT TESTED | code path exists; no APK/device |
| Vanilla default / restoration | NOT TESTED | code default is Vanilla; no device run |
| Armor HUD / custom crosshair pack UI | NOT TESTED | experimental; requires world/pack reload |
| Java Hand Swing module | PASS (source-level) | Keybind sends one primary input through `PreloaderInput`; real hand swing in air, normal attack on block/entity; device NOT TESTED |
| Build APK | BLOCKED | no JDK/SDK/NDK; submodules/config files missing; classifier outage |
| Gradle tests | BLOCKED | same |
| Gradle lint | BLOCKED | same |
| Actual Minecraft startup timing | NOT TESTED | instrumentation added; no build/device |
| Cold-start vs warm-start measurement | NOT TESTED | classification/writer implemented; no data |
| Memory / CPU during launch | NOT TESTED | no device |
| Native library loading verification | NOT TESTED | no device |
| Crash/failure recovery verification | NOT TESTED | no device |
| Screenshots/recordings | NOT PRODUCED | no build/device |

## 3. What was implemented in this pass

1. **Loading screen**: background ImageView with `load_background.png` decoded from `app/src/main/assets` (downsampled, fallback gradient), centered SkyNox cube logo + white/pink `SkyNox` wordmark, actual status + percent, pink progress bar, dark Launch Log panel with header icon, `+Nms` real event lines, live elapsed time, “Made with ♥ by RockSky1” footer, responsive ConstraintLayout, failure/return state. The `docs/loadscreen-reference.png` file is reference-only and is never loaded.
2. **Launch speed**:
   - `SkyNoxPackInstaller.syncContent` and `registerGlobal` split; content copy runs in a parallel future, global registration happens after the bundled-pack installer to avoid shared-file races.
   - Build-stamp incremental pack copy; config/global JSON writes only when content changes.
   - `GamePackageManager` preparation runs concurrently with Microsoft authentication.
   - Hotbar Slot and gyro pre-work only when those modules are enabled.
   - `LauncherBackgroundController.awaitShutdown()` bounded to 250ms.
   - `FpsLimitController` early-returns when there is nothing to apply or restore.
   - Stage timing via `LaunchMetrics` (cold/warm, per-stage ms, written to `filesDir/launch_metrics.log`).
3. **Shader investigation**: see `SHADER_COMPATIBILITY.md`. Java packs are explicitly unsupported; genuine Bedrock RenderDragon pack import/activation/removal remains; Vanilla is default.
4. **Reports**: `BUG_REPORT.md` and this file generated from actual checks.

## 4. Next verification steps (requires a real build environment)

```bash
# 1) Install JDK 21 + Android SDK platform 36/build-tools 35 + NDK r28c
# 2) Restore native submodules
git clone --depth 1 --recursive https://github.com/LiteLDev/preloader-android app/src/main/cpp/preloader
git clone --depth 1 --recursive https://github.com/microsoft/libHttpClient app/src/main/cpp/libHttpClient
# 3) Add local.properties + google-services.json (never commit secrets)
# 4) Background is already present at app/src/main/assets/load_background.png
# 5) Build
./gradlew assembleDebug
# 6) Install and measure
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -s MinecraftLaunchTrace SkyNoxLaunchMetrics SkyNoxLoadScreen
```

Expected evidence to collect: APK artifact, loading-screen screenshots, `launch_metrics.log` cold/warm runs, logcat native library milestones, shader import/removal behavior, memory/CPU samples during launch.

## 5. Final verdict

**Implementation: source-level complete for the requested loading-screen, launch-profiling/optimization, and shader-compatibility work.**
**Build: BLOCKED.**
**Device tests: NOT TESTED.**
**Do not treat any module or timing as device-verified until the steps above are run.**
