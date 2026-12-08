# SkyNox Shader Compatibility Investigation

**Date:** 2026-12-07
**Verdict:** Java Edition shader packs (BSL, Complementary Reimagined, Bliss, MakeUp Ultra Fast) **cannot be made to render on Minecraft Bedrock Android by renaming or repacking the GLSL files**. Genuine Bedrock RenderDragon packs remain supported; Vanilla remains the default.

## What Minecraft Bedrock uses

- Bedrock Android has used the **RenderDragon** renderer since Minecraft 1.16.200. Modern 1.21.x builds (the minimum this launcher supports) are RenderDragon-only.
- RenderDragon consumes **compiled material binaries** (`*.material.bin`), textures, PBR/deferred color maps, fog/sky definitions and other resource-pack data. It does not expose a public API or resource-pack slot for uploading user GLSL shader programs.
- Deferred Rendering / Vibrant Visuals is a Bedrock feature toggled by the game/device and extended by Bedrock-format resource packs. It is still the RenderDragon pipeline, not OptiFine/Iris.

## What Java Edition shader packs contain

BSL, Complementary Reimagined, Bliss and MakeUp Ultra Fast are **OptiFine/Iris shader packs** for Java Edition. They contain:

- GLSL programs for `gbuffers_*`, `shadow`, `composite`, `deferred*` passes.
- OptiFine-specific uniforms, attributes, buffers and `shaders.properties` options.
- Assumptions about Java Edition's chunk renderer, shadow maps, framebuffer layout and shader stages.

None of those programs or engine contracts exist in Bedrock's RenderDragon renderer. A file rename cannot create the missing shader stages, uniforms, framebuffers or engine hooks.

## Could a translation layer work?

Only by reimplementing substantial parts of the Java shader pipeline inside Bedrock:

1. Translate every GLSL pass into RenderDragon material definitions / engine-native rendering.
2. Recreate Java-only uniforms, shadow passes, deferred buffers and composite ordering.
3. Hook or replace RenderDragon's closed rendering stages.

RenderDragon is closed-source and does not provide a supported shader-stage injection API. This project must not use unauthorized protected-binary modification or security bypasses, and claiming a translation without rendering tests would be false. A generic automatic converter is therefore **not technically feasible** within these constraints.

## What SkyNox actually supports

- **Vanilla (Default)** — Minecraft's own RenderDragon output.
- **Bedrock RenderDragon shader/resource packs** — imported as `.mcpack`, validated for `manifest.json` and compiled materials, installed into `resource_packs`, registered/removed in `global_resource_packs.json`, with only the selected pack active.
- Java shader presets are listed in the Shader Manager but marked **UNSUPPORTED** with the reason above. They are never silently renamed, repacked or presented as working.

## Verification status

- Shader architecture investigation: **PASS** (static/technical).
- Java shader rendering on Bedrock: **FAIL** (not possible with the legitimate RenderDragon pipeline).
- Bedrock RenderDragon pack import/activation/removal: **NOT TESTED** — no APK build or Android device was available in this environment.
- Vanilla restoration: **NOT TESTED** on device. Code path registers only the selected pack and falls back to Vanilla.
