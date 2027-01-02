# Third-party components and sources

This project (GPL-3.0) bundles or depends on the following. Each is the property of its
authors and keeps its own license; the code components are GPL-compatible. The typeface is a
separate file that the app loads at run time; it stays under its own license (see below).

## Bundled in the repository

- **NanoDet-Plus** detection model — `app/assets/nanodet_416x256.onnx`
  Apache-2.0. Upstream: RangiLyu/nanodet. COCO classes. Exported to ONNX.

- **NanoDet-Plus for ncnn** — `app/assets/nanodet_416x256.ncnn.param`, `app/assets/nanodet_416x256.ncnn.bin`
  Apache-2.0. The same model as above, converted with pnnx 20261020 for the graphics chip (since 6.3).

- **ncnn 20261020** — linked into `app/gpu/arm64-v8a/libduml_gpu.so`
  BSD-3-Clause. © 2017 Tencent. Upstream: github.com/Tencent/ncnn. Runs the detector on the
  graphics chip over Vulkan. License text: `app/gpu/LICENSE-ncnn.txt`.

- **glslang** — linked into `app/gpu/arm64-v8a/libduml_gpu.so` (it comes with the ncnn package)
  BSD-3-Clause, BSD-2-Clause, MIT, Apache-2.0 and GPL-3.0 with the Bison exception, depending on the
  file. © The Khronos Group and others. Upstream: github.com/KhronosGroup/glslang.
  License text: `app/gpu/LICENSE-glslang.txt`.

- **LLVM libc++** — linked into `app/gpu/arm64-v8a/libduml_gpu.so` (from the Android NDK r30)
  Apache-2.0 with LLVM exception.

- **Leaflet** — `planner/leaflet/`
  BSD-2-Clause. © Volodymyr Agafonkin / Leaflet contributors. Upstream: leafletjs.com.
  Used by the standalone mission planner for map display.

- **Inter** typeface (variable font) — `app/assets/Inter.ttf`, license text in
  `app/assets/LICENSE-Inter.txt` (both are packed into the APK)
  SIL Open Font License 1.1. © 2016 The Inter Project Authors. Upstream: github.com/rsms/inter.
  Unmodified. Used for all text in the app since 6.0. The full license text is at the end of
  this file.

## Fetched by `fetch-deps.sh` (not committed)

- **ONNX Runtime 1.22.0 for Android** — `app/lib/ort-klassen.jar`,
  `app/lib/arm64-v8a/libonnxruntime*.so`
  MIT. © Microsoft. Downloaded from Maven Central
  (`com.microsoft.onnxruntime:onnxruntime-android:1.22.0`). Runs the detector on-device.

## Protocol knowledge

- **dji-firmware-tools** (o-gs/dji-firmware-tools), GPL-3.0.
  The human-readable DUML opcode / command-set names in `tools/namen.json` and
  `app/assets/namen.json` come from that project's dissector tables. Opcode numbers and
  their short labels are treated here as factual protocol identifiers for interoperability;
  the dissector *code* is not included. Credit for the opcode map goes to that project.

- **dji-log-parser** (dronerefly/dji-log-parser), MIT.
  The list of drone type numbers and model names in `Modell.java`.

## Forks of this project

- **dennisahlqvist**, GPL-3.0: the branches for the Mini 2 and Air 3 gave the idea for drone
  detection and the Mini 2 support in 5.5. Written anew here.
- **WebWalker3D / Project-Icarus**, GPL-3.0: `tools/observer.py` and the PC link
  (`Beobachter.java`, wire format ICARUS1) and the recording logic for missions
  (`Missionsfilm.java`) are based on it.

## Data fetched at runtime (not bundled)

- **Elevation for "height above ground" (since 5.4):** Terrain Tiles in Terrarium format
  (Mapzen/Tilezen, hosted in the AWS Open Data registry, `elevation-tiles-prod`). Sources
  and required attributions: https://github.com/tilezen/joerd/blob/master/docs/attribution.md

## Not included on purpose

