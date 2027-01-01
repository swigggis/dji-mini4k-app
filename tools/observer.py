#!/usr/bin/env python3
"""Record, replay or sample the app's read-only PC link (live video + flight data). Python 3.10+.

On the phone/tablet: menu "Radio" -> "PC link" -> start, note the session key. On the computer:
  adb forward tcp:18091 tcp:18091
  python3 observer.py record flight.icarus > flight.jsonl      asks for the key (or env ICARUS_KEY)
  python3 observer.py replay flight.icarus --speed 1
  python3 observer.py still 42 view.png flight.icarus          frame 42 as PNG, needs ffmpeg (or env FFMPEG)
  python3 observer.py track flight.icarus flight.csv           one line per second: time, position, height, battery

The files contain coordinates and imagery: keep them private. Nothing here can send anything to the aircraft.

Based on tools/icarus.py from Project Icarus (WebWalker3D/Project-Icarus, a fork of dji-mini4k-app, GPL-3.0).
Changes: "track" command, FFMPEG variable, command names and texts. The wire format ICARUS1 is unchanged.
"""
import argparse
import csv
import getpass
import itertools
import json
import os
from pathlib import Path
import re
import socket
import struct
import subprocess
import sys
import tempfile
import time

MAGIC = b"ICARUS1\n"


def exact(stream, size):
    data = stream.read(size)
    if len(data) != size:
        raise ValueError("truncated record")
    return data


def records(stream, start_offset=None):
    if exact(stream, len(MAGIC)) != MAGIC:
        raise ValueError("invalid session key or stream version")
    if start_offset is not None:
        if start_offset < len(MAGIC):
            raise ValueError("invalid restart offset")
        stream.seek(start_offset)
    last_id, last_ms, codec = 0, -1, None
    while True:
        size = stream.read(4)
        if not size:
            return
        if len(size) != 4:
            raise ValueError("truncated record length")
        length = int.from_bytes(size, "big")
        if not length:
            continue
        payload = int.from_bytes(exact(stream, 4), "big")
        if length > 16384 or not 0 < payload <= 16 * 1024 * 1024:
            raise ValueError("invalid record size")
        raw = exact(stream, length)
        row = json.loads(raw)
        current = row["id"]
        stamp = row["observation"]["arrival_ms"]
        if current <= last_id or stamp < last_ms or row["codec"] not in ("h264", "hevc"):
            raise ValueError("invalid sequence, timestamp or codec")
        if not row["restart"] and (codec != row["codec"] or current != last_id + 1):
            raise ValueError("missing decoder restart")
        if not 0 <= row["prefix_bytes"] < payload:
            raise ValueError("invalid decoder prefix")
        last_id, last_ms, codec = current, stamp, row["codec"]
        yield row, raw, exact(stream, payload)


def capture(port, path):
    token = os.environ.get("ICARUS_KEY") or getpass.getpass("Session key: ")
    if not re.fullmatch("[0-9a-f]{32}", token):
        raise ValueError("expected 32 lowercase hex characters")
    with socket.create_connection(("127.0.0.1", port), timeout=8) as sock:
        sock.sendall(token.encode("ascii"))
        with sock.makefile("rb") as src:
            it = records(src)
            first = next(it, None)
            if first is None:
                raise ValueError("no frames received")
            restart_offset = None
            with path.open("xb") as out:
                out.write(MAGIC)
                for row, raw, data in itertools.chain([first], it):
                    if row["restart"]:
                        restart_offset = out.tell()
                    row["restart_offset"] = restart_offset
                    row["offset"] = out.tell()
                    out.write(struct.pack(">II", len(raw), len(data)) + raw + data)
                    out.flush()
                    print(json.dumps(row, separators=(",", ":")), flush=True)


def replay(path, speed):
    start = None
    offset = len(MAGIC)
    with path.open("rb") as src:
        for row, _, _ in records(src):
            if row["restart"]:
                restart_offset = offset
            row.update(offset=offset, restart_offset=restart_offset)
            offset = src.tell()
            stamp = row["observation"]["arrival_ms"]
            if start is None:
                start = time.monotonic()
                base = stamp
            if speed:
                time.sleep(max(0, (stamp - base) / 1000 / speed - (time.monotonic() - start)))
            print(json.dumps(row, separators=(",", ":")), flush=True)


def from_offset(src, start):
    src.seek(0)
    return records(src, start)


