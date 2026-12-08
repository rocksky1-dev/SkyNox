#include <jni.h>
#include <EGL/egl.h>
#include <GLES2/gl2.h>
#include <android/log.h>
#include <dlfcn.h>
#include <link.h>
#include <unistd.h>
#include <malloc.h>
#include <sys/resource.h>
#include <cstring>
#include <cstdint>
#include <cmath>
#include <atomic>
#include <chrono>

#include "skylibs/include/skylibs.h"

#define LOG_TAG "SkyNoxMods"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

namespace {
    using HookFn = int(*)(void* target, void* detour, void** original, int priority);
    using EglSwapBuffersFn = EGLBoolean(*)(EGLDisplay dpy, EGLSurface surface);

    // MCPE 1.26.x arm64-v8a VTable-resolved offsets (from mcpe_all_offsets.txt)
    constexpr uintptr_t OFF_CAMERA_SHAKE_TICK    = 0x0c24493c; // 17CameraShakeSystem slot[3]
    constexpr uintptr_t OFF_HUD_ARMOR_RENDER     = 0x09a56358; // 16HudArmorRenderer slot[17]
    constexpr uintptr_t OFF_HUD_EFFECTS_RENDER   = 0x09a1fc38; // 21HudMobEffectsRenderer slot[3]
    constexpr uintptr_t OFF_NAMETAG_RENDER       = 0x09a287bc; // 15NameTagRenderer slot[17]
    constexpr uintptr_t OFF_LEVEL_CAM_UPDATE     = 0x0b7b2064; // 19LevelRendererCamera slot[22]
    constexpr uintptr_t OFF_PARTICLE_ENGINE_TICK = 0x0b0c6fd8; // 14ParticleEngine slot[1]
    constexpr uintptr_t OFF_FOG_CALC_DIST        = 0x0b862740; // 10FogManager slot[0]
    constexpr uintptr_t OFF_CAM_POS_XYZ          = 0x41c;      // LevelRendererCamera + 0x41c

    constexpr uint8_t SIG_CAMERA_SHAKE_TICK[16] = {
        0xff, 0x83, 0x03, 0xd1, 0xfd, 0x7b, 0x08, 0xa9,
        0xfc, 0x6f, 0x09, 0xa9, 0xfa, 0x67, 0x0a, 0xa9
    };
    constexpr uint8_t SIG_HUD_ARMOR_RENDER[16] = {
        0xff, 0x83, 0x01, 0xd1, 0xfd, 0x7b, 0x02, 0xa9,
        0xf8, 0x5f, 0x03, 0xa9, 0xf6, 0x57, 0x04, 0xa9
    };
    constexpr uint8_t SIG_HUD_EFFECTS_RENDER[16] = {
        0xfd, 0x7b, 0xbe, 0xa9, 0xf3, 0x0b, 0x00, 0xf9,
        0xfd, 0x03, 0x00, 0x91, 0x00, 0x05, 0x80, 0x52
    };
    constexpr uint8_t SIG_NAMETAG_RENDER[16] = {
        0xff, 0xc3, 0x05, 0xd1, 0xec, 0x73, 0x00, 0xfd,
        0xeb, 0x2b, 0x0f, 0x6d, 0xe9, 0x23, 0x10, 0x6d
    };
    constexpr uint8_t SIG_LEVEL_CAM_UPDATE[16] = {
        0xff, 0x03, 0x02, 0xd1, 0xe8, 0x1b, 0x00, 0xfd,
        0xfd, 0x7b, 0x04, 0xa9, 0xf8, 0x5f, 0x05, 0xa9
    };
    constexpr uint8_t SIG_PARTICLE_ENGINE_TICK[16] = {
        0xfd, 0x7b, 0xbe, 0xa9, 0xf3, 0x0b, 0x00, 0xf9,
        0xfd, 0x03, 0x00, 0x91, 0xf3, 0x03, 0x00, 0xaa
    };
    constexpr uint8_t SIG_FOG_CALC_DIST[16] = {
        0xfd, 0x7b, 0xbc, 0xa9, 0xf7, 0x0b, 0x00, 0xf9,
        0xf6, 0x57, 0x02, 0xa9, 0xf4, 0x4f, 0x03, 0xa9
    };

