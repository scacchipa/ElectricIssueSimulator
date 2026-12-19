cmake_minimum_required(VERSION 3.18.1)
project(ElectricIssueSimulator)
set(CMAKE_CXX_STANDARD 14)

add_library(tissue STATIC src/main/cpp/tissue.c)
add_library(native-lib SHARED src/main/cpp/TissueViewModel.cpp)

find_library(log-lib log)
find_library(jnigraphics-lib jnigraphics)

target_link_libraries(native-lib
        tissue
        ${log-lib}
        ${jnigraphics-lib}
)