def decode(codec, segment, strict):
    """Last picture of an Annex B segment as PNG bytes, or None."""
    segment.seek(0)
    with tempfile.TemporaryDirectory() as directory:
        run = subprocess.run(
            [os.environ.get("FFMPEG", "ffmpeg"), "-v", "error", *(["-xerror"] if strict else []), "-f", codec, "-i", "pipe:0",
             "-an", "-f", "image2", "-update", "1", "-c:v", "png", "-y", "last.png"],
            stdin=segment, cwd=directory, stderr=subprocess.DEVNULL)
        image = Path(directory) / "last.png"
        return image.read_bytes() if (run.returncode == 0 or not strict) and image.exists() and image.stat().st_size else None


def still(path, target, output, start_offset=None):
    """Decode up to the requested access unit, starting as late as possible.

    The Mini 4K repeats its parameter sets every few seconds but sends real key frames rarely (after DJI Fly: never
    seen). So if decoding from the latest restart fails, earlier ones are tried; as a last resort the whole stretch is
    decoded with errors allowed, which is fine once the picture has been refreshed completely."""
    starts, codec = [], None
    with path.open("rb") as src:
        offset = start_offset or len(MAGIC)
        for row, _, _ in records(src, start_offset):
            if row["codec"] != codec or row["restart"] and row["prefix_bytes"]:
                starts, codec = [], row["codec"]  # nothing before this point can help the decoder
            if row["restart"]:
                starts.append(offset)
            offset = src.tell()
            if row["id"] >= target:
                break
        if codec is None or row["id"] != target or not starts:
            raise ValueError("frame ID absent from capture")
        for attempt, start in enumerate([*reversed(starts[-12:]), starts[0]]):
            strict = attempt < len(starts[-12:])
            with tempfile.TemporaryFile() as segment:
                count = warmup = 0
                for row, _, data in from_offset(src, start):
                    warmup = 9 if row["restart"] and row["prefix_bytes"] else max(0, warmup - 1)
                    segment.write(data)
                    count += 1
                    if row["id"] == target:
                        break
                if warmup:
                    raise ValueError("decoder still refreshing after synthetic prefix")
                image = decode(codec, segment, strict) if strict or count >= 60 else None
            if image:
                with output.open("xb") as dest:
                    dest.write(image)
                if not strict:
                    print("observer: no clean start point, picture may contain artefacts", file=sys.stderr)
                return
    if start_offset is not None:
        return still(path, target, output)
    raise ValueError("frame cannot be decoded: no start point before it")


def track(path, target):
    """One CSV line per second of flight data; rows without a fresh flight record are skipped."""
    fields = ["lat_deg", "lon_deg", "height_m", "heading_deg", "north_mps", "east_mps", "down_mps", "satellites"]
    last, count = None, 0
    with path.open("rb") as src, target.open("x", newline="") as dest:
        out = csv.writer(dest)
        out.writerow(["seconds", "frame", "model", *fields, "battery_pct", "tilt_deg"])
        for row, _, _ in records(src):
            seen = row["observation"]
            second = seen["arrival_ms"] // 1000
            if seen["flight"] is None or second == last:
                continue
            last, count = second, count + 1
            if count == 1:
                start = seen["arrival_ms"]
            out.writerow([round((seen["arrival_ms"] - start) / 1000, 1), row["id"], seen.get("model", ""),
                          *(seen["flight"].get(f) for f in fields), seen["battery_pct"], seen["tilt_deg"]])
    return count


def main():
    os.umask(0o077)
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    record = sub.add_parser("record")
    record.add_argument("--port", type=int, default=18091)
    play = sub.add_parser("replay")
    play.add_argument("--speed", type=float, default=0, help="0 for immediate, 1 for real time")
    image = sub.add_parser("still")
    image.add_argument("id", type=int)
    image.add_argument("png", type=Path)
    image.add_argument("--restart-offset", type=int)
    table = sub.add_parser("track")
    for command in (record, play, image, table):
        command.add_argument("capture", type=Path)
    table.add_argument("csv", type=Path)
    args = parser.parse_args()
    if args.command == "record":
        capture(args.port, args.capture)
    elif args.command == "replay":
        if not 0 <= args.speed <= 1000:
            parser.error("speed must be between 0 and 1000")
        replay(args.capture, args.speed)
    elif args.command == "track":
        print(track(args.capture, args.csv), "lines")
    else:
        still(args.capture, args.id, args.png, args.restart_offset)


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        pass
    except (OSError, ValueError, KeyError, TypeError, subprocess.CalledProcessError) as exc:
        sys.exit(f"observer: {exc}")
