#include "postfx.h"

#include "../include/skylibs.h"

#include <android/log.h>
#include <GLES2/gl2.h>

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <cstring>

#define POSTFX_TAG "SkyLibsPostFx"
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, POSTFX_TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, POSTFX_TAG, __VA_ARGS__)

namespace skylibs {
namespace {

const char* kVertexShader =
        "attribute vec2 aPos;\n"
        "varying vec2 vUv;\n"
        "void main() {\n"
        "  vUv = aPos * 0.5 + 0.5;\n"
        "  gl_Position = vec4(aPos, 0.0, 1.0);\n"
        "}\n";

const char* kFragmentShader =
        "precision mediump float;\n"
        "varying vec2 vUv;\n"
        "uniform sampler2D uCurrent;\n"
        "uniform sampler2D uPrevious;\n"
        "uniform float uUsePrevious;\n"
        "uniform float uMix;\n"
        "uniform float uGamma;\n"
        "uniform float uBrightness;\n"
        "uniform vec2 uTexel;\n"
        "void main() {\n"
        "  vec3 current = texture2D(uCurrent, vUv).rgb;\n"
        "  vec3 color = current;\n"
        "  if (uUsePrevious > 0.5) {\n"
        "    vec2 o = uTexel * 1.5;\n"
        "    vec3 previous = texture2D(uPrevious, vUv).rgb * 0.40;\n"
        "    previous += texture2D(uPrevious, vUv + vec2(o.x, 0.0)).rgb * 0.15;\n"
        "    previous += texture2D(uPrevious, vUv - vec2(o.x, 0.0)).rgb * 0.15;\n"
        "    previous += texture2D(uPrevious, vUv + vec2(0.0, o.y)).rgb * 0.15;\n"
        "    previous += texture2D(uPrevious, vUv - vec2(0.0, o.y)).rgb * 0.15;\n"
        "    color = mix(current, previous, uMix);\n"
        "  }\n"
        "  color = pow(max(color, vec3(0.0)), vec3(uGamma)) * uBrightness;\n"
        "  gl_FragColor = vec4(color, 1.0);\n"
        "}\n";

const GLfloat kQuad[] = {
        -1.0f, -1.0f,
         1.0f, -1.0f,
        -1.0f,  1.0f,
         1.0f,  1.0f
};

GLuint compileShader(GLenum type, const char* source, std::string* error) {
    GLuint shader = glCreateShader(type);
    if (shader == 0) {
        *error = "glCreateShader failed";
        return 0;
    }
    glShaderSource(shader, 1, &source, nullptr);
    glCompileShader(shader);
    GLint compiled = 0;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &compiled);
    if (!compiled) {
        GLint length = 0;
        glGetShaderiv(shader, GL_INFO_LOG_LENGTH, &length);
        std::string log(static_cast<size_t>(std::max(length, 1)), '\0');
        if (length > 0) glGetShaderInfoLog(shader, length, nullptr, log.data());
        *error = "Shader compile failed: " + log;
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

bool warnNonDefaultFramebuffer = false;

struct SavedGlState {
    GLint program = 0;
    GLint arrayBuffer = 0;
    GLint activeTexture = GL_TEXTURE0;
    GLint texture0 = 0;
    GLint texture1 = 0;
    GLint frameBuffer = 0;
    GLint blendSrcRgb = GL_ONE;
    GLint blendDstRgb = GL_ZERO;
    GLint blendSrcAlpha = GL_ONE;
    GLint blendDstAlpha = GL_ZERO;
    GLint blendEqRgb = GL_FUNC_ADD;
    GLint blendEqAlpha = GL_FUNC_ADD;
    GLboolean blend = GL_FALSE;
    GLboolean depthTest = GL_FALSE;
    GLboolean scissor = GL_FALSE;
    GLboolean cullFace = GL_FALSE;
    GLboolean stencil = GL_FALSE;
    GLboolean colorMask[4] = {GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE};
    GLboolean depthMask = GL_TRUE;
    GLint attribEnabled = 0;
    GLint viewport[4] = {0, 0, 0, 0};
};

void saveState(SavedGlState* state) {
    glGetIntegerv(GL_CURRENT_PROGRAM, &state->program);
    glGetIntegerv(GL_ARRAY_BUFFER_BINDING, &state->arrayBuffer);
    glGetIntegerv(GL_ACTIVE_TEXTURE, &state->activeTexture);
    glActiveTexture(GL_TEXTURE0);
    glGetIntegerv(GL_TEXTURE_BINDING_2D, &state->texture0);
    glActiveTexture(GL_TEXTURE1);
    glGetIntegerv(GL_TEXTURE_BINDING_2D, &state->texture1);
    glGetIntegerv(GL_FRAMEBUFFER_BINDING, &state->frameBuffer);
    glGetIntegerv(GL_VIEWPORT, state->viewport);
    glGetIntegerv(GL_BLEND_SRC_RGB, &state->blendSrcRgb);
    glGetIntegerv(GL_BLEND_DST_RGB, &state->blendDstRgb);
    glGetIntegerv(GL_BLEND_SRC_ALPHA, &state->blendSrcAlpha);
    glGetIntegerv(GL_BLEND_DST_ALPHA, &state->blendDstAlpha);
    glGetIntegerv(GL_BLEND_EQUATION_RGB, &state->blendEqRgb);
    glGetIntegerv(GL_BLEND_EQUATION_ALPHA, &state->blendEqAlpha);
    glGetBooleanv(GL_BLEND, &state->blend);
    glGetBooleanv(GL_DEPTH_TEST, &state->depthTest);
    glGetBooleanv(GL_SCISSOR_TEST, &state->scissor);
    glGetBooleanv(GL_CULL_FACE, &state->cullFace);
    glGetBooleanv(GL_STENCIL_TEST, &state->stencil);
    glGetBooleanv(GL_COLOR_WRITEMASK, state->colorMask);
    glGetBooleanv(GL_DEPTH_WRITEMASK, &state->depthMask);
}

void restoreState(const SavedGlState& state) {
    glBlendFuncSeparate(state.blendSrcRgb, state.blendDstRgb,
                        state.blendSrcAlpha, state.blendDstAlpha);
    glBlendEquationSeparate(state.blendEqRgb, state.blendEqAlpha);
    glColorMask(state.colorMask[0], state.colorMask[1], state.colorMask[2], state.colorMask[3]);
    glDepthMask(state.depthMask);
    if (state.blend) glEnable(GL_BLEND); else glDisable(GL_BLEND);
    if (state.depthTest) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST);
    if (state.scissor) glEnable(GL_SCISSOR_TEST); else glDisable(GL_SCISSOR_TEST);
    if (state.cullFace) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE);
    if (state.stencil) glEnable(GL_STENCIL_TEST); else glDisable(GL_STENCIL_TEST);

