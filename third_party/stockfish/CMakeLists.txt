# Compila o Stockfish como executável para Android (passo 29, doc 07). Chamado pelo build.ps1 com o
# toolchain do NDK; não é usado pelo Gradle. Reproduz as opções do Makefile do Stockfish 15.1
# (COMP=ndk, ARCH=armv8 / armv7-neon / x86-64-sse41-popcnt), sem a rede NNUE embutida.
#
# Parte do XadrezBruxo, GPLv3 (ADR-002). O Stockfish é GPLv3; ver licenca/ e LEIA-ME.md.
cmake_minimum_required(VERSION 3.22)
project(stockfish_android LANGUAGES CXX)

set(FONTE "" CACHE PATH "Pasta src/ do Stockfish baixada pelo build.ps1")
if(NOT EXISTS "${FONTE}/main.cpp")
    message(FATAL_ERROR "FONTE precisa apontar para a pasta src/ do Stockfish: ${FONTE}")
endif()

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# Mesma lista de fontes do Makefile (SRCS) da 15.1
add_executable(stockfish
    ${FONTE}/benchmark.cpp ${FONTE}/bitbase.cpp ${FONTE}/bitboard.cpp ${FONTE}/endgame.cpp
    ${FONTE}/evaluate.cpp ${FONTE}/main.cpp ${FONTE}/material.cpp ${FONTE}/misc.cpp
    ${FONTE}/movegen.cpp ${FONTE}/movepick.cpp ${FONTE}/pawns.cpp ${FONTE}/position.cpp
    ${FONTE}/psqt.cpp ${FONTE}/search.cpp ${FONTE}/thread.cpp ${FONTE}/timeman.cpp ${FONTE}/tt.cpp
    ${FONTE}/uci.cpp ${FONTE}/ucioption.cpp ${FONTE}/tune.cpp ${FONTE}/syzygy/tbprobe.cpp
    ${FONTE}/nnue/evaluate_nnue.cpp ${FONTE}/nnue/features/half_ka_v2_hm.cpp)

# NNUE_EMBEDDING_OFF: sem a rede de 47 MB dentro do binário (RNF-07); o motor usa a avaliação
# clássica ("Use NNUE" false, padrão trocado pelo build.ps1)
target_compile_definitions(stockfish PRIVATE NDEBUG USE_PTHREADS NNUE_EMBEDDING_OFF USE_POPCNT)
target_compile_options(stockfish PRIVATE -O3 -fno-exceptions -Wall -Wcast-qual)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_definitions(stockfish PRIVATE IS_64BIT USE_NEON=8)
elseif(ANDROID_ABI STREQUAL "armeabi-v7a")
    # O NDK já compila em Thumb com NEON para armeabi-v7a; o Makefile pede o mesmo
    target_compile_definitions(stockfish PRIVATE USE_NEON=7)
    target_compile_options(stockfish PRIVATE -mthumb -march=armv7-a -mfpu=neon)
elseif(ANDROID_ABI STREQUAL "x86_64")
    # A ABI x86_64 do Android garante SSE4.2 e POPCNT
    target_compile_definitions(stockfish PRIVATE IS_64BIT USE_SSE41 USE_SSSE3 USE_SSE2)
    target_compile_options(stockfish PRIVATE -msse4.1 -mssse3 -msse2 -mpopcnt)
else()
    message(FATAL_ERROR "ABI sem suporte: ${ANDROID_ABI}")
endif()

# libc++ estática (ANDROID_STL=c++_static) e -latomic, como no Makefile com COMP=ndk
target_link_libraries(stockfish PRIVATE m atomic)
target_link_options(stockfish PRIVATE -static-libstdc++)
set_property(TARGET stockfish PROPERTY INTERPROCEDURAL_OPTIMIZATION TRUE)
set_property(TARGET stockfish PROPERTY POSITION_INDEPENDENT_CODE TRUE)
