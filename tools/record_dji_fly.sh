#!/system/bin/sh
# Records what DJI Fly and the controller say to each other. Runs as root on the phone, needs strace.
#   adb push tools/record_dji_fly.sh /data/local/tmp/
#   adb shell su -c "sh /data/local/tmp/record_dji_fly.sh 120"      (seconds, DJI Fly open, controller plugged in)
#   adb pull /data/local/tmp/dji-dump
#   python3 tools/strace2duml.py dji-dump capture.duml && python3 tools/scrub_dump.py capture.duml
# It only reads along: nothing is changed and nothing is sent.
APP=dji.go.v5; SEC=${1:-120}; OUT=/data/local/tmp/dji-dump
[ "$(id -u)" = 0 ] || { echo "No root."; exit 1; }
command -v strace >/dev/null || { echo "strace not found on this phone."; exit 5; }
echo "Waiting for DJI Fly with the controller plugged in ..."
n=0; P=
while [ -z "$P" ]; do
  for p in $(pidof $APP); do ls -l /proc/$p/fd 2>/dev/null | grep -q usb_accessory && P=$p; done
  n=$((n+1)); [ $n -gt 90 ] && { echo "No controller on DJI Fly after 90 s."; exit 3; }
  [ -z "$P" ] && sleep 1
done
T=$(grep TracerPid /proc/$P/status | tr -dc 0-9)
[ "$T" = 0 ] || { echo "DJI Fly ($P) is already being traced by process $T."; exit 2; }
# Only the threads that talk to the controller. Tracing all 300 freezes the app.
cd /proc/$P/task; L=$(for i in 1 2 3; do grep -l acc_read */wchan 2>/dev/null; done | head -1); L=${L%%/*}
[ -n "$L" ] || { echo "Read thread not found."; exit 4; }
Q=$L; for t in $(grep -l "^AOAWrite" */comm 2>/dev/null); do Q="$Q ${t%%/*}"; done
[ -e $OUT ] && mv $OUT $OUT-before-$(date +%Y%m%d-%H%M%S)
mkdir -p $OUT; echo "Recording for $SEC s. Use DJI Fly now, one thing at a time."
# One strace per thread, WITHOUT -f/-ff, otherwise it attaches to all threads
for t in $Q; do
  timeout -s INT $SEC strace -ttt -T -xx -s 65536 -e trace=read,write,readv,writev -P /dev/usb_accessory -o $OUT/t.$t -p $t 2>>$OUT/strace.log &
done; wait
chmod -R a+rX $OUT
pidof $APP >/dev/null && echo "Done, DJI Fly is still running." || echo "Done, DJI Fly has closed."
du -sh $OUT