    std::atomic<bool> g_hookInstalled{false};
    std::atomic<bool> g_mcpeHooksInstalled{false};
    std::atomic<bool> g_noHurtCam{false};
    std::atomic<bool> g_thirdPersonNametag{false};
    std::atomic<bool> g_particleOptimizer{false};
    std::atomic<bool> g_animationOptimizer{false};
    std::atomic<bool> g_customFogEnabled{false};
    std::atomic<bool> g_freecamEnabled{false};
    std::atomic<float> g_freecamDx{0.0f};
    std::atomic<float> g_freecamDy{0.0f};
    std::atomic<float> g_freecamDz{0.0f};

    std::atomic<float> g_frameTimeMs{0.0f};
    std::atomic<int> g_nativeFps{0};
    std::atomic<int64_t> g_lastHudActiveMs{0};
    std::atomic<int64_t> g_lastPotionActiveMs{0};
    std::atomic<int64_t> g_lastCamUpdateMs{0};
    std::atomic<int64_t> g_gameplaySignalMs{0};
    std::atomic<float> g_camFrameDelta{0.0f};
    std::atomic<int64_t> g_camFrameDeltaAtMs{0};
    std::atomic<float> g_camX{0.0f};
    std::atomic<float> g_camY{64.0f};
    std::atomic<float> g_camZ{0.0f};
    std::atomic<float> g_speedBps{0.0f};
    std::atomic<bool> g_hasCamPos{false};

    // Hook verification status flags
    std::atomic<bool> g_shakeHooked{false};
    std::atomic<bool> g_armorHooked{false};
    std::atomic<bool> g_effectsHooked{false};
    std::atomic<bool> g_nametagHooked{false};
    std::atomic<bool> g_camHooked{false};
    std::atomic<bool> g_particleHooked{false};
    std::atomic<bool> g_fogHooked{false};

    EglSwapBuffersFn g_origEglSwapBuffers = nullptr;
    std::chrono::steady_clock::time_point g_lastSwapTime{};
    bool g_hasLastSwap = false;
    std::atomic<bool> g_uncapApplied{false};
    uint32_t g_uncapReapplyCounter = 0;
    int g_fpsCounter = 0;
    std::chrono::steady_clock::time_point g_fpsWindowStart{};

    float g_prevCamX = 0.0f, g_prevCamY = 64.0f, g_prevCamZ = 0.0f;
    int64_t g_prevCamTimeMs = 0;
    float g_blurPrevX = 0.0f, g_blurPrevY = 64.0f, g_blurPrevZ = 0.0f;
    int64_t g_blurPrevTimeMs = 0;
    uint32_t g_particleFrameCounter = 0;

    // Post-processing (motion blur + fullbright) lives in libskylibs. This file
    // only feeds it frame state; all GL work stays on the render thread.

    static int64_t nowMs() {
        return std::chrono::duration_cast<std::chrono::milliseconds>(
            std::chrono::steady_clock::now().time_since_epoch()
        ).count();
    }

    static bool isInWorldNow() {
        int64_t now = nowMs();
        int64_t signal = g_gameplaySignalMs.load(std::memory_order_relaxed);
        if (signal > 0 && (now - signal) < 2000) {
            // Java's gameplay signal is authoritative while it is fresh. This keeps
            // menus and the home screen off even if a camera callback still fires.
            return skylibs::isInWorld();
        }
        if (skylibs::isInWorld()) return true;
        if (!g_camHooked.load(std::memory_order_relaxed)) return false;
        int64_t lastCam = g_lastCamUpdateMs.load(std::memory_order_relaxed);
        if (lastCam <= 0 || (now - lastCam) >= 500) return false;
        if (g_armorHooked.load(std::memory_order_relaxed)) {
            int64_t lastHud = g_lastHudActiveMs.load(std::memory_order_relaxed);
            return lastHud > 0 && (now - lastHud) < 1000;
        }
        return true;
    }

