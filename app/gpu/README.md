# Detection on the graphics chip (since 6.3)

The app finds people, bikes, cars and animals with NanoDet-Plus-m (416×256). Until 6.2 that ran
only on the processor, with ONNX Runtime. Since 6.3 the same network can also run on the graphics
chip, with [ncnn](https://github.com/Tencent/ncnn) over Vulkan. The app decides by itself which of
the two it uses, and the processor stays the reference.

## How the app decides

When I switch detection on, the app prepares the graphics chip in the background (3 to 5 s) and
keeps detecting on the processor meanwhile. Then:

1. **Same result?** For 8 pictures both compute, and the result of the processor is used. If the
   class values differ by more than 0.03, or an edge of a box by more than 0.1 grid steps, the
   graphics chip stays off.
2. **Faster?** For 12 pictures the graphics chip computes alone. Only if its typical time is below
   85 % of the processor's does it take over. Each of the two is timed while it runs alone, because
   they slow each other down when they alternate.
3. **Still the same?** While the graphics chip is in use, every 30th picture is computed by both.
   A difference or an error switches back to the processor at once. So if a driver starts to
   compute wrongly in the middle of a flight, its results count for about 2 s at most.

During a flight program nothing is compared and nothing switches to the graphics chip. Switching
back to the processor is always possible.

The result is remembered per device and app version, so a device where the processor wins does not
prepare the graphics chip again. The setting "Graphics chip" (follow sheet, tab "Values", group
"Detection") has "Off" and "Automatic"; off and Automatic again measures anew. "Readings" in the
same tab shows what detection runs on and why.

**If the graphics driver crashes the app:** while driver code can run, the app keeps a marker in
its settings. If the marker is still there at the next start, the app ended while the graphics chip
was computing. After the second time the graphics chip is blocked until I set "Automatic" again.

## What I measured (2 Jan 2027)

| Device | Graphics chip | Processor (as in the app) | Result |
|---|---|---|---|
| Galaxy Tab A7 (Snapdragon 662, Adreno 610) | 179 to 206 ms | 68 to 72 ms | processor |
| Galaxy S9 (Exynos 9810, Mali-G72) | 99 ms | 32 ms | processor |
| Android 13 in a virtual machine, no Vulkan | not usable | | processor |

So on both of my devices the processor is clearly faster, and the app stays on it. This network is
small; a phone processor with four fast cores beats these graphics chips. I built the switch for
devices where it is the other way round, and I have none of those. **That the graphics chip takes
over I have only seen in the test on the PC, with a stand-in for the graphics chip.**

The graphics chip computes with full precision. With half precision (ncnn's default) the Mali-G72
was about 20 % faster, but single box edges moved by 0.1 to 0.3 grid steps. With full precision the
difference to the processor was 0.0000 on both devices.

## Files

- `gpu.cpp` — the library: loads the network, runs one picture. Preparing the picture and reading
  the result stay in Java (`Erkenner.java`), so both ways get exactly the same input.
- `omp_seriell.cpp` — replaces the OpenMP runtime of the NDK. That one aborted the app on my tablet
  at the first picture, when not all cores were awake. Here every parallel section runs once in the
  calling thread; on this path the processor only repacks input and output.
- `arm64-v8a/libduml_gpu.so` — the prebuilt library (ncnn 20261020, NDK r30). `build-native.sh`
  rebuilds it.
- `../assets/nanodet_416x256.ncnn.param` and `.bin` — the same network for ncnn, converted from
  `nanodet_416x256.onnx` with pnnx 20261020 (`pnnx nanodet_416x256.onnx inputshape=[1,3,256,416] fp16=0`).
  On 40 pictures from my flights it gives the same values as the ONNX file (largest difference 0.0000).
- `../java/de/duml/Grafik.java` — the Java side of the library.
- `../java/de/mini4k/bruecke/Rechenwahl.java` — the rules above, without Android, so that they can
  be tested on a PC.
- `LICENSE-ncnn.txt`, `LICENSE-glslang.txt` — licenses of what is linked into the library.
