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
    std::atomic<bool> g_uncapVsync{false};
    std::atomic<bool> g_gpuPerfApplied{false};
    std::atomic<bool> g_motionBlurEnabled{false};
    std::atomic<float> g_motionBlurIntensity{0.42f};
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
    int g_fpsCounter = 0;
    std::chrono::steady_clock::time_point g_fpsWindowStart{};

    float g_prevCamX = 0.0f, g_prevCamY = 64.0f, g_prevCamZ = 0.0f;
    int64_t g_prevCamTimeMs = 0;
    uint32_t g_particleFrameCounter = 0;

    // GLES Motion Blur state (used only on render thread)
    GLuint g_blurProg = 0;
    GLuint g_blurTex = 0;
    GLuint g_blurVbo = 0;
    GLint g_blurLocPos = -1;
    GLint g_blurLocTex = -1;
    GLint g_blurLocAlpha = -1;
    int g_blurW = 0;
    int g_blurH = 0;
    bool g_blurHasPrev = false;

    static int64_t nowMs() {
        return std::chrono::duration_cast<std::chrono::milliseconds>(
            std::chrono::steady_clock::now().time_since_epoch()
        ).count();
    }

    static GLuint compileShader(GLenum type, const char* src) {
        GLuint s = glCreateShader(type);
        if (!s) return 0;
        glShaderSource(s, 1, &src, nullptr);
        glCompileShader(s);
        GLint ok = 0;
        glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
        if (!ok) {
            glDeleteShader(s);
            return 0;
        }
        return s;
    }

    static bool ensureBlurResources(int w, int h) {
        if (w <= 0 || h <= 0) return false;
        if (!g_blurProg) {
            const char* vsSrc =
                "attribute vec2 aPos;\n"
                "varying vec2 vUv;\n"
                "void main() {\n"
                "  vUv = aPos * 0.5 + 0.5;\n"
                "  gl_Position = vec4(aPos, 0.0, 1.0);\n"
                "}\n";
            const char* fsSrc =
                "precision mediump float;\n"
                "varying vec2 vUv;\n"
                "uniform sampler2D uTex;\n"
                "uniform float uAlpha;\n"
                "void main() {\n"
                "  vec4 c = texture2D(uTex, vUv);\n"
                "  gl_FragColor = vec4(c.rgb, uAlpha);\n"
                "}\n";
            GLuint vs = compileShader(GL_VERTEX_SHADER, vsSrc);
            GLuint fs = compileShader(GL_FRAGMENT_SHADER, fsSrc);
            if (!vs || !fs) {
                if (vs) glDeleteShader(vs);
                if (fs) glDeleteShader(fs);
                return false;
            }
            g_blurProg = glCreateProgram();
            glAttachShader(g_blurProg, vs);
            glAttachShader(g_blurProg, fs);
            glLinkProgram(g_blurProg);
            glDeleteShader(vs);
            glDeleteShader(fs);
            GLint linked = 0;
            glGetProgramiv(g_blurProg, GL_LINK_STATUS, &linked);
            if (!linked) {
                glDeleteProgram(g_blurProg);
                g_blurProg = 0;
                return false;
            }
            g_blurLocPos = glGetAttribLocation(g_blurProg, "aPos");
            g_blurLocTex = glGetUniformLocation(g_blurProg, "uTex");
            g_blurLocAlpha = glGetUniformLocation(g_blurProg, "uAlpha");
        }
        if (!g_blurVbo) {
            const GLfloat quad[8] = {
                -1.0f, -1.0f,
                 1.0f, -1.0f,
                -1.0f,  1.0f,
                 1.0f,  1.0f
            };
            glGenBuffers(1, &g_blurVbo);
            glBindBuffer(GL_ARRAY_BUFFER, g_blurVbo);
            glBufferData(GL_ARRAY_BUFFER, sizeof(quad), quad, GL_STATIC_DRAW);
        }
        if (!g_blurTex || g_blurW != w || g_blurH != h) {
            if (!g_blurTex) glGenTextures(1, &g_blurTex);
            glBindTexture(GL_TEXTURE_2D, g_blurTex);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, nullptr);
            g_blurW = w;
            g_blurH = h;
            g_blurHasPrev = false;
        }
        return true;
    }

    static void applyMotionBlurPass() {
        if (!g_motionBlurEnabled.load(std::memory_order_relaxed)) {
            g_blurHasPrev = false;
            return;
        }
        if (eglGetCurrentContext() == EGL_NO_CONTEXT) return;

        GLint vp[4] = {0, 0, 0, 0};
        glGetIntegerv(GL_VIEWPORT, vp);
        int w = vp[2];
        int h = vp[3];
        if (w <= 64 || h <= 64) return;

        GLint prevProg = 0, prevVbo = 0, prevTex = 0, prevActiveTex = 0, prevFbo = 0;
        glGetIntegerv(GL_CURRENT_PROGRAM, &prevProg);
        glGetIntegerv(GL_ARRAY_BUFFER_BINDING, &prevVbo);
        glGetIntegerv(GL_ACTIVE_TEXTURE, &prevActiveTex);
        glGetIntegerv(GL_FRAMEBUFFER_BINDING, &prevFbo);
        glActiveTexture(GL_TEXTURE0);
        glGetIntegerv(GL_TEXTURE_BINDING_2D, &prevTex);

        GLboolean wasBlend = glIsEnabled(GL_BLEND);
        GLboolean wasDepth = glIsEnabled(GL_DEPTH_TEST);
        GLboolean wasScissor = glIsEnabled(GL_SCISSOR_TEST);
        GLboolean wasCull = glIsEnabled(GL_CULL_FACE);

        if (prevFbo != 0) {
            glBindFramebuffer(GL_FRAMEBUFFER, 0);
        }

        if (ensureBlurResources(w, h)) {
            if (g_blurHasPrev && g_blurLocPos >= 0) {
                glDisable(GL_DEPTH_TEST);
                glDisable(GL_SCISSOR_TEST);
                glDisable(GL_CULL_FACE);
                glEnable(GL_BLEND);
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

                glUseProgram(g_blurProg);
                glBindTexture(GL_TEXTURE_2D, g_blurTex);
                glUniform1i(g_blurLocTex, 0);
                glUniform1f(g_blurLocAlpha, g_motionBlurIntensity.load(std::memory_order_relaxed));

                glBindBuffer(GL_ARRAY_BUFFER, g_blurVbo);
                glEnableVertexAttribArray(static_cast<GLuint>(g_blurLocPos));
                glVertexAttribPointer(static_cast<GLuint>(g_blurLocPos), 2, GL_FLOAT, GL_FALSE, 0, nullptr);
                glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
                glDisableVertexAttribArray(static_cast<GLuint>(g_blurLocPos));
            }
            glBindTexture(GL_TEXTURE_2D, g_blurTex);
            glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, vp[0], vp[1], w, h);
            g_blurHasPrev = true;
        }

        if (prevFbo != 0) glBindFramebuffer(GL_FRAMEBUFFER, static_cast<GLuint>(prevFbo));
        if (wasBlend) glEnable(GL_BLEND); else glDisable(GL_BLEND);
        if (wasDepth) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST);
        if (wasScissor) glEnable(GL_SCISSOR_TEST); else glDisable(GL_SCISSOR_TEST);
        if (wasCull) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE);
        glUseProgram(static_cast<GLuint>(prevProg));
        glBindBuffer(GL_ARRAY_BUFFER, static_cast<GLuint>(prevVbo));
        glBindTexture(GL_TEXTURE_2D, static_cast<GLuint>(prevTex));
        glActiveTexture(static_cast<GLenum>(prevActiveTex));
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

        bool uncap = g_uncapVsync.load(std::memory_order_relaxed);
        if (uncap) {
            if (dpy != EGL_NO_DISPLAY) {
                eglSwapInterval(dpy, 0);
            }
            if (!g_gpuPerfApplied.exchange(true, std::memory_order_relaxed)) {
                setpriority(PRIO_PROCESS, 0, -10);
                glHint(GL_GENERATE_MIPMAP_HINT, GL_FASTEST);
                LOGI("Uncap FPS GPU/High-Perf mode engaged on render thread");
            }
        } else {
            if (g_gpuPerfApplied.exchange(false, std::memory_order_relaxed)) {
                setpriority(PRIO_PROCESS, 0, 0);
                glHint(GL_GENERATE_MIPMAP_HINT, GL_DONT_CARE);
            }
        }

        applyMotionBlurPass();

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

    bool installHooks() {
        void* preloader = dlopen("libpreloader.so", RTLD_NOLOAD);
        if (!preloader) preloader = dlopen("libpreloader.so", RTLD_NOW);
        if (!preloader) return false;

        auto hookSym = reinterpret_cast<HookFn>(
            dlsym(preloader, "_ZN2pl6memory4hookEPvS1_PS1_NS0_12HookPriorityE")
        );
        if (!hookSym) return false;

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

        return g_hookInstalled.load(std::memory_order_acquire);
    }
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeInit(JNIEnv*, jclass) {
    // Report the real result: previously this returned true without installing any hook,
    // which made every SkyNox native feature look available while doing nothing.
    return installHooks() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetUncapVsync(JNIEnv*, jclass, jboolean enabled) {
    g_uncapVsync.store(enabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetMotionBlur(JNIEnv*, jclass, jboolean enabled, jfloat intensity) {
    g_motionBlurEnabled.store(enabled == JNI_TRUE, std::memory_order_relaxed);
    if (intensity >= 0.05f && intensity <= 0.85f) {
        g_motionBlurIntensity.store(intensity, std::memory_order_relaxed);
    }
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetNoHurtCam(JNIEnv*, jclass, jboolean enabled) {
    g_noHurtCam.store(enabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetThirdPersonNametag(JNIEnv*, jclass, jboolean enabled) {
    g_thirdPersonNametag.store(enabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeSetParticleOptimizer(JNIEnv*, jclass, jboolean enabled) {
    g_particleOptimizer.store(enabled == JNI_TRUE, std::memory_order_relaxed);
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

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeIsInGameHudActive(JNIEnv*, jclass) {
    if (!g_armorHooked.load(std::memory_order_relaxed)) return JNI_TRUE;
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
    int mask = 0;
    if (g_hookInstalled.load(std::memory_order_relaxed)) mask |= 1 << 0;
    if (g_shakeHooked.load(std::memory_order_relaxed))   mask |= 1 << 1;
    if (g_armorHooked.load(std::memory_order_relaxed))   mask |= 1 << 2;
    if (g_effectsHooked.load(std::memory_order_relaxed)) mask |= 1 << 3;
    if (g_nametagHooked.load(std::memory_order_relaxed)) mask |= 1 << 4;
    if (g_camHooked.load(std::memory_order_relaxed))     mask |= 1 << 5;
    if (g_particleHooked.load(std::memory_order_relaxed))mask |= 1 << 6;
    if (g_fogHooked.load(std::memory_order_relaxed))     mask |= 1 << 7;
    return mask;
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyNoxNative_nativeTrimMemory(JNIEnv*, jclass) {
#ifdef M_PURGE
    mallopt(M_PURGE, 0);
#endif
}

}