    static void applyPostFx() {
        if (eglGetCurrentContext() == EGL_NO_CONTEXT) return;

        GLint viewport[4] = {0, 0, 0, 0};
        glGetIntegerv(GL_VIEWPORT, viewport);
        if (viewport[2] <= 64 || viewport[3] <= 64) return;

        // Capture the GL strings on the render thread, where a context is current.
        skylibs::captureRendererInfo();

        float cameraDelta = -1.0f;
        int64_t now = nowMs();
        if (g_camHooked.load(std::memory_order_relaxed) &&
            (now - g_camFrameDeltaAtMs.load(std::memory_order_relaxed)) < 100) {
            cameraDelta = g_camFrameDelta.exchange(0.0f, std::memory_order_relaxed);
        }

        skylibs::FrameState state;
        state.viewportX = viewport[0];
        state.viewportY = viewport[1];
        state.viewportWidth = viewport[2];
        state.viewportHeight = viewport[3];
        state.inWorld = isInWorldNow();
        state.motionBlur = skylibs::isModuleEnabled(skylibs::MODULE_MOTION_BLUR);
        state.motionBlurStrength = skylibs::moduleFloat(skylibs::MODULE_MOTION_BLUR);
        state.fullbright = skylibs::isModuleEnabled(skylibs::MODULE_FULLBRIGHT);
        state.fullbrightStrength = skylibs::moduleFloat(skylibs::MODULE_FULLBRIGHT);
        state.cameraDelta = cameraDelta;
        state.frameDeltaMs = g_frameTimeMs.load(std::memory_order_relaxed);
        skylibs::postProcessor().apply(state);
    }

    EGLBoolean hookEglSwapBuffers(EGLDisplay dpy, EGLSurface surface) {
        auto now = std::chrono::steady_clock::now();
        if (g_hasLastSwap) {
            float dtMs = std::chrono::duration<float, std::milli>(now - g_lastSwapTime).count();
            float prev = g_frameTimeMs.load(std::memory_order_relaxed);
            g_frameTimeMs.store(prev <= 0.0f ? dtMs : (prev * 0.85f + dtMs * 0.15f), std::memory_order_relaxed);
        } else {
            g_hasLastSwap = true;
            g_fpsWindowStart = now;
        }
        g_lastSwapTime = now;

        g_fpsCounter++;
        auto windowMs = std::chrono::duration_cast<std::chrono::milliseconds>(now - g_fpsWindowStart).count();
        if (windowMs >= 500) {
            int fps = static_cast<int>((g_fpsCounter * 1000LL) / windowMs);
            g_nativeFps.store(fps, std::memory_order_relaxed);
            g_fpsCounter = 0;
            g_fpsWindowStart = now;
        }

        // The swap interval is changed only on transitions, and only during gameplay.
        // Menus and the home screen keep the game's own pacing, which removes the
        // launcher-side stutter users saw while browsing the main menu.
        bool uncap = skylibs::isModuleEnabled(skylibs::MODULE_UNCAP_FPS) && isInWorldNow();
        if (dpy != EGL_NO_DISPLAY) {
            if (uncap) {
                if (!g_uncapApplied.load(std::memory_order_relaxed)
                        || (++g_uncapReapplyCounter & 63u) == 0u) {
                    // Some Minecraft builds re-assert their own interval; re-apply
                    // occasionally instead of calling EGL every frame.
                    eglSwapInterval(dpy, 0);
                    g_uncapApplied.store(true, std::memory_order_relaxed);
                }
            } else if (g_uncapApplied.exchange(false, std::memory_order_relaxed)) {
                eglSwapInterval(dpy, 1);
                LOGI("Swap interval restored to 1");
            }
        }

        applyPostFx();

        if (g_origEglSwapBuffers) {
            return g_origEglSwapBuffers(dpy, surface);
        }
        return EGL_TRUE;
    }

    // --- MCPE C++ Hooks ---
    using CameraShakeTickFn = void(*)(void* self, void* registry);
    CameraShakeTickFn g_origCameraShakeTick = nullptr;
    void hookCameraShakeTick(void* self, void* registry) {
        if (g_noHurtCam.load(std::memory_order_relaxed)) {
            return;
        }
        if (g_origCameraShakeTick) g_origCameraShakeTick(self, registry);
    }

    using HudArmorRenderFn = void(*)(void* self, void* renderCtx, void* client, void* owner, int pass, void* a6, void* a7);
    HudArmorRenderFn g_origHudArmorRender = nullptr;
    void hookHudArmorRender(void* self, void* renderCtx, void* client, void* owner, int pass, void* a6, void* a7) {
        g_lastHudActiveMs.store(nowMs(), std::memory_order_relaxed);
        if (g_origHudArmorRender) g_origHudArmorRender(self, renderCtx, client, owner, pass, a6, a7);
    }

