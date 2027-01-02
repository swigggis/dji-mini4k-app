#!/usr/bin/env bash
# Rebuild arm64-v8a/libduml_gpu.so from gpu.cpp. You only need this if you want to verify or change
# the prebuilt library; app/build.sh uses the committed one.
#
# Needs: Android NDK r30 (ncnn 20261020 was built with it; an older NDK links but the library then
#        fails to load on the device) and the prebuilt ncnn package with Vulkan:
#        https://github.com/Tencent/ncnn/releases/download/20261020/ncnn-20261020-android-vulkan.zip
# Usage: NDK=/path/to/android-ndk-r30 NCNN=/path/to/ncnn-20261020-android-vulkan ./build-native.sh
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
: "${NDK:?set NDK to the Android NDK r30 directory}" "${NCNN:?set NCNN to the unpacked ncnn-20261020-android-vulkan directory}"
BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"; N="$NCNN/arm64-v8a"; OUT="$HERE/arm64-v8a"; mkdir -p "$OUT"
# omp_seriell.cpp replaces the NDK's OpenMP runtime: that one aborts inside an app when not all cores
# are awake at the first parallel region. --no-undefined makes a wrong NDK fail here, not on the device.
"$BIN/aarch64-linux-android24-clang++" -O2 -fPIC -shared -std=c++17 -fno-rtti -fno-exceptions -fvisibility=hidden \
  -ffunction-sections -fdata-sections -I"$N/include/ncnn" "$HERE/gpu.cpp" "$HERE/omp_seriell.cpp" -o "$OUT/libduml_gpu.so" \
  -L"$N/lib" -Wl,--start-group -lncnn -lglslang -lSPIRV -lMachineIndependent -lOSDependent -lGenericCodeGen -Wl,--end-group \
  -static-libstdc++ -llog -landroid -lm -ldl \
  -Wl,--no-undefined -Wl,--gc-sections -Wl,--exclude-libs,ALL -Wl,-z,max-page-size=16384 -Wl,--build-id=none
"$BIN/llvm-strip" --strip-unneeded "$OUT/libduml_gpu.so"
echo "DONE: $OUT/libduml_gpu.so ($(stat -c %s "$OUT/libduml_gpu.so") bytes)"