    glUseProgram(static_cast<GLuint>(state.program));
    glBindBuffer(GL_ARRAY_BUFFER, static_cast<GLuint>(state.arrayBuffer));
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, static_cast<GLuint>(state.texture0));
    glActiveTexture(GL_TEXTURE1);
    glBindTexture(GL_TEXTURE_2D, static_cast<GLuint>(state.texture1));
    glActiveTexture(static_cast<GLenum>(state.activeTexture));
}

}  // namespace

bool PostProcessor::ensureProgram() {
    if (program_ != 0) return true;
    if (failed_) return false;

    std::string error;
    vertexShader_ = compileShader(GL_VERTEX_SHADER, kVertexShader, &error);
    if (vertexShader_ == 0) {
        error_ = error;
        failed_ = true;
        setLastError(error_);
        return false;
    }
    fragmentShader_ = compileShader(GL_FRAGMENT_SHADER, kFragmentShader, &error);
    if (fragmentShader_ == 0) {
        error_ = error;
        failed_ = true;
        glDeleteShader(vertexShader_);
        vertexShader_ = 0;
        setLastError(error_);
        return false;
    }
    program_ = glCreateProgram();
    glAttachShader(program_, vertexShader_);
    glAttachShader(program_, fragmentShader_);
    glLinkProgram(program_);
    GLint linked = 0;
    glGetProgramiv(program_, GL_LINK_STATUS, &linked);
    if (!linked) {
        GLint length = 0;
        glGetProgramiv(program_, GL_INFO_LOG_LENGTH, &length);
        std::string log(static_cast<size_t>(std::max(length, 1)), '\0');
        if (length > 0) glGetProgramInfoLog(program_, length, nullptr, log.data());
        error_ = "Program link failed: " + log;
        failed_ = true;
        glDeleteProgram(program_);
        program_ = 0;
        setLastError(error_);
        return false;
    }
    LOGI("Post-processing shader ready");
    uniformCurrent_ = glGetUniformLocation(program_, "uCurrent");
    uniformPrevious_ = glGetUniformLocation(program_, "uPrevious");
    uniformUsePrevious_ = glGetUniformLocation(program_, "uUsePrevious");
    uniformMix_ = glGetUniformLocation(program_, "uMix");
    uniformGamma_ = glGetUniformLocation(program_, "uGamma");
    uniformBrightness_ = glGetUniformLocation(program_, "uBrightness");
    uniformTexel_ = glGetUniformLocation(program_, "uTexel");
    attributePosition_ = glGetAttribLocation(program_, "aPos");
    // The linked program owns the executable code; the shader objects can go.
    glDeleteShader(vertexShader_);
    glDeleteShader(fragmentShader_);
    vertexShader_ = 0;
    fragmentShader_ = 0;
    return true;
}