    using HudEffectsRenderFn = void(*)(void* self, void* renderCtx, void* client, void* owner, int pass, void* a6, void* a7);
    HudEffectsRenderFn g_origHudEffectsRender = nullptr;
    void hookHudEffectsRender(void* self, void* renderCtx, void* client, void* owner, int pass, void* a6, void* a7) {
        g_lastPotionActiveMs.store(nowMs(), std::memory_order_relaxed);
        if (g_origHudEffectsRender) g_origHudEffectsRender(self, renderCtx, client, owner, pass, a6, a7);
    }

    using NameTagRenderFn = void(*)(void* self, void* renderCtx, void* client, void* owner, int pass, void* a6, void* a7);
    NameTagRenderFn g_origNameTagRender = nullptr;
    void hookNameTagRender(void* self, void* renderCtx, void* client, void* owner, int pass, void* a6, void* a7) {
        if (g_origNameTagRender) g_origNameTagRender(self, renderCtx, client, owner, pass, a6, a7);
    }

    using LevelCamUpdateFn = void(*)(void* self, void* ctx, void* params);
    LevelCamUpdateFn g_origLevelCamUpdate = nullptr;
    void hookLevelCamUpdate(void* self, void* ctx, void* params) {
        if (g_origLevelCamUpdate) g_origLevelCamUpdate(self, ctx, params);
        if (self != nullptr && (reinterpret_cast<uintptr_t>(self) > 0x10000ULL) &&
            ((reinterpret_cast<uintptr_t>(self) & 0x7ULL) == 0)) {
            float* pos = reinterpret_cast<float*>(reinterpret_cast<uintptr_t>(self) + OFF_CAM_POS_XYZ);
            float cx = pos[0], cy = pos[1], cz = pos[2];

            int64_t t = nowMs();
            g_lastCamUpdateMs.store(t, std::memory_order_relaxed);

            // Per-frame camera movement drives motion blur. Large jumps (teleport,
            // dimension change) are ignored so the blur does not smear the whole screen.
            if (g_blurPrevTimeMs > 0) {
                int64_t frameDt = t - g_blurPrevTimeMs;
                if (frameDt > 0 && frameDt < 200) {
                    float frameDx = cx - g_blurPrevX;
                    float frameDy = cy - g_blurPrevY;
                    float frameDz = cz - g_blurPrevZ;
                    float frameDist = std::sqrt(frameDx * frameDx + frameDy * frameDy +
                                                frameDz * frameDz);
                    if (frameDist < 8.0f) {
                        g_camFrameDelta.store(frameDist, std::memory_order_relaxed);
                        g_camFrameDeltaAtMs.store(t, std::memory_order_relaxed);
                    }
                }
            }
            g_blurPrevX = cx;
            g_blurPrevY = cy;
            g_blurPrevZ = cz;
            g_blurPrevTimeMs = t;

            if (g_prevCamTimeMs > 0) {
                int64_t dt = t - g_prevCamTimeMs;
                if (dt >= 50 && dt < 2000) {
                    float dx = cx - g_prevCamX;
                    float dz = cz - g_prevCamZ;
                    float dist = std::sqrt(dx * dx + dz * dz);
                    float bps = (dist * 1000.0f) / static_cast<float>(dt);
                    if (bps < 120.0f) {
                        float prevS = g_speedBps.load(std::memory_order_relaxed);
                        g_speedBps.store(prevS * 0.7f + bps * 0.3f, std::memory_order_relaxed);
                    }
                    g_prevCamX = cx;
                    g_prevCamY = cy;
                    g_prevCamZ = cz;
                    g_prevCamTimeMs = t;
                }
            } else {
                g_prevCamX = cx;
                g_prevCamY = cy;
                g_prevCamZ = cz;
                g_prevCamTimeMs = t;
            }

            if (g_freecamEnabled.load(std::memory_order_relaxed)) {
                pos[0] += g_freecamDx.load(std::memory_order_relaxed);
                pos[1] += g_freecamDy.load(std::memory_order_relaxed);
                pos[2] += g_freecamDz.load(std::memory_order_relaxed);
            }
            g_camX.store(cx, std::memory_order_relaxed);
            g_camY.store(cy, std::memory_order_relaxed);
            g_camZ.store(cz, std::memory_order_relaxed);
            g_hasCamPos.store(true, std::memory_order_relaxed);
        }
    }

