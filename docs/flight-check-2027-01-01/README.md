# Flight check: two automatic orbits with the DJI Mini 4K

My app (v5.5) flew two orbit missions back to back on 1 January 2027 and took 96 photos. I then measured from the
photos how well the aircraft really kept to the circles. Everything here is for review; nothing
has been changed in the app.

![Orbits](orbits.png)

## Result

| | Low orbit | High orbit |
|---|---|---|
| Photos | 60 in 408 s | 36 in 325 s |
| Radius, from photos | 50.19 m | 79.26 m |
| Typical deviation from a perfect circle (standard deviation) | 15 cm | 31 cm |
| Largest deviation | 45 cm | 68 cm |
| Angle between photos | 5.99° ± 0.17° | 9.98° ± 0.11° |
| Height reported by the barometer | 50.0 m, within 0.4 m | 70.0 m, within 0.4 m |
| Height change according to the photos | −1.7 m | −1.1 m |
| Camera aimed past the centre, on average | 2.1 m to the left | 2.6 m to the left |
| Lean angle | 7° mean, 11° max | 9° mean, 12° max |

The lean pointed the same way all the time, which fits a steady wind. Wind speed was not measured.

## What could be improved in the app

1. **Camera direction at the start.** In the low orbit the camera pointed 9–10° further left than
   the heading the aircraft reported. This faded to about 2° within roughly 80 seconds and later
   moved between 0° and 3.5°. It is **not a constant offset, so a fixed correction would be wrong**.
   The cause is open: the heading estimate settling after take-off, or the gimbal. Worth checking
   in the flight log: reported heading and gimbal yaw during the first two minutes.
2. **Warn before the start** when the photo format is 16:9 or the shutter is slow. These photos
   were 16:9 at 1/10 s and 1/8 s. 4:3 gives a third more image area.
3. **Do not trust the height to the metre.** According to the photos the aircraft sank 1–2 m per
   orbit while the barometer stayed level. Low orbits need spare clearance.

Since app v6.1: points 2 and 3 are in the start question of a mission (a warning for 16:9 and
for exposure times longer than 1/30 s, a note for missions below 25 m). For point 1 the app
now writes the gimbal's yaw angle into the flight log, so the next photo flight can show what
causes it. The camera aiming itself is unchanged.

## How it was measured

- The camera positions come from a photogrammetric reconstruction (OpenDroneMap 3.5.6). All 96
  photos ended up in one model, with a mean image error of 1.16 pixels.
- The scale comes from the aircraft's GPS. The road markings in the model repeat every 11.97 m; I
  assumed the usual 12 m, which would be an error of 0.3 %.
- A circle was fitted to each orbit by least squares.

## Limits, please keep these when quoting the numbers

- One flight on one day, in the open and with a clear sky. It says nothing about flying between
  buildings, under trees or in gusts.
- "15 and 31 cm" is how round the circles were, not how accurate the position on the map is. That
  was not checked and is likely to be a few metres, as usual for this kind of GPS.
- No tape measurement and no independent height reference.
- The photos put the two orbits 17.1 m apart in height, the barometer 20.0 m. The photos fit
  together much worse if the barometer value is forced on them, but the gap is not fully explained.
- The flight was flown with app **v5.5**. No "Measure" recording ran during the flight, so the
  app's own log of heading and gimbal is missing for it.

## Files

| File | Content |
|---|---|
| `orbits.png` | The chart above |
| `fotopositionen.csv` | One row per photo |
| `analyse.py` | Recomputes the numbers in the table, needs only Python and numpy |
| `results.txt` | Output of `analyse.py` |

Columns of the CSV: `kreis` orbit (`tief` low, `hoch` high), `nr` photo number, `zeit_s` seconds
since the first photo, `bild_x/y/z_m` position from the photos (x east, y north, z relative to the
first photo), `gps_x/y_m` position from GPS, `baro_hoehe_m` height above take-off,
`drohne_richtung_grad` reported heading, `kamera_richtung_grad` camera direction from the photos,
`kamera_neigung_grad` camera tilt, `drohne_nick/roll_grad` aircraft pitch and roll. All positions
are relative to the centre of the low orbit. Coordinates of the site, serial numbers and photos are
left out on purpose.