bool PostProcessor::ensureTextures(int width, int height) {
    if (width <= 64 || height <= 64) return false;
    if (textures_[0] != 0 && textures_[1] != 0 && width == width_ && height == height_) {
        return true;
    }
    if (textures_[0] != 0 || textures_[1] != 0) {
        glDeleteTextures(2, textures_);
        textures_[0] = textures_[1] = 0;
    }
    glGenTextures(2, textures_);
    while (glGetError() != GL_NO_ERROR) {}
    for (int i = 0; i < 2; i++) {
        glBindTexture(GL_TEXTURE_2D, textures_[i]);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0,
                     GL_RGBA, GL_UNSIGNED_BYTE, nullptr);
    }
    width_ = width;
    height_ = height;
    hasPrevious_ = false;
    currentIndex_ = 0;
    LOGI("Post-processing targets allocated at %dx%d", width, height);
    return glGetError() == GL_NO_ERROR;
}

void PostProcessor::apply(const FrameState& state) {
    if (failed_) return;
    if (program_ == 0 && !ensureProgram()) return;
    bool blurActive = state.motionBlur && state.motionBlurStrength > 0.001f;
    bool fullbrightActive = state.fullbright && state.fullbrightStrength > 0.001f;
    if (!state.inWorld || (!blurActive && !fullbrightActive)) {
        // Menus and the home screen must not pay for post-processing.
        hasPrevious_ = false;
        smoothedMix_ = 0.0f;
        return;
    }
    int width = state.viewportWidth;
    int height = state.viewportHeight;
    if (width <= 64 || height <= 64) return;

    GLint frameBuffer = 0;
    glGetIntegerv(GL_FRAMEBUFFER_BINDING, &frameBuffer);
    if (frameBuffer != 0) {
        if (!warnNonDefaultFramebuffer) {
            warnNonDefaultFramebuffer = true;
            LOGW("Skipping post-processing: a non-default framebuffer is bound at swap time");
        }
        return;
    }

    SavedGlState saved;
    saveState(&saved);
    GLint attribWasEnabled = 0;
    if (attributePosition_ >= 0) {
        glGetVertexAttribiv(static_cast<GLuint>(attributePosition_),
                            GL_VERTEX_ATTRIB_ARRAY_ENABLED, &attribWasEnabled);
    }
    glActiveTexture(GL_TEXTURE0);
    const int currentIndexBefore = currentIndex_;
    if (!ensureTextures(width, height)) {
        restoreState(saved);
        return;
    }

    glDisable(GL_BLEND);
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_SCISSOR_TEST);
    glDisable(GL_CULL_FACE);
    glDisable(GL_STENCIL_TEST);
    glColorMask(GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE);
    glDepthMask(GL_FALSE);
    glBindBuffer(GL_ARRAY_BUFFER, 0);

    // Copy the raw frame first. The previous raw frame is never overwritten with
    // a composited frame, which prevents the feedback ghosting the old pass had.
    GLuint currentTexture = static_cast<GLuint>(textures_[currentIndexBefore]);
    GLuint previousTexture = static_cast<GLuint>(textures_[currentIndexBefore ^ 1]);
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, currentTexture);
    glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0,
                        std::max(0, state.viewportX), std::max(0, state.viewportY),
                        width, height);

    float movement = state.cameraDelta >= 0.0f
            ? std::min(1.0f, std::max(0.0f, state.cameraDelta / 0.18f))
            : 0.5f;
    float targetMix = blurActive
            ? std::min(0.55f, std::max(0.0f, state.motionBlurStrength * (0.12f + 0.88f * movement)))
            : 0.0f;
    float deltaMs = std::min(100.0f, std::max(4.0f, state.frameDeltaMs));
    float tau = targetMix > smoothedMix_ ? 35.0f : 110.0f;
    float factor = 1.0f - std::exp(-deltaMs / tau);
    smoothedMix_ += (targetMix - smoothedMix_) * factor;
    if (smoothedMix_ < 0.01f) smoothedMix_ = 0.0f;

    float fullbright = fullbrightActive
            ? std::min(1.0f, std::max(0.0f, state.fullbrightStrength))
            : 0.0f;
    float gamma = 1.0f - 0.48f * fullbright;
    float brightness = 1.0f + 0.30f * fullbright;
    bool usePrevious = hasPrevious_ && smoothedMix_ > 0.01f;

    glUseProgram(program_);
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, currentTexture);
    glUniform1i(uniformCurrent_, 0);
    glActiveTexture(GL_TEXTURE1);
    glBindTexture(GL_TEXTURE_2D, usePrevious ? previousTexture : currentTexture);
    glUniform1i(uniformPrevious_, 1);
    glUniform1f(uniformUsePrevious_, usePrevious ? 1.0f : 0.0f);
    glUniform1f(uniformMix_, smoothedMix_);
    glUniform1f(uniformGamma_, gamma);
    glUniform1f(uniformBrightness_, brightness);
    glUniform2f(uniformTexel_, 1.0f / static_cast<float>(width),
                1.0f / static_cast<float>(height));

    if (attributePosition_ >= 0) {
        glEnableVertexAttribArray(static_cast<GLuint>(attributePosition_));
        glVertexAttribPointer(static_cast<GLuint>(attributePosition_), 2, GL_FLOAT, GL_FALSE, 0,
                              kQuad);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        glDisableVertexAttribArray(static_cast<GLuint>(attributePosition_));
    }

    // The raw frame we just copied becomes the previous frame for the next swap.
    hasPrevious_ = true;
    currentIndex_ = currentIndexBefore ^ 1;

    if (attributePosition_ >= 0) {
        if (attribWasEnabled != 0) {
            glEnableVertexAttribArray(static_cast<GLuint>(attributePosition_));
        } else {
            glDisableVertexAttribArray(static_cast<GLuint>(attributePosition_));
        }
    }
    restoreState(saved);

    GLenum error = glGetError();
    if (error != GL_NO_ERROR && error_.empty()) {
        error_ = "Post-processing GL error " + std::to_string(error);
        setLastError(error_);
    }
}

void PostProcessor::reset() {
    hasPrevious_ = false;
    smoothedMix_ = 0.0f;
    currentIndex_ = 0;
}

bool PostProcessor::hasError() const {
    return failed_;
}

const std::string& PostProcessor::error() const {
    return error_;
}

PostProcessor& postProcessor() {
    static PostProcessor processor;
    return processor;
}

}  // namespace skylibs
