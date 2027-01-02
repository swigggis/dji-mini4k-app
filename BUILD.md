# Building the APK

There is no Gradle. The app is built with a plain command-line pipeline:
`aapt2 compile` → `aapt2 link` → `javac` → `d8` → `zipalign` → `apksigner`.
The script that runs it is [`app/build.sh`](app/build.sh).

## 1. Toolchain

You need:

- **JDK 17**
- **Android SDK command-line tools** with:
  - `build-tools;34.0.0`
  - `platforms;android-33`

Put them somewhere and point the build at them. The simplest way is a single directory
holding `jdk/` and `android-sdk/`, pointed to by `MINI4K_TC`:

```
$MINI4K_TC/
  jdk/                      # a JDK 17
  android-sdk/
    build-tools/34.0.0/     # aapt2, d8, zipalign, apksigner
    platforms/android-33/android.jar
```

```bash
export MINI4K_TC=$HOME/mini4k-toolchain
```

Alternatively set `JAVA_HOME` and `ANDROID_SDK` yourself; `build.sh` honours both.

You can get the SDK pieces with Android's `sdkmanager`:

```bash
sdkmanager "build-tools;34.0.0" "platforms;android-33"
```

## 2. Runtime dependency (ONNX Runtime)

Detection uses ONNX Runtime 1.22.0 for Android (MIT). Fetch Microsoft's official build:

```bash
./fetch-deps.sh
```

This places `app/lib/ort-klassen.jar` and `app/lib/arm64-v8a/*.so`. These are **not**
committed (see `.gitignore`); you fetch them so you can verify the binaries come straight
from Maven Central.

The detection model `app/assets/nanodet_416x256.onnx` (NanoDet-Plus, Apache-2.0) **is**
included so the build is otherwise self-contained.

Since 6.3 the app can also run the detector on the graphics chip. The library for that,
`app/gpu/arm64-v8a/libduml_gpu.so` (ncnn over Vulkan), **is** committed as a binary, together with
its source, so the build needs no NDK. To rebuild it yourself see
[`app/gpu/README.md`](app/gpu/README.md) and `app/gpu/build-native.sh` (Android NDK r30).

## 3. Build

```bash
cd app
./build.sh
```

Output: `app/mini4k-bruecke.apk`.

The script signs with a throw-away **debug keystore** it generates on first run
(`app/debug.keystore`, also git-ignored). This is fine for personal use, but anyone can
produce a debug-signed APK — **rebuild and sign with your own key** if you want to trust a
binary, and never reuse someone else's keystore.

## 4. Install

```bash
adb install -r app/mini4k-bruecke.apk
```

Plug the RC-N1C into the Android device. Android will offer "DUML 4K" as the handler
for the accessory (because the app registers DJI's accessory filter strings). Allow it, and
optionally tick "always open".

- `minSdk` 24, `targetSdk` 34.
- The app is arm64-only (the bundled ONNX Runtime libraries and `libduml_gpu.so` are `arm64-v8a`).
- Root is optional and only used to auto-stop DJI Fly on launch; without it, close DJI Fly
  yourself.

## 5. Planner and tools

- `planner/index.html` is a standalone offline map planner (open it in a browser, or serve
  the folder statically). It needs internet only to fetch map tiles; it exports a mission
  JSON you import in the app.
- `tools/` holds the passive Python DUML scripts (codec, recorder, log analyser, video
  decoder) used while reverse engineering. They only read; they do not send to the drone.