    using ParticleTickFn = void(*)(void* self);
    ParticleTickFn g_origParticleTick = nullptr;
    void hookParticleTick(void* self) {
        if (g_particleOptimizer.load(std::memory_order_relaxed)) {
            g_particleFrameCounter++;
            if ((g_particleFrameCounter & 1U) != 0U) {
                return; // Skip odd ticks to cut particle overhead by 50%
            }
        }
        if (g_origParticleTick) g_origParticleTick(self);
    }

    using FogCalcDistFn = void(*)(void* self, void* out, int type, float value);
    FogCalcDistFn g_origFogCalcDist = nullptr;
    void hookFogCalcDist(void* self, void* out, int type, float value) {
        if (g_origFogCalcDist) g_origFogCalcDist(self, out, type, value);
    }

    static uintptr_t findModuleBase(const char* targetName) {
        struct SearchCtx {
            const char* name;
            uintptr_t base;
        } ctx{targetName, 0};

        dl_iterate_phdr([](struct dl_phdr_info* info, size_t, void* data) -> int {
            auto* c = static_cast<SearchCtx*>(data);
            if (info->dlpi_name && std::strstr(info->dlpi_name, c->name)) {
                c->base = static_cast<uintptr_t>(info->dlpi_addr);
                return 1;
            }
            return 0;
        }, &ctx);
        return ctx.base;
    }

    template <typename FnT>
    static bool safeHookMcpe(HookFn hookSym, uintptr_t base, uintptr_t offset,
                             const uint8_t* expectedSig, size_t sigLen,
                             void* detour, FnT* origOut, const char* label) {
        if (!base) return false;
        uintptr_t targetAddr = base + offset;
        const uint8_t* ptr = reinterpret_cast<const uint8_t*>(targetAddr);
        if (std::memcmp(ptr, expectedSig, sigLen) != 0) {
            LOGW("Signature mismatch for %s at 0x%lx - skipping safely", label, static_cast<unsigned long>(offset));
            return false;
        }
        void* orig = nullptr;
        int rc = hookSym(reinterpret_cast<void*>(targetAddr), detour, &orig, 200);
        if (rc == 0 && orig != nullptr) {
            *origOut = reinterpret_cast<FnT>(orig);
            LOGI("Hooked %s at 0x%lx", label, static_cast<unsigned long>(offset));
            return true;
        }
        LOGW("Hook failed for %s (rc=%d)", label, rc);
        return false;
    }

