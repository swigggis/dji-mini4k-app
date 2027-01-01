# Dumps

One folder per drone, for example `dumps/mini-3/`. Only files that went through
`tools/scrub_dump.py` (`*.clean.duml.gz`). Raw recordings contain your GPS position and
serial numbers, `.gitignore` keeps them out.

Please put a short text file next to it:

```
Drone:       DJI Mini 3, firmware ...
Controller:  RC-N1, firmware ...
Phone:       ..., Android ...
Recorded:    with this app 5.5 / DJI Fly ...
What I did:  sticks, camera wheel, photo, video, flight modes
```

How to make one is in the main README under
[How can you contribute?](../README.md#how-can-you-contribute). To look into a dump:

```
python3 tools/auswerten.py dumps/mini-3/NAME.clean.duml.gz --liste
```
