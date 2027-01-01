#!/usr/bin/env python3
"""Clean a recording so that it can be shared.

  python3 scrub_dump.py messung-20270101-120000.m4k.gz    recorded with "Measure" in the app
  python3 scrub_dump.py capture.duml                       made with strace2duml.py or mitschnitt.py

Writes NAME.clean.duml.gz next to the input (the input is not changed). auswerten.py reads the result.

- Only DUML packets are kept. Settings, missions, log and touches from the app's file are dropped.
- Sticks, camera, flight controller, gimbal, controller, vision and battery state keep their content.
  Every other packet (Wi-Fi, activation, accounts, flight zones, ...) is filled with zeros, only its
  number and length stay visible.
- Positions are moved to a point in the Atlantic: the shape of the flight stays, the place is gone.
- Serial numbers and names are overwritten with X, times start at 0.
- The result is read again and searched for all of this. If anything is left, no file is written."""
import argparse, bisect, collections, gzip, math, re, struct, sys, zlib
from pathlib import Path
from duml import crc8, crc16

SEA = (45.0, -30.0)
# set -> commands that keep their content (None = all) and the exceptions
OPEN = {0x00: {0x00, 0x01}, 0x01: None, 0x02: None, 0x03: None, 0x04: None, 0x06: None, 0x0A: None, 0x0C: None, 0x0D: {0x02, 0x03}}
CLOSED = {0x02: {0x54, 0x58, 0x59, 0x84},
          0x03: {0x03, 0x04, 0x05, 0x0D, 0x1C, 0x36, 0x37, 0x38, 0x3D, 0x3F, 0x41, 0x42, 0x47, 0x49, 0x57, 0x61, 0x62, 0x6C, 0x70, 0x71,
                 0x72, 0xA0, 0xCD, 0xCE, 0xCF, 0xD7, 0xF6},
          0x06: {0x08, 0x09, 0x0A, 0x0B, 0x1B, 0x1C, 0x30}}
MODEL = re.compile(rb"DJI (Mini|Air|Mavic|Neo|Flip|Avata|FPV|Spark|Phantom|Inspire)[ 0-9A-Za-z]{0,10}")
SERIAL = re.compile(rb"(?=[0-9A-Z]*[0-9])[0-9A-Z]{10,}")
TEXT = re.compile(rb"[0-9A-Za-z@._ :\-]{12,}")
PARAM = re.compile(rb"[a-z][a-z0-9]*[_.][a-z0-9_.]*")
# how a coordinate may be written: struct format, units per degree
ENC = [("<d", math.pi / 180), ("<d", 1), ("<f", math.pi / 180), ("<f", 1), ("<i", 1e6), ("<i", 1e7), (">d", math.pi / 180), (">d", 1),
       (">i", 1e6), (">i", 1e7)]
NEAR = 0.1  # degrees around a known place
# Layout known from my own recordings (sticks, OSD, home, gimbal, camera state, battery): a single hit in there is a coincidence
KNOWN = {(0x01, 0x0A), (0x02, 0x80), (0x02, 0x81), (0x03, 0x2A), (0x03, 0x43), (0x03, 0x44), (0x03, 0x80), (0x03, 0x8E), (0x03, 0xDA),
         (0x04, 0x05), (0x04, 0x0C), (0x0D, 0x02)}


def read_app(raw):
    """Recording of the app: (time, direction, data). Direction 0 = from the drone, 1 = from the app, 2 = marker."""
    d, buf, head = zlib.decompressobj(31), b"", False
    for o in range(0, len(raw) + 1, 1 << 16):
        try:
            buf += d.decompress(raw[o:o + (1 << 16)])
        except zlib.error:
            break  # cut off file: use what is there
        i = 0 if head else 6
        head = True
        while len(buf) - i >= 13:
            kind, t, n = struct.unpack_from(">cQI", buf, i)
            if len(buf) - i < 13 + n:
                break
            b = buf[i + 13:i + 13 + n]
            i += 13 + n
            if kind == b"R":
                yield t / 1e6, 0, b
            elif kind == b"T":
                yield t / 1e6, 1, b[12:]
            elif kind == b"M":
                yield t / 1e6, 2, b"marker"
        buf = buf[i:]


def read_tap(raw):
    i = 8
    while len(raw) - i >= 13:
        t, ri, n = struct.unpack_from("<dBI", raw, i)
        if len(raw) - i < 13 + n:
            return
        yield t, ri, raw[i + 13:i + 13 + n]
        i += 13 + n


