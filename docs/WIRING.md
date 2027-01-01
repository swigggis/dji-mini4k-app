# Capturing the link (how the protocol was recorded)

You do not need any of this to *run* the app — it only talks about how the DUML traffic was
captured in order to work the protocol out. Two approaches:

## A. Software tap on a rooted Android device (what was actually used)

The RC-N1C connects to the phone/tablet as a USB accessory, exposed as
`/dev/usb_accessory`. On a rooted device you can watch that file descriptor while DJI Fly
drives the link:

- Attach `strace` to DJI Fly's AOA read/write threads only (the threads named
  `AOARead` / `AOAWrite`), **without** `-f`. Tracing the whole process with `-f` makes the
  app freeze.
- Pipe the `read`/`write` syscall dumps through [`../tools/strace2duml.py`](../tools/strace2duml.py)
  to turn them into framed DUML records, then analyse with
  [`../tools/auswerten.py`](../tools/auswerten.py).

[`../tools/record_dji_fly.sh`](../tools/record_dji_fly.sh) does exactly that; the commands are
in the [main README](../README.md#how-can-you-contribute). Before you share a recording, run
[`../tools/scrub_dump.py`](../tools/scrub_dump.py) over it: the raw file contains your position
and serial numbers.

This is how the handover, stick, arming and camera opcodes in `PROTOCOL.md` were confirmed —
by recording DJI Fly doing the real thing and reading back the bytes. The `tools/` scripts
are passive: they only read.

## B. Passive inline hardware tap (alternative, no root)

If you would rather not root a device, you can sit a small Linux board (e.g. a Raspberry Pi
with a USB gadget port) physically in line between the controller and the phone and log the
traffic as it passes.

A minimal non-powering data cable helps here: a USB-C-to-USB-C cable with only the **5 V
(VBUS)** conductor cut, so the tap board is powered from its own supply (e.g. the Pi's GPIO
5 V) rather than back-feeding the controller, while D+/D−/CC still pass. This keeps the
inline board from disturbing the controller's power negotiation.

Both approaches yield the same framed DUML stream that `tools/duml.py` decodes.

> Only trust opcodes you have seen in your **own** captures. Published opcode tables (incl.
> the names in `tools/namen.json`) are a guide, but models and firmware differ — verify
> against your own aircraft before acting on anything.
