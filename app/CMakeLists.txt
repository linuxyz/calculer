cmake_minimum_required(VERSION 3.22.1)
project(calculer LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(NOT ANDROID_ABI)
    message(FATAL_ERROR "ANDROID_ABI is required; this CMake project is built by the Android Gradle plugin.")
endif()

set(PARI_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/src/main/cpp/third_party/pari/${ANDROID_ABI}")
set(PARI_INCLUDE_DIR "${PARI_ROOT}/include")
set(PARI_STATIC_LIB "${PARI_ROOT}/lib/libpari.a")

if(NOT EXISTS "${PARI_STATIC_LIB}")
    message(FATAL_ERROR "Missing ${PARI_STATIC_LIB}. Run scripts/build-pari.sh before assembling the app.")
endif()

add_library(pari STATIC IMPORTED)
set_target_properties(pari PROPERTIES
    IMPORTED_LOCATION "${PARI_STATIC_LIB}"
    INTERFACE_INCLUDE_DIRECTORIES "${PARI_INCLUDE_DIR}"
)

add_library(calculer_jni SHARED
    src/main/cpp/pari_engine.cpp
    src/main/cpp/calculer_jni.cpp
)

target_include_directories(calculer_jni PRIVATE
    src/main/cpp
    "${PARI_INCLUDE_DIR}"
)

find_library(log-lib log)

target_link_libraries(calculer_jni
    pari
    android
    ${log-lib}
)

# NDK r28+ already defaults to 16 KB ELF alignment; keep the flags explicit.
target_link_options(calculer_jni PRIVATE
    "-Wl,-z,max-page-size=16384"
    "-Wl,-z,common-page-size=16384"
)
