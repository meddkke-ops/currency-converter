cmake_minimum_required(VERSION 3.22.1)
project("native-lib" LANGUAGES CXX)

add_library(native-lib SHARED native-lib.cpp)

target_compile_options(native-lib PRIVATE -std=c++17 -O2 -Wall)

find_library(log-lib log)
target_link_libraries(native-lib ${log-lib})
