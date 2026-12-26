cmake_minimum_required(VERSION 3.16)
project(pari_engine_host_tests LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(NOT PARI_PREFIX)
    message(FATAL_ERROR "PARI_PREFIX must point at a host PARI install")
endif()

add_executable(pari_engine_test
    ${CMAKE_CURRENT_SOURCE_DIR}/../app/src/main/cpp/pari_engine.cpp
    ${CMAKE_CURRENT_SOURCE_DIR}/pari_engine_test.cpp
)

target_include_directories(pari_engine_test PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/../app/src/main/cpp
    ${PARI_PREFIX}/include
)

target_link_libraries(pari_engine_test PRIVATE
    ${PARI_PREFIX}/lib/libpari.a
    pthread
    m
)
