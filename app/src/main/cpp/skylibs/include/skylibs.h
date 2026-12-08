#pragma once

#include <cstdint>
#include <string>

namespace skylibs {

// Native modules owned by SkyLibs. The numeric values are part of the JNI contract
// (SkyLibsNative.java) and must not be reordered.
enum ModuleId : int {
    MODULE_UNCAP_FPS = 0,
    MODULE_MOTION_BLUR = 1,
    MODULE_NO_HURT_CAM = 2,
    MODULE_PARTICLE_OPTIMIZER = 3,
    MODULE_FULLBRIGHT = 4,
    MODULE_COUNT = 5
};

// Hook bits reported by skynox_mods.cpp. Kept in sync with
// CompatibilityRegistry.HOOK_* on the Java side.
enum HookMask : uint32_t {
    HOOK_EGL_SWAP = 1u << 0,
    HOOK_CAMERA_SHAKE = 1u << 1,
    HOOK_ARMOR_HUD = 1u << 2,
    HOOK_HUD_EFFECTS = 1u << 3,
    HOOK_NAMETAG = 1u << 4,
    HOOK_LEVEL_CAMERA = 1u << 5,
    HOOK_PARTICLE_ENGINE = 1u << 6,
    HOOK_FOG_MANAGER = 1u << 7
};

// Capability bits published to Java. These describe what SkyLibs can actually do
// in the current process, never what it merely would like to support.
enum Capability : uint32_t {
    CAP_INITIALIZED = 1u << 0,
    CAP_EGL_HOOK = 1u << 1,
    CAP_RENDERER_INFO = 1u << 2,
    CAP_POST_FX = 1u << 3,
    CAP_LEVEL_CAMERA = 1u << 4
};

struct FrameState {
    int viewportX = 0;
    int viewportY = 0;
    int viewportWidth = 0;
    int viewportHeight = 0;
    bool inWorld = false;
    bool motionBlur = false;
    float motionBlurStrength = 0.0f;  // 0.0..1.0, already user-scaled
    bool fullbright = false;
    float fullbrightStrength = 0.0f;  // 0.0..1.0
    float cameraDelta = -1.0f;        // blocks since previous frame; <0 = unavailable
    float frameDeltaMs = 16.67f;
};

// Lifecycle -----------------------------------------------------------------
bool init(int androidApiLevel, const std::string& minecraftVersion);
void shutdown();
bool isInitialized();
int androidApiLevel();
const std::string& minecraftVersion();
bool isVersionAtLeast(const std::string& version, const std::string& target);

// Hooks / capabilities ------------------------------------------------------
void setHookStatus(uint32_t mask);
uint32_t hookStatus();
uint32_t capabilities();

// Gameplay lifecycle --------------------------------------------------------
void setInWorld(bool inWorld);
bool isInWorld();

// Module registry -----------------------------------------------------------
bool setModuleEnabled(ModuleId id, bool enabled);
bool isModuleEnabled(ModuleId id);
bool moduleSupported(ModuleId id, std::string* reason);
void setModuleFloat(ModuleId id, float value);
float moduleFloat(ModuleId id);

// Error reporting -----------------------------------------------------------
void setLastError(const std::string& message);
const std::string& lastError();
void clearLastError();

// Renderer information is captured on the render thread, because GL calls from
// the UI thread have no current context.
void captureRendererInfo();
std::string rendererInfo();
bool rendererInfoCaptured();

// Shader compatibility used by the Java ShaderManager.
//   kind 0 = Bedrock RenderDragon material pack (.material.bin)
//   kind 1 = Java Edition OptiFine/Iris GLSL pack
// Returns false for formats the current renderer cannot load.
bool isShaderKindSupported(int kind);
int shaderTier();  // 0 = unknown, 1 = GLES2, 2 = GLES3.0, 3 = GLES3.1, 4 = GLES3.2+

// Post-processing pipeline --------------------------------------------------
class PostProcessor {
public:
    void apply(const FrameState& state);
    void reset();
    bool hasError() const;
    const std::string& error() const;

private:
    bool ensureProgram();
    bool ensureTextures(int width, int height);

    unsigned int program_ = 0;
    unsigned int vertexShader_ = 0;
    unsigned int fragmentShader_ = 0;
    unsigned int textures_[2] = {0, 0};
    int uniformCurrent_ = -1;
    int uniformPrevious_ = -1;
    int uniformUsePrevious_ = -1;
    int uniformMix_ = -1;
    int uniformGamma_ = -1;
    int uniformBrightness_ = -1;
    int uniformTexel_ = -1;
    int attributePosition_ = -1;
    int currentIndex_ = 0;
    int width_ = 0;
    int height_ = 0;
    bool hasPrevious_ = false;
    bool failed_ = false;
    float smoothedMix_ = 0.0f;
    std::string error_;
};

PostProcessor& postProcessor();

}  // namespace skylibs
