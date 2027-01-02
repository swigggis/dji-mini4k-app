#!/usr/bin/env bash
# Build mini4k-bruecke.apk WITHOUT Gradle: aapt2 -> javac -> d8 -> zipalign -> sign.
# One-time prerequisites (see ../BUILD.md):
#   1) ../fetch-deps.sh   (downloads ONNX Runtime 1.22.0 -> lib/)
#   2) a toolchain: JDK 17, Android SDK build-tools 34.0.0, platform android-33
# Point MINI4K_TC at a dir holding jdk/ and android-sdk/, or set JAVA_HOME/ANDROID_SDK.
set -e
TC="${MINI4K_TC:-$HOME/mini4k-toolchain}"
export JAVA_HOME="${JAVA_HOME:-$TC/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_SDK:-$TC/android-sdk}"
BT="$SDK/build-tools/34.0.0"
ANDROID="$SDK/platforms/android-33/android.jar"
HERE="$(cd "$(dirname "$0")" && pwd)"
cd "$HERE"
LIB="$HERE/lib"
[ -s "$LIB/ort-klassen.jar" ] || { echo "Missing $LIB/ort-klassen.jar - run ../fetch-deps.sh"; exit 1; }
[ -s assets/nanodet_416x256.onnx ] || { echo "Missing assets/nanodet_416x256.onnx - see ../BUILD.md"; exit 1; }
# Since 6.3: the same network for the graphics chip (ncnn over Vulkan). The prebuilt library is in gpu/, see gpu/README.md.
GPU="$HERE/gpu/arm64-v8a/libduml_gpu.so"
[ -s "$GPU" ] && [ -s assets/nanodet_416x256.ncnn.bin ] || { echo "Missing $GPU or assets/nanodet_416x256.ncnn.bin - see gpu/README.md"; exit 1; }
OUT="$HERE/build"; rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/libstage/lib/arm64-v8a"

echo "Step 1/7: compile resources (aapt2 compile)"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"

echo "Step 2/7: link + R.java (aapt2 link)"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID" --manifest AndroidManifest.xml \
  -A assets --java "$OUT/gen" --min-sdk-version 24 --target-sdk-version 34 "$OUT/res.zip"

echo "Step 3/7: compile Java (javac)"
find java "$OUT/gen" -name '*.java' > "$OUT/srcs.txt"
javac -source 8 -target 8 -cp "$ANDROID:$LIB/ort-klassen.jar" -d "$OUT/classes" @"$OUT/srcs.txt" \
  2>"$OUT/javac.txt" || { cat "$OUT/javac.txt"; echo "ABORT: Java errors"; exit 1; }

echo "Step 4/7: dex (d8)"
CLASSES=$(find "$OUT/classes" -name '*.class')
"$BT/d8" $CLASSES "$LIB/ort-klassen.jar" --lib "$ANDROID" --min-api 24 --output "$OUT/dex"

echo "Step 5/7: classes.dex + native libs into APK"
( cd "$OUT/dex" && jar uf "$OUT/base.apk" classes.dex )
cp "$LIB/arm64-v8a/"*.so "$GPU" "$OUT/libstage/lib/arm64-v8a/"
( cd "$OUT/libstage" && jar uf "$OUT/base.apk" lib )

echo "Step 6/7: zipalign"
"$BT/zipalign" -p -f 4 "$OUT/base.apk" "$OUT/aligned.apk"

echo "Step 7/7: sign (debug keystore - rebuild + sign with your own key to trust it)"
KS="$HERE/debug.keystore"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
    -alias mini4k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=mini4k" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$HERE/mini4k-bruecke.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify "$HERE/mini4k-bruecke.apk" && \
  echo "DONE: $HERE/mini4k-bruecke.apk ($(stat -c %s "$HERE/mini4k-bruecke.apk") bytes)"
