# DUML 4K — scripted control for the DJI Mini 4K (no SDK)

[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/swiggis)

A self-built Android app that talks to a **DJI Mini 4K** through the **DJI RC-N1C**
controller over USB, without DJI's Mobile SDK and without the DJI Fly app. It adds the
features DJI never gave this model: a live map, waypoint-style photo missions
(orthophoto / oblique), on-device subject detection and tracking, quick-shots, a camera
tilt readout, and manual virtual-stick flight — all driven by the phone/tablet and sent
down the controller's cable.

![Flight view of version 6.0 on a tablet](docs/img/flight_tablet.jpg)

<sub>*Real, unretouched screenshot of version 6.0 on a tablet-sized Android. It shows the test
build of the app: the flight data come from the built-in simulator and the live view is a still
aerial photo. More screenshots are
[further down](#screenshots).*</sub>

**Want to see it fly first?** Two short clips of real flights are [further down](#see-it-fly).

Up to 5.5 the app was called *Mini4K Bridge*. Since 6.0 it is **DUML 4K** with its own icon; it
is the same app and the same package, so it installs as an update.

The Mini 4K (like the Mini 2 SE, Flip and Neo) was left out of DJI's SDK, so Litchi,
Dronelink and friends cannot fly it. This project skips the SDK entirely and speaks DJI's
**DUML** protocol straight over the controller's USB/AOA link.

> This is a hobby interoperability project for **hardware I own**. It is **not affiliated
> with, endorsed by, or connected to DJI**. "DJI", "Mini 4K" and "RC-N1C" are trademarks of
> their respective owner, used here only to say what the code talks to.

**You own a different DJI drone?** Then you can help a lot with a two-minute recording on the
table: [How can you contribute?](#how-can-you-contribute)

---

## ⚠️ Safety and legal — read this first

This software flies a real aircraft. You are the pilot in command and you carry all
responsibility.

- **No obstacle sensing.** The Mini 4K has no obstacle sensors, so the app cannot see what
  it is about to hit. Keep the aircraft in sight and keep clear airspace around it.
- **You can always take over.** The physical sticks are never locked out. The moment you
  touch them, control snaps back to the controller. There is also a STOP and a LAND
  action. Keep a finger near the sticks during any automatic flight.
- **It does not remove DJI's limits.** Height, distance and no-fly-zone enforcement stay
  exactly as DJI set them in the aircraft. The app reads the drone's own limit and refuses
  to plan above it; it never patches geofencing, altitude or zone restrictions. (See
  "Mountain mode" below for the one app-side soft cap, which is off by default and does not
  touch the firmware limit.)
- **Flying is regulated.** In the EU the Open category ceiling is 120 m AGL, plus
  registration, no-fly zones and keep-your-distance rules; other countries differ. Checking
  that you may fly where and how you intend is **your** job, not the app's. Check the zone
  first (e.g. the dipul map in Germany).
- **Don't fly over people** and don't track uninvolved bystanders.
- **First flights low and slow.** If the cable is pulled or the app crashes mid-flight, the
  aircraft's behaviour is not characterised. Start low, start slow, over an open field.

Using this likely violates DJI's Terms of Service. Reverse engineering for
interoperability is generally permitted in the EU; your jurisdiction may differ. Use it on
your own aircraft, at your own risk.

---

## Status (be honest about what has actually flown)

**All releases from v5.0 to v5.5 and v6.1 are tested and working.** The current v6.3 is v6.2
with one addition: detection can run on the graphics chip of the phone if that is faster there.
On my two devices it is not, so they stay on the processor as before (see
[New in 6.3](#new-in-63)). I have not flown 6.3. v6.2 is v6.1
plus low flight, which I have not flown yet and which is off until I switch it on (see
[New in 6.2](#new-in-62)). v6.1 is the
new interface of 6.0 on top of the flight code of 5.5 (see [New in 6.0](#new-in-60)), plus
three small things I learned from the orbit flight of 1 Jan 2027 (see [New in 6.1](#new-in-61)).
I have flown 6.1. I did not fly 6.0 and 6.0.1 themselves, and 6.0 crashes on phones at the
start, so please take 6.1 or newer.

On my Mini 4K the flown versions cover manual virtual sticks, photo and video missions, the follow modes with
the camera tracking the subject, the short-video moves, the phone layout, the language
pack, the adjustable battery stop, and what came with 5.3 and 5.4 (listed below). 5.1 and
5.2 I flew on my Galaxy Tab A7 on 30 Dec 2026. New in 5.5 is the drone detection, and many
people on Reddit told me that it works with their drones.
On 1 Jan 2027 I flew two automatic orbit missions with 5.5 and measured afterwards from the
photos how round the circles were: 15 and 31 cm off the ideal circle, see
[See it fly](#see-it-fly).
`docs/FIRST-FLIGHT.md` is the procedure I use for a first flight on a new device or after
a larger update.

**Which drones:**

| Drone | What the app does |
|---|---|
| Mini 4K | everything |
| Mini 2, Mini 2 SE | live view, flight data and camera right away; flying only after the self-test (see [New in 5.5](#new-in-55)) |
| more than 50 other DJI models | recognised and shown, as far as they send the same format; the app sends them no flight commands |

I have no confirmed flight with a Mini 2 or Mini 2 SE yet, that is why they stay locked until
the self-test passes. Every other model needs a dump first, see
[How can you contribute?](#how-can-you-contribute)

**Known weak spots:** animals are detected poorly; two similar-looking people can be
swapped for a few seconds (the app pauses and asks instead of silently switching); in
"follow" close to the minimum distance the aircraft swings between approaching and backing
off every few seconds (I saw it in a flight log, not fixed yet); after switching back from
DJI Fly the live view stayed black on one of my phones up to 5.2 (see below); there is no
obstacle avoidance.

**Measured on the real hardware:** stick command → aircraft reaction ≈ 0.05–0.10 s, plus
≈ 0.15–0.25 s of inertia. Live video is 1280×720 at ~30 fps and arrives ≈ 100 ms after the
telemetry. On-device detection (NanoDet-Plus, ONNX Runtime) ≈ 83–114 ms per frame on a
Galaxy Tab A7; between detections a lightweight image tracker bridges the gap, giving
13–17 evaluated frames/s.

---

## See it fly

Two clips of real flights on 1 January 2027, **flown with a DJI Mini 4K** and filmed off my
tablet with a phone. Real speed, no simulator. The app in the clips is **v5.5, so it still has
the interface from before 6.0**. 6.0 changed the look, not the way the app flies.

**Orbit mission.** The app flies 60 photo points around a bridge by itself. The map shows the
planned points and the aircraft.

![Orbit mission](docs/video/orbit-mission.gif)

[Full clip, 24 s](docs/video/orbit-mission.mp4)

**Following a person.** The app keeps the person in the picture, also while running and changing
direction. I did not touch the sticks in these shots.

![Following a person](docs/video/follow-person.gif)

[Full clip, 36 s](docs/video/follow-person.mp4)

To be honest about the limits: between the second and the third shot of this clip the app lost
the person, searched, and I had to select them again. Contrast and colour of this clip are
raised, because the tablet was reflecting the sky.

The clips are cut and carry no sound and no metadata. I covered one name on the map and
blurred the head and upper body of the person in the follow clip; nothing else is retouched. Map data © basemap.de / BKG (CC BY 4.0),
© OpenStreetMap.

### How exact was that orbit?

I measured it afterwards from the 96 photos of this flight (two orbits, app v5.5):

| | Low orbit | High orbit |
|---|---|---|
| Photos | 60 in 408 s | 36 in 325 s |
| Radius, from the photos | 50.19 m | 79.26 m |
| Typical deviation from a perfect circle (standard deviation) | 15 cm | 31 cm |
| Largest deviation | 45 cm | 68 cm |
| Angle between photos | 5.99° ± 0.17° | 9.98° ± 0.11° |
| Height reported by the barometer | 50.0 m, within 0.4 m | 70.0 m, within 0.4 m |
| Height change according to the photos | −1.7 m | −1.1 m |
| Camera aimed past the centre, on average | 2.1 m to the left | 2.6 m to the left |

![Two automatic orbits](docs/flight-check-2027-01-01/orbits.png)

Please keep the limits with the numbers. It was one flight on one day, in the open and with a
clear sky. The 15 and 31 cm say how round the circles were, not how exact the position on the
map is; that was not checked and is likely to be a few metres, as usual for this kind of GPS.
The aircraft sank 1 to 2 m per orbit while the barometer stayed level, and at the start of the
low orbit the camera pointed 9 to 10° left of the heading the aircraft reported. Method, data
and the script to recompute everything are in
[docs/flight-check-2027-01-01](docs/flight-check-2027-01-01/README.md).

---

## How it works (short version)

The controller exposes a USB accessory link; the app registers for it using DJI's own
accessory filter strings, so Android offers **this** app (not DJI Fly) when the RC-N1C is
plugged in. Live H.264 video and DUML telemetry/commands share the one cable.

1. **Hand-over of control authority.** The app sends `03/80 OPEN_GROUND_STATION` (payload
   `01`). The flight controller acknowledges and the OSD telemetry then reports the app as
   the controlling device (`ctrlDev = APP`). `CLOSE_GROUND_STATION` (`02`) hands control
   back to the RC. This ground-station authority path is what the SDK-based apps never
   reach on this model — it is the key that makes everything else possible.
2. **Virtual sticks.** While the app holds authority it streams `03/8e` stick values
   (roll / pitch / yaw / throttle as float32). A link keepalive and, for arming, an
   advancing `03/da` counter keep the link alive.
3. **Physical sticks win.** While the app is flying, the drone ignores the RC sticks — so
   the app reads them itself and immediately releases authority the instant the pilot moves
   them.
4. **No native missions.** The Mini 4K does not accept waypoint-mission uploads
   (`03/82…8b` stay silent), so the app flies to every point itself with stick inputs,
   using an on-board position controller.

Full protocol notes are in [`docs/PROTOCOL.md`](docs/PROTOCOL.md); what works and what does
not is in [`docs/FINDINGS.md`](docs/FINDINGS.md).

## The release gate (important, and not a bypass)

Until the aircraft has been "released" once through DJI Fly, it stays limited to ~30 m
height and ~50 m distance and only accepts app control within ~20 m of the home point —
this was the cause of early "drone won't accept app control" drop-outs. Opening DJI Fly on
the ground, waiting for the camera image and confirming the flight-zone notice clears it;
it comes back after a battery swap. The app **detects** this state, stays inside the
limit, and sends you to DJI Fly — it does not defeat the gate. Once released, flights up to
110 m high and 194 m out were stable.

---

## Features

- Live camera view with the flight display on top: status, radio, satellites and battery in
  the top bar, a roll arc, a horizon line and a gimbal tilt scale in the image, a radar or a
  live map that follows the aircraft, and height, distance, climb and ground speed in one box.
  In mission mode the planned route is drawn on the map. The overlays can be switched off one
  by one, and one button cycles three display modes (everything / battery, radio and flight
  data / image only).
- Manual virtual-stick flight (Cine / Default / Sport profiles).
- On-device detection + tracking (6 modes: follow, orbit, side, lead, fixed-bearing,
  turn-only), short-video moves, search patterns, and profiles.
- Photo missions planned on a map: **orthophoto** (one nadir photo per point) and
  **oblique** (four photos N/E/S/W per point), with a configurable transit tilt.
- Pro camera menu (ISO / shutter / exposure / colour) — the set commands are taken from
  DJI's own classes.
- Camera tilt by command (`04/0c`, 0° / 45° / 90°).
- A "Measure" recorder button that logs everything but video, to tune the controllers
  against the real aircraft after a test flight.
- STOP (hover, pilot takes over) and LAND actions; wind watchdog.

### New in 6.3

Detection on the graphics chip, chosen by the app. **I have not flown 6.3.** The flight code is
that of 6.2.

I wanted cleaner following without carrying a laptop, and hoped the graphics chip of the phone
would compute detection faster than the processor. So I built that in (ncnn over Vulkan next to
ONNX Runtime) and measured. On my devices it is the other way round:

| Device | Graphics chip | Processor | The app uses |
|---|---|---|---|
| Galaxy Tab A7 (Adreno 610) | 179 to 206 ms | 68 to 72 ms | processor |
| Galaxy S9 (Mali-G72) | 99 ms | 32 ms | processor |

So for me 6.3 changes nothing in flight, and I release it for devices where the graphics chip
wins. The app finds that out by itself:

- **It compares first.** Both compute the same pictures. The graphics chip is only used if it
  gives the same result as the processor and is at least 15 % faster.
- **It keeps checking.** Every 30th picture is computed by both. A difference or an error
  switches back to the processor at once.
- **Not in a flight program.** Nothing is compared and nothing switches to the graphics chip
  while the drone follows or flies a mission.
- **A crashing driver is blocked.** If the app ends twice while the graphics chip computes, the
  app stops using it.
- **Setting "Graphics chip"** in the follow sheet (tab "Values", group "Detection"): "Automatic" or
  "Off". "Readings" shows what detection runs on.

That the graphics chip takes over I have only seen in a test on the PC with a stand-in, not on a
real device. The rules, the numbers and how to rebuild the library are in
[`app/gpu/README.md`](app/gpu/README.md).

A side result: on the Galaxy S9 detection takes 34 to 44 ms per picture in the app, on the
Tab A7 75 to 100 ms. A phone with a faster processor helps more than the graphics chip.

The APK is 8 MB larger (20.6 MB).

### New in 6.2

Low flight. **I have not flown it yet.** Everything else is 6.1.

Someone on Reddit asked whether the drone can follow at 1 m height. Until now 3 m was the
lowest. The Mini 4K has a sensor that looks down and reports the distance to the ground, so
I added this, behind two warnings.

- **Switch "Low flight from 1 m"** in the follow sheet. It is off by default, it is never
  saved, and it is off again after the app is closed. To turn it on I have to hold the
  button under a warning.
- **The height comes from the ground sensor**, not from the barometer. The sensor reports up
  to about 10 m. When it reports nothing, the drone climbs to 3 m. When the ground rises,
  the drone climbs ahead of it. Below 4 m it sinks at 0.5 m/s at most. The speed limit in
  low flight is 4 m/s.
- **The sensor only looks down.** The drone does not see fences, bushes, people or animals.
  Over water, tall grass and snow the sensor can be wrong. Use it over an open field with
  short grass only.
- **More distance, because the height no longer protects the person.** In low flight the app
  sets at least 9 m distance and backs off below 6 m.
- **Switch "Smaller distance"** takes that extra margin away, down to 6 m distance and 4 m
  minimum distance, never less. It needs a second warning that I have to hold.

What my simulation showed, with a person who suddenly stops, turns around or runs at the
drone, in 600 runs per case. With the drone model I measured on my Mini 4K: the drone never
came lower than 0.69 m above the ground. With the extra margin it came closer than 4 m to
the person in 8 of 2400 runs and never closer than 3 m. With "Smaller distance" it came
closer than 2 m in 7 of 1200 runs, the closest was 1.27 m. With my older, more sluggish
drone model the numbers are worse: 0.43 m above rising ground, and with "Smaller distance"
closer than 1 m in 9 of 1200 runs, down to contact. A simulation is not a flight. I have
not flown this, so treat it as untested.

With low flight off, the app flies as 6.1 does: my flight simulation gives the same numbers
as before. On the evening of 1 Jan 2027 this was on the release page for a short time as a
second build of 6.1. I took that back, 6.1 is again the build I flew.

### New in 6.1

Three small things that come out of the [orbit flight check](#how-exact-was-that-orbit). The
way the app flies is unchanged.

- **Warnings before a photo mission starts.** The start question now tells me when the photo
  format is 16:9 (4:3 uses the whole sensor) and when the exposure time is longer than 1/30 s
  (the photos may be blurred). On that flight both were the case and I only saw it afterwards.
- **Note for low missions.** Below 25 m the start question reminds me that the aircraft can
  sink 1 to 2 m during a mission without the height readout showing it.
- **The flight log now records where the camera points sideways.** The gimbal reports a yaw
  angle next to its tilt. The app writes it into the log four times a second and at every
  mission photo. I have not checked it against photos yet, so the app does not use it for
  anything. The next photo flight will show whether it can be used to aim the camera better
  at the start of an orbit.

I have flown 6.1. Before the release I checked it in the simulator: the start question with and without the
warnings in three languages, the start from an upright phone, and the update from 6.0.1.

### New in 6.0

A new interface. Flight behaviour, the commands to the drone, the limits and the warning
thresholds are exactly those of 5.5.

- **New look on tablet and phone**: dark glass panels over the live view, one accent colour,
  the Inter typeface with digits of equal width so that numbers do not jump. Every view got
  it: flight view, menus, planner, follow bar, confirmations, big map.
- **Flight view**: a top bar with the state, the flight mode, radio and satellites, and the
  drone battery as a ring with the remaining minutes. In the image a roll arc (green up to
  12°, yellow beyond), the horizon line and the gimbal tilt scale. Bottom left the radar or
  the live map, next to it the flight data: H is the height with climb or sink, D is the
  distance to the home point with the ground speed.
- **STOP and LAND NOW** sit on their own base at the same place in every state, and they are
  not smaller than before. Nothing covers them.
- **Display modes**: the new button at the bottom right switches between everything, image
  only, and battery, radio and flight data, like on a camera. STOP, LAND NOW, messages and
  the on-screen sticks stay in every mode, and so does the top bar while a value is critical.
- **Critical values** are white on red (drone battery, controller battery, radio,
  satellites). Red is reserved for STOP, LAND NOW, a running recording and critical values.
  Nothing is told by colour alone.
- **Tablet**: Photo, Video and AEB sit in a capsule next to the shutter instead of a popup.
  Narrower tablets (1280 dp and below) get their own arrangement, portrait works too.
- **New name and icon**: the app is now called DUML 4K and has its own icon. The package is
  the same, so it installs over 5.x with the same signing key.
- **Frosted glass** (Flight → Display): only offered on Android versions that can blur the
  live view behind the panels, off by default. I have not measured it on a device yet.

**6.0.1** fixes a crash: on a phone, 6.0 stopped with an error right at the start when the
phone was held upright. Tablets were not affected. Only two layout functions changed for it.

What did not change: of the 54 source files of 5.5, 43 are byte-identical in 6.0. In the
other eleven I only changed drawing and layout, and two new files hold the colours and the
frosted glass. In the main file every function that sends, receives or controls is
untouched; I compared them one by one.

### New in 5.5

- **Drone detection**: the app reads the type from the flight data and knows which drone is
  connected (Info → Drone).
- **Mini 2 and Mini 2 SE, step by step**: first a bench test on the ground without propellers
  (flight data, battery, controller sticks, take control and hand it back). Then the
  on-screen sticks, at most 3 m/s and 15 m high, with a check that the drone really moves
  the way it was told on every axis. Only after that are automatic flights unlocked.
- **All other models are display only**: one gate in front of the USB cable makes sure that
  no flight command goes out. STOP and LAND are never blocked while the app could be in control.
- **PC link** (Radio → PC link): passes the live view and flight data to a program on your
  computer, read-only, over `adb`. `tools/observer.py` records, replays, grabs a still and
  exports the track as CSV.
- **Fixed**: a recording you started yourself before the first waypoint was stopped at the
  last one. Now it is left alone.

Detection, the Mini 2 idea and the PC link started in the forks of dennisahlqvist and
WebWalker3D (see [`THIRD_PARTY.md`](THIRD_PARTY.md)).

### New in 5.4

Missions and planner
- **Video in every mission type** (area, building, circle, points, corridor), not only photos.
- **Per-waypoint height, speed and camera tilt**; a **point of interest** the camera keeps
  looking at while the route is flown; **rounded corners** with an adjustable radius.
- Two new mission types: **corridor** (roads, paths, lines) and **facade grid** (a vertical
  photo grid in front of a wall).
- **Height above ground**: waypoint heights follow the terrain instead of the home point.
  Uses public elevation tiles (grid 15–30 m, a few metres of error, no trees or buildings),
  loaded once and cached. Leave generous clearance.
- **Mission library** (up to 30 named missions), **KML and Litchi-CSV import/export**, and
  a **flight preview** in the planner.
- **Own geofence**: draw a polygon in the planner. Missions only start if they lie inside
  it, follow modes and sequences slide along its edge. The way home may cross it; manual
  flight is not limited by it.
- **Yellow circle for the limit without the DJI Fly release**: while the aircraft reports
  that the release is missing, the planner map and the live map show the radius around the
  home point in which it accepts the app, and the planner warns when a plan reaches beyond
  it. This only *shows* the aircraft's own limit; the release gate itself is unchanged.

Flying
- **Follow this device**: follows the tablet's or phone's own GPS instead of the image,
  keeps roughly 10 m or more of distance and stays above head height. Needs the location
  permission.
- **Spotlight**: you fly with the on-screen sticks, the app keeps yaw and camera on the
  tapped target.

Operation
- **Pre-flight check** (link, telemetry, GPS, home point, batteries, card, live view).
- **Flight log and "find the drone"**: flights with duration, height, distance, battery, and
  the last position the aircraft reported, kept across app restarts. Stays on the device.
- **Voice announcements** for battery, height, distance, target loss and the end of an
  automatic flight (needs a text-to-speech engine on the device).
- **Flight data next to a video**: subtitles (SRT) and a track (GPX) written while recording.
- **Feet and miles** for display and announcements.

Besides my own testing, 5.4 passes the offline checks: the full regression run ends with
0 safety violations (plus 22 known non-safety failures: oscillation, framing, one
short-video move); the new tests for missions, geofence, device follow and the
units/announcements/log code pass; the dictionary has no gaps in the six languages.

Planned but **not** built: digital zoom, downloading media from the card and resetting the
home point (each needs an own capture of the command first), a re-identification network,
a detector retrained on aerial images, gestures, and RTMP streaming (the aircraft's stream
has no key frames, so the device would have to re-encode).

### New in 5.1 to 5.3

- **Video in waypoint missions (5.3)**: in the planner's "Points" mode choose Photos / Video /
  None. With Video the app switches the camera to video when the mission starts, begins
  recording at the first waypoint and stops at the last one (before the flight home) or
  as soon as the mission ends for any other reason. The aircraft flies through the points
  without stopping. A recording you started yourself is left alone.

- **Phone layout**: on phones the screen follows DJI Fly's arrangement — small flight data
  bottom-left next to the map, camera values bottom-right, all buttons in the black bars,
  STOP and LAND always in the same place. The tablet layout is unchanged.
- **Language pack**: German, English, Spanish, French, Italian, Portuguese
  (`app/assets/sprachen.txt`, switch under Info → Language; unknown device language falls
  back to English). The translations have **not** been reviewed by native speakers.
- **Battery stop for automatic flight is adjustable** (5–50 %, default 30 %), the return
  reserve from 5 %. This only concerns missions and tracking; the distance- and
  height-dependent return reserve still applies on top. Going below ~15 % leaves little
  margin in wind or far out — your call, your risk.
- **Tracking**: "the target suddenly looks different" now only asks you to re-tap when
  another object of the same kind was actually close by; a lone subject whose appearance
  drifts (light, pose, viewing angle) is simply re-learned.
- **Live view after switching back from DJI Fly**: after DJI
  Fly the aircraft streamed H.265 with gradual refresh and no key frame at all in the session
  I logged, so a decoder has nothing clean to start from. The app now requests a key frame
  (`02/b3`) and starts decoding at the next parameter sets. With that the picture came back
  on my Galaxy Tab A7 (seen on the screen, no log of it yet). On my Redmi Note 11S it stayed
  black with 5.2: its MediaTek HEVC decoder delivered no picture at all (logged). Since 5.3
  the app switches to Android's software HEVC decoder when the hardware decoder delivers
  nothing. The source still carries
  diagnostic logging for it (`H265KOPF`, `VENC-GET`). Without DJI Fly in between (H.264) the live view works as before.

### Mountain mode (off by default)

Raises **only the app's own** soft ceiling for the manual + return-path case; it requires
an explicit "I take responsibility" confirmation, resets to off on every app start, and
shows a 120 m warning. It does **not** change the aircraft's firmware limit — the app still
reads that limit and tells you to change it in DJI Fly yourself if you really mean to.
Tracking and missions stay disabled in mountain mode.

---

## Screenshots

All images are real, unretouched screenshots of version 6.0 on an Android in tablet and phone
size. They show the test build: same code, but the built-in simulator instead of a drone and
a still aerial photo as the live view. The map shows a random place in Berlin; it is only a
background for the pictures, not a place to fly (map data © basemap.de / BKG, ©
OpenStreetMap).

**Flight view on a phone.** The buttons sit in the bars next to the image, STOP and LAND NOW
between flight data and camera values.

![Flight view on a phone](docs/img/flight_phone.jpg)

**Display modes.** One button at the bottom right: everything, then image only, then battery,
radio and flight data.

<table>
<tr>
<td width="33%"><img src="docs/img/flight_tablet.jpg" alt="Display mode: everything"><br><sub><em>Everything</em></sub></td>
<td width="33%"><img src="docs/img/view_clean.jpg" alt="Display mode: image only"><br><sub><em>Image only. STOP and LAND NOW stay.</em></sub></td>
<td width="33%"><img src="docs/img/view_data.jpg" alt="Display mode: battery, radio and flight data"><br><sub><em>Battery, radio and flight data</em></sub></td>
</tr>
</table>

**Live map and on-screen sticks.**

<table>
<tr>
<td width="50%"><img src="docs/img/map_large.jpg" alt="Large live map"><br><sub><em>Tap the small map to enlarge it. It follows the aircraft and shows the mission points.</em></sub></td>
<td width="50%"><img src="docs/img/vstick_tablet.jpg" alt="On-screen sticks"><br><sub><em>On-screen sticks (V-Stick). The flight data move between the sticks.</em></sub></td>
</tr>
</table>

**Map mission planner, built into the app.** Draw an area for a photo grid (orthophoto or
oblique meander) or drop a point to orbit; the app then flies every waypoint itself, since the
Mini 4K accepts no native mission uploads.

<table>
<tr>
<td width="50%"><img src="docs/img/planner_grid.jpg" alt="Area mapping-grid mission"><br><sub><em>Area → orthophoto grid. Line spacing comes from the overlap and altitude you set: 75 photos, about 650 m, about 12 min here.</em></sub></td>
<td width="50%"><img src="docs/img/planner_circle.jpg" alt="Orbit mission"><br><sub><em>Point → orbit. The gimbal faces the centre and takes a photo at every step around the circle.</em></sub></td>
</tr>
</table>

**Menus.** Flight profiles with a return-battery estimate, the camera menu, the radio page
(with the root-only "refuse charging" option that spares the controller's battery, the PC link
and live-view streaming to VLC on the LAN), and the follow page.

<table>
<tr>
<td width="25%"><img src="docs/img/menu_flight.jpg" alt="Flight menu"></td>
<td width="25%"><img src="docs/img/menu_camera.jpg" alt="Camera menu"></td>
<td width="25%"><img src="docs/img/menu_radio.jpg" alt="Radio menu"></td>
<td width="25%"><img src="docs/img/menu_follow.jpg" alt="Follow menu"></td>
</tr>
</table>

---

## Build and run

You build the APK yourself — see **[`BUILD.md`](BUILD.md)**. In short:

1. `./fetch-deps.sh` — downloads the official ONNX Runtime 1.22.0 Android runtime.
2. Point the build at a toolchain (JDK 17, Android SDK build-tools 34.0.0, platform
   android-33) and run `app/build.sh`. There is no Gradle; it is a plain
   aapt2 → javac → d8 → zipalign → apksigner pipeline.
3. Install on an Android device, plug in the RC-N1C, and Android will offer the app
   ("DUML 4K").

A prebuilt APK is attached to the GitHub **release** for convenience. It is **debug-signed**
— rebuild and sign it with your own key if you want to trust it.

Root is **not** required to fly: the accessory link is plain rootless AOA. The app only
uses root, if present, to auto-stop DJI Fly when it launches; without root you just close
DJI Fly yourself.

Hardware and the passive tap used during reverse engineering are described in
[`docs/WIRING.md`](docs/WIRING.md). The `tools/` folder holds the passive DUML analysis
scripts (codec, recorder, decoder) used to work the protocol out. `planner/` is a
standalone offline Leaflet map planner that exports a mission file.

---

## How can you contribute?

I only own a Mini 4K. For every other drone I depend on what you send me.

- **Open a PR.** Fixes, features, docs, translations (`app/assets/sprachen.txt`, native
  speakers wanted).
- **Send me dumps.** A dump is a recording of what your drone and controller say to each
  other. It shows me what your model does differently. I check every dump I get and work it
  into the app.
- **Or fork this repo and put your dumps into your fork.** I go through the forks, a good
  part of 5.5 came from there.

### Make your own dump, step by step

No flight needed. You need an Android phone, a computer with
[adb](https://developer.android.com/tools/adb) and Python 3, and this repository.

1. **Take the propellers off.**
2. Install the APK from the [latest release](https://github.com/swigggis/dji-mini4k-app/releases/latest).
   Close DJI Fly, switch on controller and drone, plug the phone into the controller and open
   the app.
3. Tap **Measure** on the right. The button turns red and counts the time.
4. For about two minutes: push one stick at a time slowly to every end (never both into the
   lower corners, that starts the motors), turn the camera wheel, take a photo and a short
   video with the buttons on the controller, go through the flight modes.
5. Tap **Measure** again. It says "Measurement saved".
6. Copy it to the computer:
   `adb pull /sdcard/Android/data/de.mini4k.bruecke/files/messung`
7. Clean it: `python3 tools/scrub_dump.py messung/*.m4k.gz`

   **The raw file contains your GPS position and serial numbers, so please never upload it.**
   The script takes out position, serial numbers, Wi-Fi name and password, checks the result
   and writes a `.clean.duml.gz`.
8. Put the `.clean.duml.gz` into `dumps/<your drone>/`, add a few lines (drone, controller,
   firmware, phone) and open a PR. Or push it to your fork.

### Even better: record DJI Fly (rooted phone)

The app only sees what a drone reports by itself. Which commands it *accepts* shows up only
when DJI Fly talks to it. With root and `strace` on the phone:

```
adb push tools/record_dji_fly.sh /data/local/tmp/
adb shell su -c "sh /data/local/tmp/record_dji_fly.sh 120"
adb pull /data/local/tmp/dji-dump
python3 tools/strace2duml.py dji-dump capture.duml
python3 tools/scrub_dump.py capture.duml
```

Use DJI Fly during the 120 seconds, one thing at a time (photo, video, zoom, gimbal, settings)
and write down the order. How it works, and a way without root, is in
[`docs/WIRING.md`](docs/WIRING.md).

---

## Repository layout

```
app/        Android app source (package de.mini4k.bruecke), no Gradle
planner/    standalone Leaflet mission planner (exports mission JSON)
tools/      passive DUML analysis tools (Python) + opcode name table, scrub_dump.py
dumps/      cleaned recordings of other drones (yours are welcome)
docs/       PROTOCOL, FINDINGS, WIRING, FIRST-FLIGHT, video clips, flight check of 1 Jan 2027
BUILD.md    toolchain + build instructions
fetch-deps.sh  downloads ONNX Runtime (MIT)
app/gpu/    detection on the graphics chip: source, prebuilt library, how the app decides
```

A note on language: this documentation is in English; the app's interface is written in
German and translated at display time (six languages, see above); the inline code comments
are in German (my language). The protocol itself is
documented in English in `docs/`.

## Support

If this project is useful to you, you can support my work on Ko-fi:
[ko-fi.com/swiggis](https://ko-fi.com/swiggis)

## License and credits

Project code: **GPL-3.0** (see [`LICENSE`](LICENSE)) — anything you distribute that builds on
it must stay open under the same license. Third-party components and the sources of
the protocol knowledge are credited in [`THIRD_PARTY.md`](THIRD_PARTY.md) — notably the
ONNX Runtime (MIT), the NanoDet-Plus model (Apache-2.0), Leaflet (BSD-2), the Inter typeface
(SIL Open Font License 1.1), and the `dji-firmware-tools` project, whose opcode table the
human-readable names come from.
