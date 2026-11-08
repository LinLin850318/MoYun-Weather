cmake_minimum_required(VERSION 3.22.1)
project(moyun_native LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_FLAGS_RELEASE "-O2 -ffunction-sections -fdata-sections")
set(CMAKE_SHARED_LINKER_FLAGS_RELEASE "-Wl,--gc-sections")

add_library(moyun_engine STATIC
    engine/src/renderer.cpp
    engine/gen/preset_table.cpp
    engine/gen/transition_table.cpp
    engine/gen/element_table.cpp
    engine/gen/tables_impl.cpp
    engine/gen/scenario_frames.cpp
    engine/gen/climate_table.cpp
    engine/gen/manifest_table.cpp
)
target_compile_options(moyun_engine PRIVATE $<$<CONFIG:Release>:-O0>)
target_include_directories(moyun_engine PUBLIC engine/include)
target_link_libraries(moyun_engine PUBLIC GLESv3 log)

add_library(hyper_opengl SHARED jni/engine_jni.cpp)
target_link_libraries(hyper_opengl moyun_engine)
set_target_properties(hyper_opengl PROPERTIES OUTPUT_NAME "hyper_opengl")

add_library(weather_core STATIC weather/weather.cpp)
target_include_directories(weather_core PUBLIC weather)

add_library(weather_app SHARED jni/weather_jni.cpp)
target_link_libraries(weather_app weather_core log)
set_target_properties(weather_app PROPERTIES OUTPUT_NAME "weather_app")

# 表定义（生成文件中的符号实现）
add_library(moyun_tables STATIC engine/gen/transition_impl.cpp engine/gen/element_impl.cpp)
target_compile_options(moyun_tables PRIVATE $<$<CONFIG:Release>:-O0>)
target_include_directories(moyun_tables PUBLIC engine/include)
target_link_libraries(moyun_engine PUBLIC moyun_tables)


# 离线 UI 语料：默认不参与 APK 编译（体积大），需要做语料回归/素材生成时打开：
#   -PMOYUN_BUILD_UI_CORPUS=ON 或 cmake -DMOYUN_BUILD_UI_CORPUS=ON
option(MOYUN_BUILD_UI_CORPUS "Compile offline UI corpus (huge, design-time only)" OFF)
if(MOYUN_BUILD_UI_CORPUS)
    add_library(moyun_ui_corpus STATIC
        uiengine/ui_card_specs.cpp
        uiengine/ui_layout_grids.cpp
        uiengine/ui_material_defs.cpp
        uiengine/ui_motion_curves.cpp
        uiengine/ui_scene_presets.cpp
        uiengine/widget_skin_corpus.cpp
    )
    target_include_directories(moyun_ui_corpus PUBLIC engine/include)
    set_target_properties(moyun_ui_corpus PROPERTIES POSITION_INDEPENDENT_CODE ON)
endif()