def read(path):
    raw = Path(path).read_bytes()
    if raw[:2] == b"\x1f\x8b":
        try:
            start = zlib.decompressobj(31).decompress(raw[:4096], 8)
        except zlib.error:
            start = b""
        if start[:6] == b"M4KM1\n":
            return read_app(raw)
        raw = gzip.decompress(raw) if start[:8] == b"DUMLTAP1" else b""
    if raw[:8] != b"DUMLTAP1":
        raise SystemExit(f"{path}: not a recording (.m4k.gz from the app or .duml)")
    return read_tap(raw)


def frames(b):
    i = 0
    while i + 13 <= len(b):
        n = (b[i + 1] | b[i + 2] << 8) & 0x3FF
        if b[i] != 0x55 or n < 13 or i + n > len(b) or crc8(b[i:i + 3]) != b[i + 3] or crc16(b[i:i + n - 2]) != b[i + n - 2] | b[i + n - 1] << 8:
            i += 1
            continue
        yield b[i:i + n]
        i += n


def is_open(typ, cs, ci):
    if typ & 0x0F:  # encrypted: nobody can check what is in it
        return False
    return cs in OPEN and (OPEN[cs] is None or ci in OPEN[cs]) and ci not in CLOSED.get(cs, ())


def latlon(cs, ci, d):
    """Position in the two packets that always carry one, in degrees"""
    if cs == 3 and ci in (0x43, 0x44) and len(d) >= 16:
        lo, la = (math.degrees(x) if abs(x) < 7 else 999 for x in struct.unpack_from("<dd", d, 0))
        if abs(la) <= 90 and abs(lo) <= 180 and (abs(la) > 0.001 or abs(lo) > 0.001):
            return la, lo


def places(packets):
    """Every area that occurs, as the centre of a 0.05 degree square"""
    z = {latlon(p[0][9], p[0][10], p[1]) for p in packets}
    return sorted({(round(a / 0.05) * 0.05, round(o / 0.05) * 0.05) for a, o in z - {None}})


def moved(la, lo, first):
    """Same distance in metres from the sea point as from the first position; everything far away lands on the point"""
    dx, dy = (lo - first[1]) * math.cos(math.radians(first[0])) / math.cos(math.radians(SEA[0])), la - first[0]
    return (SEA[0] + dy, SEA[1] + dx) if abs(dx) < 0.5 and abs(dy) < 0.5 else SEA


def top(fmt, v):
    """First 16 bits of a number as a sortable value"""
    b = struct.pack(">" + fmt[1], int(v) if fmt[1] == "i" else v)
    return struct.unpack(">h" if fmt[1] == "i" else ">H", b[:2])[0]


