"""Recomputes the orbit statistics from fotopositionen.csv. Needs only numpy."""
import csv, os
import numpy as np

rows = list(csv.DictReader(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "fotopositionen.csv"))))

def circle(p):
    """Least-squares circle fit: centre, radius."""
    a = np.linalg.lstsq(np.c_[2 * p, np.ones(len(p))], (p ** 2).sum(1), rcond=None)[0]
    return a[:2], np.sqrt(a[2] + a[0] ** 2 + a[1] ** 2)

def wrap(a):
    return (a + 180) % 360 - 180

def spread(x):
    return f"std {x.std():.2f}, max {np.abs(x - x.mean()).max():.2f}"

for key, name in (("tief", "Low orbit"), ("hoch", "High orbit")):
    d = {k: np.array([float(r[k]) for r in rows if r["kreis"] == key]) for k in rows[0] if k != "kreis"}
    p = np.c_[d["bild_x_m"], d["bild_y_m"]]
    g = np.c_[d["gps_x_m"], d["gps_y_m"]]
    c, r = circle(p)
    cg, rg = circle(g)
    v = p - c
    dr = np.hypot(*v.T) - r
    dg = np.hypot(*(g - cg).T) - rg
    step = np.abs(np.degrees(np.diff(np.unwrap(np.arctan2(v[:, 1], v[:, 0])))))
    to_centre = np.degrees(np.arctan2(-v[:, 0], -v[:, 1]))          # compass bearing to the centre
    cam = wrap(d["kamera_richtung_grad"] - to_centre)
    drone = wrap(d["drohne_richtung_grad"] - to_centre)
    miss = np.hypot(*v.T) * np.sin(np.radians(cam))
    lean = np.degrees(np.arctan(np.hypot(np.tan(np.radians(d["drohne_nick_grad"])), np.tan(np.radians(d["drohne_roll_grad"])))))
    z = d["bild_z_m"]
    dt = np.diff(d["zeit_s"])
    print(f"{name}: {len(p)} photos in {d['zeit_s'][-1] - d['zeit_s'][0]:.0f} s, one every {dt.mean():.1f} s, path {np.hypot(*np.diff(p, axis=0).T).sum():.0f} m")
    print(f"  radius from photos   {r:.2f} m   ({spread(dr)} m)")
    print(f"  radius from GPS      {rg:.2f} m   ({spread(dg)} m)")
    print(f"  angle step           {step.mean():.2f} deg ({spread(step)} deg)")
    print(f"  barometer height     {d['baro_hoehe_m'].mean():.2f} m   ({spread(d['baro_hoehe_m'])} m)")
    print(f"  height change photos {z[-3:].mean() - z[:3].mean():+.2f} m  (mean of last 3 minus first 3)")
    print(f"  drone heading error  {drone.mean():+.2f} deg ({spread(drone)} deg)")
    print(f"  camera heading error {cam.mean():+.2f} deg ({spread(cam)} deg), misses centre by {miss.mean():+.2f} m (minus = left)")
    print(f"  lean angle           mean {lean.mean():.1f} deg, max {lean.max():.1f} deg\n")
