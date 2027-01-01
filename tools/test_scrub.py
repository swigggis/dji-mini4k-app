"""python3 test_scrub.py   checks scrub_dump.py with made-up data (place, serial numbers and names are invented)"""
import gzip, io, math, random, struct, subprocess, sys, tempfile
from pathlib import Path
import scrub_dump as s
from duml import bauen

HERE = Path(__file__).resolve().parent
SN, WIFI, PW = b"1ZNBK7Q00C04XY", b"DJI-MINI9-7C04XY", b"ab12cd34"


def packets(la, lo, rnd):
    def rad(a, o):
        return struct.pack("<dd", math.radians(o), math.radians(a))
    for i in range(400):
        a, o = la + i * 1e-5, lo - i * 2e-5
        noise = bytes(rnd.randrange(256) for _ in range(40))
        yield 0, bauen(3, 2, i, 0, 3, 0x43, rad(a, o) + noise[:31] + bytes([2, 88]) + noise[:4])
        yield 0, bauen(3, 2, i, 0, 3, 0x44, rad(la, lo) + bytes(36) + SN + bytes(12))
        yield 1, bauen(2, 3, i, 0x40, 3, 0x20, b"\x03" + struct.pack("<iiI", round(a * 1e6), round(o * 1e6), 1800000000))
        yield 0, bauen(1, 2, i, 0, 2, 0x80, noise)                                                         # camera: stays as it is
        yield 0, bauen(3, 2, i, 0, 3, 0x99, noise[:5] + struct.pack("<ii", round(a * 1e7), round(o * 1e7)) + noise[:6])   # unknown, pair
        yield 0, bauen(3, 2, i, 0, 3, 0x98, struct.pack("<f", a) + bytes(30) + struct.pack("<f", o))         # unknown, far apart
        yield 1, bauen(2, 3, i, 0x40, 3, 0x31, struct.pack(">dd", a, o))                                    # big endian
        yield 0, bauen(7, 2, i, 0x80, 7, 0x07, b"\0\x10" + WIFI)
        yield 0, bauen(7, 2, i, 0x80, 7, 0x0E, b"\0\x08" + PW)
        yield 0, bauen(6, 2, i, 0, 6, 0x50, b"\1" + SN[-6:] + b"\2")                                        # part of the serial number
        yield 0, bauen(3, 2, i, 0x80, 3, 0x34, b"\0" + (b"DJI Mini 2 SE" if i % 2 else b"Erika's drone").ljust(32, b"\0"))
        yield 0, bauen(3, 2, i, 0x80, 3, 0xF7, b"\0g_config.flying_limit.max_height_0")
        yield 0, bauen(3, 2, i, 0x01, 3, 0x55, b"encrypted content")


def main():
    rnd, bad = random.Random(5), 0
    with tempfile.TemporaryDirectory() as tmp:
        for la, lo in ((40.0123, -75.0456), (-33.8612, 151.2099), (51.4779, -0.0015), (0.0203, 32.5), (64.13, -21.9), (37.5, 127.03)):
            ev = list(packets(la, lo, rnd))
            tap = Path(tmp, "a.duml")
            tap.write_bytes(b"DUMLTAP1" + b"".join(struct.pack("<dBI", 1.8e9 + i / 100, ri, len(b)) + b for i, (ri, b) in enumerate(ev)))
            app, out = Path(tmp, "b.m4k.gz"), io.BytesIO()
            out.write(b"M4KM1\n")
            rows = [(b"E", f"mission {la} {lo} {SN.decode()}".encode()), (b"L", f"at {la:.5f}".encode()), (b"M", b"Merker")]
            rows += [(b"T", struct.pack(">i", 5) + b"\x55\xcc\x49\x57" + struct.pack("<I", len(b)) + b) if ri else (b"R", b) for ri, b in ev]
            for i, (k, b) in enumerate(rows):
                out.write(struct.pack(">cQI", k, 10 ** 9 + i * 10 ** 4, len(b)) + b)
            app.write_bytes(gzip.compress(out.getvalue())[:-20])  # cut off, as after a crash
            for f in (tap, app):
                r = subprocess.run([sys.executable, str(HERE / "scrub_dump.py"), str(f)], capture_output=True, text=True)
                clean = Path(tmp, f.name.split(".")[0] + ".clean.duml.gz")
                err = []
                if r.returncode or not clean.exists():
                    err.append("no result: " + r.stdout + r.stderr)
                else:
                    data = gzip.decompress(clean.read_bytes())
                    got = [x for _, ri, b in s.read(clean) if ri < 2 for x in s.frames(b)]
                    for what in (SN, SN[-6:], WIFI, PW, b"Erika", b"encrypted", str(la).encode(), tap.name.encode()):
                        if what in data:
                            err.append(f"left: {what!r}")
                    for i, x in enumerate(got):
                        c, d, o = (x[9], x[10]), x[11:-2], ev[i][1]
                        if x[:11] != o[:11]:
                            err.append("header changed")
                        if c == (2, 0x80) and not s.SERIAL.search(o[11:-2]) and not s.TEXT.search(o[11:-2]) and d != o[11:-2]:
                            bad_cam = sum(p != q for p, q in zip(d, o[11:-2]))
                            if bad_cam > 16:
                                err.append("camera packet damaged")
                        if c == (3, 0x43):
                            if d[16:] != o[27:-2] and d[47:49] != o[58:60]:
                                err.append("flight data damaged")
                            a1, o1 = s.latlon(3, 0x43, d)
                            k = i // 13
                            north, east = (a1 - s.SEA[0]) * 111195, (o1 - s.SEA[1]) * 111195 * math.cos(math.radians(s.SEA[0]))
                            if abs(north - k * 1.11195) > 0.05 or abs(east + k * 2.2239 * math.cos(math.radians(la))) > 0.05:
                                err.append(f"shape of the flight changed {north} {east}")
                        vals = []
                        if c == (3, 0x99):
                            vals = [v / 1e7 for v in struct.unpack_from("<ii", d, 5)]
                        elif c == (3, 0x98):
                            vals = [struct.unpack_from("<f", d, 0)[0], struct.unpack_from("<f", d, 34)[0]]
                        elif c == (3, 0x31):
                            vals = struct.unpack(">dd", d)
                        if vals and abs(vals[0] - la) < 0.2 and abs(vals[1] - lo) < 0.2:
                            err.append(f"position left in {c[0]:02x}/{c[1]:02x}")
                        if c == (3, 0xF7) and b"max_height" not in d:
                            err.append("parameter name lost")
                        if c == (3, 0x34) and (b"DJI Mini 2 SE" in d) != (i // 13 % 2 == 1):
                            err.append("model name")
                    if len(got) < 0.95 * len(ev):
                        err.append(f"packets missing: {len(got)} of {len(ev)}")
                    if "drone type: 88" not in r.stdout:
                        err.append("type not recognised")
                print(f"{la:9.4f} {lo:9.4f}  {f.suffixes[0]:5s} {'ok' if not err else 'FAIL ' + '; '.join(sorted(set(err)))[:600]}")
                bad += bool(err)
                clean.unlink(missing_ok=True)
    print("all good" if not bad else f"{bad} failed")
    return bad


if __name__ == "__main__":
    sys.exit(main())