    static uint32_t currentHookMask() {
        uint32_t mask = 0;
        if (g_hookInstalled.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_EGL_SWAP;
        if (g_shakeHooked.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_CAMERA_SHAKE;
        if (g_armorHooked.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_ARMOR_HUD;
        if (g_effectsHooked.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_HUD_EFFECTS;
        if (g_nametagHooked.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_NAMETAG;
        if (g_camHooked.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_LEVEL_CAMERA;
        if (g_particleHooked.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_PARTICLE_ENGINE;
        if (g_fogHooked.load(std::memory_order_relaxed)) mask |= skylibs::HOOK_FOG_MANAGER;
        return mask;
    }

    bool installHooks(const char* minecraftVersion, int sdkInt) {
        skylibs::init(sdkInt, minecraftVersion == nullptr ? std::string() : std::string(minecraftVersion));

        void* preloader = dlopen("libpreloader.so", RTLD_NOLOAD);
        if (!preloader) preloader = dlopen("libpreloader.so", RTLD_NOW);
        if (!preloader) {
            skylibs::setLastError("libpreloader.so is not loaded; native hooks are unavailable");
            skylibs::setHookStatus(0);
            return false;
        }

        auto hookSym = reinterpret_cast<HookFn>(
            dlsym(preloader, "_ZN2pl6memory4hookEPvS1_PS1_NS0_12HookPriorityE")
        );
        if (!hookSym) {
            skylibs::setLastError("preloader hook symbol was not found");
            skylibs::setHookStatus(0);
            return false;
        }

        if (!g_hookInstalled.load(std::memory_order_acquire)) {
            void* eglLib = dlopen("libEGL.so", RTLD_NOLOAD);
            if (!eglLib) eglLib = dlopen("libEGL.so", RTLD_NOW);
            if (eglLib) {
                void* target = dlsym(eglLib, "eglSwapBuffers");
                if (target) {
                    void* orig = nullptr;
                    int rc = hookSym(target, reinterpret_cast<void*>(&hookEglSwapBuffers), &orig, 200);
                    if (rc == 0 && orig != nullptr) {
                        g_origEglSwapBuffers = reinterpret_cast<EglSwapBuffersFn>(orig);
                        g_hookInstalled.store(true, std::memory_order_release);
                        LOGI("Hooked eglSwapBuffers");
                    }
                }
            }
        }

        if (!g_mcpeHooksInstalled.load(std::memory_order_acquire)) {
            uintptr_t mcpeBase = findModuleBase("libminecraftpe.so");
            if (mcpeBase) {
                g_shakeHooked.store(safeHookMcpe(
                    hookSym, mcpeBase, OFF_CAMERA_SHAKE_TICK, SIG_CAMERA_SHAKE_TICK, 16,
                    reinterpret_cast<void*>(&hookCameraShakeTick), &g_origCameraShakeTick, "CameraShakeSystem::tick"
                ), std::memory_order_relaxed);

                g_armorHooked.store(safeHookMcpe(
                    hookSym, mcpeBase, OFF_HUD_ARMOR_RENDER, SIG_HUD_ARMOR_RENDER, 16,
                    reinterpret_cast<void*>(&hookHudArmorRender), &g_origHudArmorRender, "HudArmorRenderer::render"
                ), std::memory_order_relaxed);

                g_effectsHooked.store(safeHookMcpe(
                    hookSym, mcpeBase, OFF_HUD_EFFECTS_RENDER, SIG_HUD_EFFECTS_RENDER, 16,
                    reinterpret_cast<void*>(&hookHudEffectsRender), &g_origHudEffectsRender, "HudMobEffectsRenderer::render"
                ), std::memory_order_relaxed);

                g_nametagHooked.store(safeHookMcpe(
                    hookSym, mcpeBase, OFF_NAMETAG_RENDER, SIG_NAMETAG_RENDER, 16,
                    reinterpret_cast<void*>(&hookNameTagRender), &g_origNameTagRender, "NameTagRenderer::render"
                ), std::memory_order_relaxed);

                g_camHooked.store(safeHookMcpe(
                    hookSym, mcpeBase, OFF_LEVEL_CAM_UPDATE, SIG_LEVEL_CAM_UPDATE, 16,
                    reinterpret_cast<void*>(&hookLevelCamUpdate), &g_origLevelCamUpdate, "LevelRendererCamera::update"
                ), std::memory_order_relaxed);

                g_particleHooked.store(safeHookMcpe(
                    hookSym, mcpeBase, OFF_PARTICLE_ENGINE_TICK, SIG_PARTICLE_ENGINE_TICK, 16,
                    reinterpret_cast<void*>(&hookParticleTick), &g_origParticleTick, "ParticleEngine::tick"
                ), std::memory_order_relaxed);

                g_fogHooked.store(safeHookMcpe(
                    hookSym, mcpeBase, OFF_FOG_CALC_DIST, SIG_FOG_CALC_DIST, 16,
                    reinterpret_cast<void*>(&hookFogCalcDist), &g_origFogCalcDist, "FogManager::calcDist"
                ), std::memory_order_relaxed);

                g_mcpeHooksInstalled.store(true, std::memory_order_release);
            }
        }

        uint32_t mask = currentHookMask();
        skylibs::setHookStatus(mask);
        if (mask == 0) {
            skylibs::setLastError("No native hook could be installed on this Minecraft build");
        } else {
            LOGI("SkyNox hook mask: 0x%x", mask);
        }
        return mask != 0;
    }
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeInitWithVersion(
        JNIEnv* env, jclass, jstring version, jint sdkInt) {
    const char* chars = version == nullptr ? nullptr : env->GetStringUTFChars(version, nullptr);
    bool ready = installHooks(chars, static_cast<int>(sdkInt));
    if (chars != nullptr) env->ReleaseStringUTFChars(version, chars);
    return ready ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeInit(JNIEnv*, jclass) {
    // Report the real result: previously this returned true without installing any hook,
    // which made every SkyNox native feature look available while doing nothing.
    return installHooks("", 0) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetUncapVsync(
        JNIEnv*, jclass, jboolean enabled) {
    bool on = enabled == JNI_TRUE;
    bool ok = skylibs::setModuleEnabled(skylibs::MODULE_UNCAP_FPS, on);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetMotionBlur(
        JNIEnv*, jclass, jboolean enabled, jfloat intensity) {
    float strength = intensity;
    if (strength < 0.05f) strength = 0.05f;
    if (strength > 0.85f) strength = 0.85f;
    skylibs::setModuleFloat(skylibs::MODULE_MOTION_BLUR, strength);
    return skylibs::setModuleEnabled(skylibs::MODULE_MOTION_BLUR, enabled == JNI_TRUE)
            ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetFullbright(
        JNIEnv*, jclass, jboolean enabled, jfloat strength) {
    float value = strength;
    if (value < 0.0f) value = 0.0f;
    if (value > 1.0f) value = 1.0f;
    skylibs::setModuleFloat(skylibs::MODULE_FULLBRIGHT, value);
    return skylibs::setModuleEnabled(skylibs::MODULE_FULLBRIGHT, enabled == JNI_TRUE)
            ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetNoHurtCam(
        JNIEnv*, jclass, jboolean enabled) {
    bool on = enabled == JNI_TRUE;
    bool ok = skylibs::setModuleEnabled(skylibs::MODULE_NO_HURT_CAM, on);
    g_noHurtCam.store(on && ok, std::memory_order_relaxed);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetThirdPersonNametag(JNIEnv*, jclass, jboolean enabled) {
    g_thirdPersonNametag.store(enabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetParticleOptimizer(
        JNIEnv*, jclass, jboolean enabled) {
    bool on = enabled == JNI_TRUE;
    bool ok = skylibs::setModuleEnabled(skylibs::MODULE_PARTICLE_OPTIMIZER, on);
    g_particleOptimizer.store(on && ok, std::memory_order_relaxed);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetAnimationOptimizer(JNIEnv*, jclass, jboolean enabled) {
    g_animationOptimizer.store(enabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetCustomFog(JNIEnv*, jclass, jboolean enabled) {
    g_customFogEnabled.store(enabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetFreecam(JNIEnv*, jclass, jboolean enabled, jfloat dx, jfloat dy, jfloat dz) {
    g_freecamEnabled.store(enabled == JNI_TRUE, std::memory_order_relaxed);
    g_freecamDx.store(dx, std::memory_order_relaxed);
    g_freecamDy.store(dy, std::memory_order_relaxed);
    g_freecamDz.store(dz, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetGameplayActive(
        JNIEnv*, jclass, jboolean active) {
    skylibs::setInWorld(active == JNI_TRUE);
    g_gameplaySignalMs.store(nowMs(), std::memory_order_relaxed);
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeIsGameplayActive(
        JNIEnv*, jclass) {
    return skylibs::isInWorld() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeIsInGameHudActive(JNIEnv*, jclass) {
    if (!g_armorHooked.load(std::memory_order_relaxed)) return JNI_FALSE;
    return (nowMs() - g_lastHudActiveMs.load(std::memory_order_relaxed)) < 600 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeGetCameraPos(JNIEnv* env, jclass, jfloatArray outPos) {
    if (!g_hasCamPos.load(std::memory_order_relaxed) || !outPos) return JNI_FALSE;
    jfloat buf[3] = {
        g_camX.load(std::memory_order_relaxed),
        g_camY.load(std::memory_order_relaxed),
        g_camZ.load(std::memory_order_relaxed)
    };
    env->SetFloatArrayRegion(outPos, 0, 3, buf);
    return JNI_TRUE;
}

JNIEXPORT jfloat JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeGetSpeedBps(JNIEnv*, jclass) {
    return g_speedBps.load(std::memory_order_relaxed);
}

JNIEXPORT jfloat JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeGetFrameTimeMs(JNIEnv*, jclass) {
    return g_frameTimeMs.load(std::memory_order_relaxed);
}

JNIEXPORT jint JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeGetNativeFps(JNIEnv*, jclass) {
    return g_nativeFps.load(std::memory_order_relaxed);
}

JNIEXPORT jint JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeGetHookStatusMask(JNIEnv*, jclass) {
    return static_cast<jint>(currentHookMask());
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeTrimMemory(JNIEnv*, jclass) {
#ifdef M_PURGE
    mallopt(M_PURGE, 0);
#endif
}

}
