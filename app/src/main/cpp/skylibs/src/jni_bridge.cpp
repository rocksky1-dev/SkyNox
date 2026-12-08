#include "skylibs.h"

#include <jni.h>

namespace {

jstring toJavaString(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

skylibs::ModuleId moduleId(jint value) {
    if (value < 0 || value >= skylibs::MODULE_COUNT) {
        return static_cast<skylibs::ModuleId>(-1);
    }
    return static_cast<skylibs::ModuleId>(value);
}

}  // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetLastError(
        JNIEnv* env, jclass) {
    return toJavaString(env, skylibs::lastError());
}

JNIEXPORT jstring JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetMinecraftVersion(
        JNIEnv* env, jclass) {
    return toJavaString(env, skylibs::minecraftVersion());
}

JNIEXPORT jstring JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetRendererInfo(
        JNIEnv* env, jclass) {
    return toJavaString(env, skylibs::rendererInfo());
}

JNIEXPORT jint JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetAndroidApiLevel(
        JNIEnv*, jclass) {
    return skylibs::androidApiLevel();
}

JNIEXPORT jint JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetCapabilities(
        JNIEnv*, jclass) {
    return static_cast<jint>(skylibs::capabilities());
}

JNIEXPORT jint JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetHookStatus(
        JNIEnv*, jclass) {
    return static_cast<jint>(skylibs::hookStatus());
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeIsVersionAtLeast(
        JNIEnv* env, jclass, jstring version, jstring target) {
    if (!version || !target) return JNI_FALSE;
    const char* versionChars = env->GetStringUTFChars(version, nullptr);
    const char* targetChars = env->GetStringUTFChars(target, nullptr);
    bool result = false;
    if (versionChars && targetChars) {
        result = skylibs::isVersionAtLeast(versionChars, targetChars);
    }
    if (versionChars) env->ReleaseStringUTFChars(version, versionChars);
    if (targetChars) env->ReleaseStringUTFChars(target, targetChars);
    return result ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeSetModuleEnabled(
        JNIEnv*, jclass, jint id, jboolean enabled) {
    skylibs::ModuleId module = moduleId(id);
    if (module == static_cast<skylibs::ModuleId>(-1)) return JNI_FALSE;
    return skylibs::setModuleEnabled(module, enabled == JNI_TRUE) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeIsModuleEnabled(
        JNIEnv*, jclass, jint id) {
    skylibs::ModuleId module = moduleId(id);
    if (module == static_cast<skylibs::ModuleId>(-1)) return JNI_FALSE;
    return skylibs::isModuleEnabled(module) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeIsModuleSupported(
        JNIEnv*, jclass, jint id) {
    skylibs::ModuleId module = moduleId(id);
    if (module == static_cast<skylibs::ModuleId>(-1)) return JNI_FALSE;
    std::string reason;
    return skylibs::moduleSupported(module, &reason) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeSetModuleFloat(
        JNIEnv*, jclass, jint id, jfloat value) {
    skylibs::ModuleId module = moduleId(id);
    if (module == static_cast<skylibs::ModuleId>(-1)) return;
    skylibs::setModuleFloat(module, static_cast<float>(value));
}

JNIEXPORT jfloat JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetModuleFloat(
        JNIEnv*, jclass, jint id) {
    skylibs::ModuleId module = moduleId(id);
    if (module == static_cast<skylibs::ModuleId>(-1)) return 0.0f;
    return skylibs::moduleFloat(module);
}

JNIEXPORT void JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeSetInWorld(
        JNIEnv*, jclass, jboolean inWorld) {
    skylibs::setInWorld(inWorld == JNI_TRUE);
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeIsInWorld(
        JNIEnv*, jclass) {
    return skylibs::isInWorld() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeIsShaderKindSupported(
        JNIEnv*, jclass, jint kind) {
    return skylibs::isShaderKindSupported(static_cast<int>(kind)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL
Java_org_levimc_launcher_core_mods_inbuilt_nativemod_SkyLibsNative_nativeGetShaderTier(
        JNIEnv*, jclass) {
    return skylibs::shaderTier();
}

}  // extern "C"
