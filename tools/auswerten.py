#!/usr/bin/env python3
"""python3 auswerten.py capture.duml            timeline: markers, flight modes, commands of the app
   python3 auswerten.py capture.duml --liste    all packet types with their count
Reads .duml and .duml.gz. Raw recordings contain your GPS position and serial numbers: run scrub_dump.py before sharing one."""
import argparse, collections, gzip, json, struct, time
from pathlib import Path
from duml import GERAET, pakete

MODUS = {1: "ATTI", 6: "GPS", 9: "HOTPOINT", 11: "AUTO-START", 12: "LANDUNG", 14: "WEGPUNKTE", 15: "RUECKKEHR", 17: "JOYSTICK",
         31: "SPORT", 41: "MOTORSTART", 43: "CINE"}
NAMEN = json.loads(Path(__file__).with_name("namen.json").read_text())


def lesen(pfad):
    with open(pfad, "rb") as f:
        gepackt = f.read(2) == b"\x1f\x8b"
    with (gzip.open if gepackt else open)(pfad, "rb") as f:
        if f.read(8) != b"DUMLTAP1":
            raise SystemExit("keine Mitschnitt-Datei")
        while len(k := f.read(13)) == 13:
            t, ri, n = struct.unpack("<dBI", k)
            d = f.read(n)
            if len(d) < n:
                return
            yield t, ri, d


def name(cs, ci):
    return NAMEN.get(f"{cs:02x}/{ci:02x}", "?")


def ereignisse(pfad, oft=20):
    """Zeitablauf. App-Befehle, die ueber 'oft'-mal kommen, erscheinen nur beim ersten Mal."""
    n, modus, defekt = collections.Counter(), None, 0
    for t, ri, d in lesen(pfad):
        if ri == 2:
            yield t, "MARKE", d.decode(errors="replace")
            continue
        for p in pakete(d):
            if p is None:
                defekt += 1
                continue
            src, dst, _, typ, cs, ci, daten = p
            if ri == 0 and (cs, ci) == (3, 0x43) and len(daten) >= 31:
                m = daten[30] & 0x7F
                if m != modus:
                    modus = m
                    yield t, "MODUS", MODUS.get(m, f"Nr. {m}")
            elif ri == 1 and not typ & 0x80:
                k = (dst, cs, ci)
                n[k] += 1
                if n[k] <= oft:
                    yield t, "APP", (f"-> {GERAET.get(dst & 31, dst & 31)} {cs:02x}/{ci:02x} {name(cs, ci)} "
                                     f"[{daten.hex()}]" + (" (weitere ausgeblendet)" if n[k] == oft else ""))
    if defekt:
        yield t, "HINWEIS", f"{defekt} defekte Pakete"


def main():
    a = argparse.ArgumentParser()
    a.add_argument("datei")
    a.add_argument("--liste", action="store_true")
    a = a.parse_args()
    if a.liste:
        z = collections.Counter()
        for _, ri, d in lesen(a.datei):
            if ri < 2:
                z.update((ri, p[0] & 31, p[1] & 31, p[4], p[5]) for p in pakete(d) if p)
        for (ri, s, e, cs, ci), n in z.most_common():
            print(f"{n:7d}  {'RC   ' if ri == 0 else 'Handy'} {GERAET.get(s, s)} -> {GERAET.get(e, e)}  {cs:02x}/{ci:02x} {name(cs, ci)}")
        return
    t0 = None
    for t, art, text in ereignisse(a.datei):
        t0 = t0 or t
        print(f"{time.strftime('%H:%M:%S', time.localtime(t))} +{t - t0:7.2f}s  {art:7s} {text}")


if __name__ == "__main__":
    main()