def find(packets, known):
    """Hidden positions: latitude and longitude of a known place written the same way, close together in one packet or always
    at the same spots of a command. Returns {packet: {(offset, format, unit, axis): degrees}}"""
    idx = [i for i, p in enumerate(packets) if p[2]]
    if not idx or not known:
        return {}
    start, blob, n = [], [], 0
    for i in idx:
        start.append(n)
        blob.append(packets[i][1])
        n += len(packets[i][1])
    blob, out = b"".join(blob), collections.defaultdict(dict)
    groups = collections.defaultdict(list)
    for i in idx:
        groups[packets[i][0][9:11]].append(i)

    def value(d, o, fmt, unit, axis):
        """Degrees at this spot if they fit one of the places; the two known fields of 03/43 and 03/44 are already done"""
        v = struct.unpack_from(fmt, d, o)[0] / unit
        return v if abs(v) > 1e-6 and any(abs(v - k[axis]) <= NEAR for k in known) else None

    for fmt, unit in ENC:
        size, le, hit = struct.calcsize(fmt), fmt[0] == "<", collections.defaultdict(dict)
        # around 0 every small number would match, so search for the other axis there and look for this one next to it
        zero = [any(abs(k[x]) <= 2 * NEAR for k in known) for x in (0, 1)]
        axis = 1 if zero[0] and not zero[1] else 0
        pat = set()
        for k in known:
            a, b = top(fmt, (k[axis] - NEAR) * unit), top(fmt, (k[axis] + NEAR) * unit)
            pat |= {struct.pack(">H", x & 0xFFFF) for x in range(min(a, b), max(a, b) + 1)}
        rx = re.compile(b"(?=" + b"|".join(re.escape(x[::-1] if le else x) for x in sorted(pat)) + b")", re.S)
        for m in rx.finditer(blob):
            o = m.start() - (size - 2 if le else 0)
            j = bisect.bisect_right(start, o) - 1
            if o < 0 or o + size > (start[j + 1] if j + 1 < len(start) else n):
                continue
            i, q = idx[j], o - start[j]
            if q < first_free(packets[i][0]):
                continue
            v = value(blob, o, fmt, unit, axis)
            if v is not None:
                hit[i][q] = v
        spots = collections.Counter((packets[i][0][9:11], q) for i, h in hit.items() for q in h)
        for i, h in hit.items():
            d, low = packets[i][1], first_free(packets[i][0])
            if tuple(packets[i][0][9:11]) in KNOWN:
                continue
            for q, v in h.items():
                for r in range(max(low, q - 16), min(len(d) - size, q + 16) + 1):
                    w = value(d, r, fmt, unit, 1 - axis) if abs(r - q) >= size else None
                    if w is not None:
                        out[i][(q, fmt, unit, axis)], out[i][(r, fmt, unit, 1 - axis)] = v, w
        for (c, q), z in spots.items():
            g = groups[c]
            if z < 5 or z <= 0.2 * len(g):
                continue
            low, other = first_free(packets[g[0]][0]), collections.defaultdict(dict)
            for i in g:
                for r in range(low, len(packets[i][1]) - size + 1):
                    w = value(packets[i][1], r, fmt, unit, 1 - axis) if abs(r - q) >= size else None
                    if w is not None:
                        other[r][i] = w
            for r, h in other.items():
                if len(h) >= 5 and len(h) > 0.2 * len(g):
                    for i, w in h.items():
                        out[i][(r, fmt, unit, 1 - axis)] = w
                    for i in g:
                        if q in hit.get(i, ()):
                            out[i][(q, fmt, unit, axis)] = hit[i][q]
    return out


def first_free(f):
    return 16 if f[9] == 3 and f[10] in (0x43, 0x44) else 0


def words(d, serial_only=False):
    """Places in a packet that look like a serial number, a name or an address"""
    for m in SERIAL.finditer(d):
        yield m.span()
    if not serial_only:
        for m in TEXT.finditer(d):
            if not PARAM.fullmatch(m[0]) and len(set(m[0])) > 3:
                yield m.span()


def secrets(packets):
    """Serial numbers and the like, taken from the packets that are going to be emptied"""
    out = set()
    for f, d, keep in packets:
        cs, ci = f[9], f[10]
        if not keep or (cs, ci) == (3, 0x44):
            for m in re.finditer(rb"[0-9A-Za-z]{8,}", d):
                if re.search(rb"[0-9]", m[0]) and len(set(m[0])) > 3:
                    out.add(m[0])
                    if SERIAL.fullmatch(m[0]):
                        out.add(m[0][-6:])
    return out


