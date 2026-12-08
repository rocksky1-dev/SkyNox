cmake_minimum_required(VERSION 3.22)
project(levi LANGUAGES C CXX)

set(CMAKE_BUILD_TYPE RelWithDebInfo CACHE STRING "Build type" FORCE)
set(BUILD_SHARED_LIBS ON CACHE BOOL "Build shared libraries" FORCE)

if(ANDROID)
    set(CMAKE_POSITION_INDEPENDENT_CODE ON)
    add_link_options("-Wl,-z,max-page-size=16384")
endif()

add_subdirectory(preloader)
add_subdirectory(libHttpClient/Build/libHttpClient.Android)
add_subdirectory(worldtools)
add_subdirectory(skylibs)

add_library(discord_partner_sdk SHARED discord_stub.cpp)
set_target_properties(discord_partner_sdk PROPERTIES
    LINK_OPTIONS "-Wl,-z,max-page-size=16384"
)

add_library(skynoxmods SHARED
        skynox_mods.cpp
        # The JNI bridge must be a direct source of the shared object: a static
        # library member that nothing references would be dropped by the linker,
        # leaving SkyLibsNative without its native symbols.
        skylibs/src/jni_bridge.cpp
)
target_link_libraries(skynoxmods PRIVATE skylibs EGL GLESv2 log dl)
set_target_properties(skynoxmods PROPERTIES
    LINK_OPTIONS "-Wl,-z,max-page-size=16384"
)
