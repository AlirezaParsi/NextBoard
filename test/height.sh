#!/system/bin/sh
# As root: height.sh <folder> [keyboard ...]. On the real screen, a quarter of a minute for each keyboard: every height it gives while it opens, five times. Stops at the first touch, the user's keyboard comes back.
O=$1; shift; H=$(cd "$(dirname "$0")/.." && pwd); P=dev.nextboard.test; OLD=$(settings get secure default_input_method); [ $# = 0 ] && set -- $OLD
L=/data/local/tmp/nb.run; [ -f $L ] && kill -0 $(cat $L) 2>/dev/null && { echo "another run is going"; exit 2; }; echo $$ > $L
PAD=$(for e in /dev/input/event*; do getevent -p $e 2>/dev/null | grep -q " 0035 " && echo $e; done | head -1)
still() { [ "$(dumpsys power | grep -c mWakefulness=Awake)" = 1 ] && [ -z "$(timeout 10 getevent -q -c 1 $PAD 2>/dev/null)" ]; }
cp $H/out/test.apk /data/local/tmp/nbtest.apk; pm install -r /data/local/tmp/nbtest.apk >/dev/null || exit 1; rm /data/local/tmp/nbtest.apk
i=0; until still; do i=$((i+1)); [ $i -gt 25 ] && { echo busy; exit 2; }; sleep 1; done
end() { trap - EXIT; am force-stop $P; ime set $OLD >/dev/null; kill $W 2>/dev/null; [ -s $L.t ] && echo "busy: the phone was touched"; rm -f $L $L.t; chmod 666 $O/*; }
trap end EXIT; trap 'exit 1' TERM INT HUP
rm -f $L.t; ME=$$; (getevent -q -c 1 $PAD > $L.t 2>/dev/null; [ -s $L.t ] && kill $ME) & W=$!
for k in "$@"; do
  echo "== $k"; ime set $k >/dev/null; sleep 1
  for i in 1 2 3 4 5; do T=$(date '+%m-%d %H:%M:%S.000'); am start -n $P/.Field --es text "" --es heights 1 >/dev/null; sleep 1.8; echo "- $i"; logcat -d -v raw -T "$T" -s nbfield:I | sed -n 's/^height //p'; am force-stop $P; sleep 0.6; done
done