- No decompiled or extracted DJI Fly code, resources or assets (DJI's copyright).
- No signing keys, no raw flight recordings, no device serial numbers. `dumps/` only takes
  recordings cleaned with `tools/scrub_dump.py`.

## Trademarks

"DJI", "Mini 4K", "RC-N1C" and related names are trademarks of their respective owner.
This project is unofficial and not affiliated with or endorsed by DJI. The names are used
only to describe what the software interoperates with.

## License text: Inter (SIL Open Font License 1.1)

```
Copyright (c) 2016 The Inter Project Authors (https://github.com/rsms/inter)

This Font Software is licensed under the SIL Open Font License, Version 1.1.
This license is copied below, and is also available with a FAQ at:
http://scripts.sil.org/OFL

-----------------------------------------------------------
SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007
-----------------------------------------------------------

PREAMBLE
The goals of the Open Font License (OFL) are to stimulate worldwide
development of collaborative font projects, to support the font creation
efforts of academic and linguistic communities, and to provide a free and
open framework in which fonts may be shared and improved in partnership
with others.

The OFL allows the licensed fonts to be used, studied, modified and
redistributed freely as long as they are not sold by themselves. The
fonts, including any derivative works, can be bundled, embedded,
redistributed and/or sold with any software provided that any reserved
names are not used by derivative works. The fonts and derivatives,
however, cannot be released under any other type of license. The
requirement for fonts to remain under this license does not apply
to any document created using the fonts or their derivatives.

DEFINITIONS
"Font Software" refers to the set of files released by the Copyright
Holder(s) under this license and clearly marked as such. This may
include source files, build scripts and documentation.

"Reserved Font Name" refers to any names specified as such after the
copyright statement(s).

"Original Version" refers to the collection of Font Software components as
distributed by the Copyright Holder(s).

"Modified Version" refers to any derivative made by adding to, deleting,
or substituting -- in part or in whole -- any of the components of the
Original Version, by changing formats or by porting the Font Software to a
new environment.

"Author" refers to any designer, engineer, programmer, technical
writer or other person who contributed to the Font Software.

PERMISSION AND CONDITIONS
Permission is hereby granted, free of charge, to any person obtaining
a copy of the Font Software, to use, study, copy, merge, embed, modify,
redistribute, and sell modified and unmodified copies of the Font
Software, subject to the following conditions:

1) Neither the Font Software nor any of its individual components,
in Original or Modified Versions, may be sold by itself.

2) Original or Modified Versions of the Font Software may be bundled,
redistributed and/or sold with any software, provided that each copy
contains the above copyright notice and this license. These can be
included either as stand-alone text files, human-readable headers or
in the appropriate machine-readable metadata fields within text or
binary files as long as those fields can be easily viewed by the user.

3) No Modified Version of the Font Software may use the Reserved Font
Name(s) unless explicit written permission is granted by the corresponding
Copyright Holder. This restriction only applies to the primary font name as
presented to the users.

4) The name(s) of the Copyright Holder(s) or the Author(s) of the Font
Software shall not be used to promote, endorse or advertise any
Modified Version, except to acknowledge the contribution(s) of the
Copyright Holder(s) and the Author(s) or with their explicit written
permission.

5) The Font Software, modified or unmodified, in part or in whole,
must be distributed entirely under this license, and must not be
distributed under any other license. The requirement for fonts to
remain under this license does not apply to any document created
using the Font Software.

TERMINATION
This license becomes null and void if any of the above conditions are
not met.

DISCLAIMER
THE FONT SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO ANY WARRANTIES OF
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT
OF COPYRIGHT, PATENT, TRADEMARK, OR OTHER RIGHT. IN NO EVENT SHALL THE
COPYRIGHT HOLDER BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
INCLUDING ANY GENERAL, SPECIAL, INDIRECT, INCIDENTAL, OR CONSEQUENTIAL
DAMAGES, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
FROM, OUT OF THE USE OR INABILITY TO USE THE FONT SOFTWARE OR FROM
OTHER DEALINGS IN THE FONT SOFTWARE.
```
