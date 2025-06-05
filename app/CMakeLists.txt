# CMakeLists.txt for Android calculator app with native library support
cmake_minimum_required(VERSION 3.22.1)
project("libpari")

# Specifies the minimum version of CMake necessary to build your native library.
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Creates a path reference to your NDK's platform-specific headers.
include_directories(${ANDROID_NDK}/sources/cxx-stl/llvm-libc++/include)

# Define the native library name
add_library(${CMAKE_PROJECT_NAME} SHARED
    # Provides a relative path to your source file(s).
    src/main/cpp/native-lib.cpp
)

# Adds the prebuilt log library to the build for logging support
find_library(log-lib log)

# Specifies libraries CMake should link to your target library.
target_link_libraries(${CMAKE_PROJECT_NAME}
    android
    ${log-lib}
)