#include "skylibs.h"

#include <android/log.h>
#include <GLES2/gl2.h>

#include <atomic>
#include <cmath>
#include <cstdlib>
#include <cstring>
#include <mutex>
#include <sstream>

#define SKYLIBS_TAG "SkyLibs"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, SKYLIBS_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, SKYLIBS_TAG, __VA_ARGS__)

namespace skylibs {
namespace {

struct ModuleState {
    std::atomic<bool> enabled{false};
    std::atomic<float> value{0.0f};
};

ModuleState g_modules[MODULE_COUNT];

std::atomic<bool> g_initialized{false};
std::atomic<int> g_apiLevel{0};
std::atomic<uint32_t> g_hookStatus{0};
std::atomic<bool> g_inWorld{false};
std::atomic<bool> g_rendererCaptured{false};

std::mutex g_textMutex;
std::string g_minecraftVersion;
std::string g_lastError;
std::string g_rendererInfo;

uint32_t requiredHookFor(ModuleId id) {
    switch (id) {
        case MODULE_UNCAP_FPS:
        case MODULE_MOTION_BLUR:
        case MODULE_FULLBRIGHT:
            return HOOK_EGL_SWAP;
        case MODULE_NO_HURT_CAM:
            return HOOK_CAMERA_SHAKE;
        case MODULE_PARTICLE_OPTIMIZER:
            return HOOK_PARTICLE_ENGINE;
        default:
            return 0;
    }
}

bool validId(ModuleId id) {
    return id >= 0 && id < MODULE_COUNT;
}

// Compares dotted numeric versions ("1.21.130.20" >= "1.21.80"). Non-numeric
// suffixes such as "-beta" are ignored, which matches Bedrock's naming.
int parseComponent(const std::string& value, size_t& index) {
    while (index < value.size() && (value[index] < '0' || value[index] > '9')) {
        if (value[index] == '.') {
            index++;
            return 0;
        }
        index++;
    }
    int result = 0;
    while (index < value.size() && value[index] >= '0' && value[index] <= '9') {
        result = result * 10 + (value[index] - '0');
        index++;
    }
    if (index < value.size() && value[index] == '.') index++;
    return result;
}

void setText(std::string& target, const std::string& value) {
    std::lock_guard<std::mutex> lock(g_textMutex);
    target = value;
}

}  // namespace

bool init(int androidApiLevel, const std::string& minecraftVersion) {
    g_apiLevel.store(androidApiLevel > 0 ? androidApiLevel : 0, std::memory_order_relaxed);
    if (!minecraftVersion.empty()) {
        setText(g_minecraftVersion, minecraftVersion);
    }
    bool firstInit = !g_initialized.exchange(true, std::memory_order_acq_rel);
    if (firstInit) {
        LOGI("SkyLibs initialized (API %d, Minecraft %s)", androidApiLevel,
             minecraftVersion.c_str());
    }
    return true;
}

void shutdown() {
    postProcessor().reset();
    for (int i = 0; i < MODULE_COUNT; i++) {
        g_modules[i].enabled.store(false, std::memory_order_relaxed);
    }
    g_initialized.store(false, std::memory_order_release);
}

bool isInitialized() {
    return g_initialized.load(std::memory_order_acquire);
}

int androidApiLevel() {
    return g_apiLevel.load(std::memory_order_relaxed);
}

const std::string& minecraftVersion() {
    return g_minecraftVersion;
}

bool isVersionAtLeast(const std::string& version, const std::string& target) {
    if (version.empty()) return false;
    if (target.empty()) return true;
    size_t versionIndex = 0;
    size_t targetIndex = 0;
    // Compare enough components for Bedrock versions (4) plus a safety margin.
    for (int i = 0; i < 8; i++) {
        int current = parseComponent(version, versionIndex);
        int required = parseComponent(target, targetIndex);
        if (current != required) return current > required;
        if (versionIndex >= version.size() && targetIndex >= target.size()) break;
    }
    return true;
}

void setHookStatus(uint32_t mask) {
    g_hookStatus.store(mask, std::memory_order_release);
}

uint32_t hookStatus() {
    return g_hookStatus.load(std::memory_order_acquire);
}

uint32_t capabilities() {
    uint32_t caps = 0;
    if (isInitialized()) caps |= CAP_INITIALIZED;
    uint32_t hooks = hookStatus();
    if (hooks & HOOK_EGL_SWAP) caps |= CAP_EGL_HOOK;
    if (hooks & HOOK_LEVEL_CAMERA) caps |= CAP_LEVEL_CAMERA;
    if (rendererInfoCaptured()) caps |= CAP_RENDERER_INFO;
    if ((hooks & HOOK_EGL_SWAP) != 0 && !postProcessor().hasError()) caps |= CAP_POST_FX;
    return caps;
}

void setInWorld(bool inWorld) {
    g_inWorld.store(inWorld, std::memory_order_release);
}

bool isInWorld() {
    return g_inWorld.load(std::memory_order_acquire);
}

bool moduleSupported(ModuleId id, std::string* reason) {
    if (!validId(id)) {
        if (reason) *reason = "Unknown native module id";
        return false;
    }
    if (!isInitialized()) {
        if (reason) *reason = "SkyLibs is not initialized";
        return false;
    }
    uint32_t required = requiredHookFor(id);
    if (required != 0 && (hookStatus() & required) == 0) {
        if (reason) {
            std::ostringstream out;
            out << "Required native hook 0x" << std::hex << required << " was not installed";
            *reason = out.str();
        }
        return false;
    }
    if (reason) reason->clear();
    return true;
}

bool setModuleEnabled(ModuleId id, bool enabled) {
    if (!validId(id)) {
        setLastError("Unknown native module id");
        return false;
    }
    if (enabled) {
        std::string reason;
        if (!moduleSupported(id, &reason)) {
            setLastError(reason.empty() ? "Module is not supported on this build" : reason);
            g_modules[id].enabled.store(false, std::memory_order_release);
            return false;
        }
    }
    g_modules[id].enabled.store(enabled, std::memory_order_release);
    if (enabled) clearLastError();
    return true;
}

bool isModuleEnabled(ModuleId id) {
    if (!validId(id)) return false;
    return g_modules[id].enabled.load(std::memory_order_acquire);
}

void setModuleFloat(ModuleId id, float value) {
    if (!validId(id)) return;
    if (!std::isfinite(value)) return;
    if (value < 0.0f) value = 0.0f;
    if (value > 1.0f) value = 1.0f;
    g_modules[id].value.store(value, std::memory_order_release);
}

float moduleFloat(ModuleId id) {
    if (!validId(id)) return 0.0f;
    return g_modules[id].value.load(std::memory_order_acquire);
}

void setLastError(const std::string& message) {
    setText(g_lastError, message);
    if (!message.empty()) LOGW("%s", message.c_str());
}

const std::string& lastError() {
    return g_lastError;
}

void clearLastError() {
    setText(g_lastError, std::string());
}

void captureRendererInfo() {
    if (g_rendererCaptured.load(std::memory_order_acquire)) return;
    const GLubyte* version = glGetString(GL_VERSION);
    const GLubyte* renderer = glGetString(GL_RENDERER);
    const GLubyte* vendor = glGetString(GL_VENDOR);
    if (version == nullptr && renderer == nullptr) return;
    std::ostringstream out;
    out << (version ? reinterpret_cast<const char*>(version) : "GLES ?");
    out << " | " << (renderer ? reinterpret_cast<const char*>(renderer) : "unknown GPU");
    out << " | " << (vendor ? reinterpret_cast<const char*>(vendor) : "unknown vendor");
    {
        std::lock_guard<std::mutex> lock(g_textMutex);
        g_rendererInfo = out.str();
    }
    g_rendererCaptured.store(true, std::memory_order_release);
    LOGI("Renderer: %s", out.str().c_str());
}

std::string rendererInfo() {
    std::lock_guard<std::mutex> lock(g_textMutex);
    return g_rendererInfo;
}

bool rendererInfoCaptured() {
    return g_rendererCaptured.load(std::memory_order_acquire);
}

bool isShaderKindSupported(int kind) {
    if (!isInitialized()) return false;
    // RenderDragon material packs are the only shader format Bedrock's renderer
    // consumes. Java Edition GLSL packs are never loaded by RenderDragon.
    return kind == 0;
}

int shaderTier() {
    std::string info = rendererInfo();
    if (info.empty()) return 0;
    if (info.find("OpenGL ES 3.2") != std::string::npos) return 4;
    if (info.find("OpenGL ES 3.1") != std::string::npos) return 3;
    if (info.find("OpenGL ES 3.0") != std::string::npos) return 2;
    if (info.find("OpenGL ES 2.0") != std::string::npos) return 1;
    return 0;
}

}  // namespace skylibs
