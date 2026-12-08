add_library(skylibs STATIC
        src/skylibs.cpp
        src/postfx.cpp
)

target_include_directories(skylibs PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
target_compile_features(skylibs PRIVATE cxx_std_17)
target_link_libraries(skylibs PUBLIC EGL GLESv2 log)