def scrub(src, info=None):
    """List of (time, direction, packet) without private data, and a dict with what was done"""
    info = info if info is not None else {}
    seq, packets, t0 = [], [], None
    for t, ri, b in src:
        t0 = t if t0 is None else t0
        if ri == 2:
            seq.append((t - t0, 2, SERIAL.sub(lambda m: b"X" * len(m[0]), b)))
            continue
        for f in frames(b):
            seq.append((t - t0, ri, len(packets)))
            packets.append([f, bytearray(f[11:-2]), is_open(f[8], f[9], f[10])])
    known, sec = places(packets), secrets(packets)
    first = next((x for x in (latlon(p[0][9], p[0][10], p[1]) for p in packets) if x), None)
    n, types, empty = collections.Counter(), collections.Counter(), collections.Counter()
    for p in packets:
        f, d, keep = p
        cs, ci = f[9], f[10]
        if (cs, ci) == (3, 0x43) and len(d) > 48 and d[47] >= 2:
            types[d[48]] += 1
        if (cs, ci) == (3, 0x34) and len(d) > 1:  # name of the drone: can be changed by the owner
            m = MODEL.match(bytes(d[1:]).rstrip(b"\0"))
            keep = p[2] = bool(m and m.end() == len(bytes(d[1:]).rstrip(b"\0")))
        elif (cs, ci) == (3, 0x20):  # position of the phone
            d[1:] = bytes(len(d) - 1) if d else b""
        if not keep:
            if any(d):
                empty[f"{cs:02x}/{ci:02x}"] += 1
            d[:] = bytes(len(d))
            continue
        x = latlon(cs, ci, d)
        if x:
            struct.pack_into("<dd", d, 0, *(math.radians(v) for v in moved(*x, first)[::-1]))
            n["positions"] += 1
        for s in sec:
            if s in d:
                n["names"] += 1
                d[:] = d.replace(s, b"X" * len(s))
        if (cs, ci) != (3, 0x34):
            for a, b in words(bytes(d), (cs, ci) == (0, 1) or (cs, ci) in KNOWN):
                if set(d[a:b]) != {88}:
                    n["names"] += 1
                    d[a:b] = b"X" * (b - a)
    for _ in range(5):
        h = find([(p[0], bytes(p[1]), p[2]) for p in packets], known)
        if not h:
            break
        for i, z in h.items():
            for (o, fmt, unit, a), v in z.items():
                v = (SEA[a] + v - first[a]) * unit
                struct.pack_into(fmt, packets[i][1], o, round(v) if fmt[1] == "i" else v)
                n["hidden"] += 1
    for p in packets:
        f = p[0][:11] + bytes(p[1])
        p[0] = f + struct.pack("<H", crc16(f))
    info.update(known=known, secrets=sec, types=types, empty=empty, count=len(packets), **n)
    return [(t, ri, x if ri == 2 else packets[x][0]) for t, ri, x in seq]


def check(src, known, sec):
    """What is still left of the private data, as a list of texts"""
    packets, out = [], collections.Counter()
    for _, ri, b in src:
        for s in sec:
            if s in b:
                out["serial number or name"] += 1
        if ri < 2:
            for f in frames(b):
                d = f[11:-2]
                keep = is_open(f[8], f[9], f[10])
                packets.append((f, d, keep))
                if not keep and any(d):
                    out[f"content of {f[9]:02x}/{f[10]:02x}"] += 1
                if (f[9], f[10]) == (3, 0x20) and any(d[1:]):
                    out["phone position"] += 1
                x = latlon(f[9], f[10], d)
                if x and max(abs(x[0] - SEA[0]), abs(x[1] - SEA[1])) > 0.8:
                    out["drone position"] += 1
                if keep and any(set(d[a:b]) != {88} for a, b in words(d, (f[9], f[10]) in KNOWN | {(0, 1), (3, 0x34)})):
                    out["text"] += 1
    if find(packets, known):
        out["position in an unexpected place"] += 1
    return [f"{k} ({c}x)" for k, c in out.items()]


def write(path, items):
    with open(path, "wb") as r, gzip.GzipFile("", "wb", 9, r, 0) as g:  # no file name and no date in the gzip header
        g.write(b"DUMLTAP1")
        for t, ri, b in items:
            g.write(struct.pack("<dBI", t, ri, len(b)) + b)


def main():
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    a.add_argument("file", nargs="+")
    bad = 0
    for name in a.parse_args().file:
        src, info = Path(name), {}
        if src.name.endswith(".clean.duml.gz"):
            continue
        dst = src.with_name(re.sub(r"(\.m4k|\.duml)?(\.gz)?$", "", src.name) + ".clean.duml.gz")
        items = scrub(read(src), info)
        if not info["count"]:
            print(f"{src.name}: no packets in it. Was the controller connected?")
            bad = 1
            continue
        write(dst, items)
        left = check(read(dst), info["known"], info["secrets"])
        if left:
            dst.unlink()
            print(f"{src.name}: NOT written, still found: {', '.join(left)}")
            bad = 1
            continue
        kind = ", ".join(str(k) for k, _ in info["types"].most_common(2)) or "none seen (drone off or very old model)"
        print(f"{src.name} -> {dst.name} ({dst.stat().st_size / 1e6:.1f} MB)\n"
              f"  drone type: {kind}\n  packets: {info['count']}, emptied {sum(info['empty'].values())}"
              f" ({' '.join(sorted(info['empty']))})\n"
              f"  positions moved: {info.get('positions', 0) + info.get('hidden', 0)}, serial numbers and names overwritten: {info.get('names', 0)}\n"
              f"  check: no position, serial number or name left")
    return bad


if __name__ == "__main__":
    sys.exit(main())
