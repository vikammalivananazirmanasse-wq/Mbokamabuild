cmake_minimum_required(VERSION 3.22.1)
project("alpha_native_brain" LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

# Configuration minimale et reproductible de llama.cpp pour Android.
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_APP OFF CACHE BOOL "" FORCE)
set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)

set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(GGML_RPC OFF CACHE BOOL "" FORCE)

set(LLAMA_CPP_DIR "${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp")
if(NOT EXISTS "${LLAMA_CPP_DIR}/CMakeLists.txt")
    message(FATAL_ERROR
        "Dépendance llama.cpp absente. Le workflow GitHub doit la récupérer dans app/src/main/cpp/llama.cpp avant la compilation.")
endif()

add_subdirectory("${LLAMA_CPP_DIR}" "${CMAKE_CURRENT_BINARY_DIR}/llama.cpp")

add_library(alpha_native_brain SHARED alpha_jni_bridge.cpp)

target_include_directories(alpha_native_brain PRIVATE
    "${LLAMA_CPP_DIR}/include"
    "${LLAMA_CPP_DIR}/ggml/include"
)

target_compile_options(alpha_native_brain PRIVATE
    -Wall
    -Wextra
)

target_link_options(alpha_native_brain PRIVATE
    "-Wl,-z,max-page-size=16384"
    "-Wl,-s"
)

find_library(ANDROID_LOG_LIB log REQUIRED)
find_library(ANDROID_PLATFORM_LIB android REQUIRED)

target_link_libraries(alpha_native_brain PRIVATE
    llama
    ${ANDROID_LOG_LIB}
    ${ANDROID_PLATFORM_LIB}
)
