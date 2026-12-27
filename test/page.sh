#!/system/bin/sh
# As root: page.sh <folder>. The module's settings page in the test app on the unseen screen, English and Persian, as pictures; what it asks root for is printed.
H=$(cd "$(dirname "$0")/.." && pwd); K="sh $H/tools/screen.sh"; P=dev.nextboard.test
cp $H/out/test.apk /data/local/tmp/nbtest.apk; pm install -r /data/local/tmp/nbtest.apk >/dev/null || exit 1; rm /data/local/tmp/nbtest.apk
trap '$K stop; am force-stop $P' EXIT; trap 'exit 1' TERM INT HUP
$K start </dev/null >/dev/null 2>&1; D=$(sed -n 's/^display //p' /data/local/tmp/nbt/log)
T0=$(date '+%m-%d %H:%M:%S.000')
am start -f 0x10008000 --display $D -n $P/.Web --es lang en >/dev/null; sleep 3; $K shot $1/en.png
input -d $D tap 400 1560; sleep 0.4; input -d $D swipe 500 1700 500 500 900; sleep 1.2; input -d $D tap 500 800; sleep 0.4; input -d $D tap 500 1200; sleep 0.4; $K shot $1/en2.png
am start -f 0x10008000 --display $D -n $P/.Web --es lang fa >/dev/null; sleep 2.5; $K shot $1/fa.png
# the warning before Ctrl+A selects all, in both languages, and then it is turned on
for l in en fa; do
  am start -f 0x10008000 --display $D -n $P/.Web --es lang $l >/dev/null; sleep 2; input -d $D swipe 500 1800 500 400 900; sleep 1.2; input -d $D tap 500 1400; sleep 0.6; $K shot $1/ask-$l.png
  [ $l = en ] && { input -d $D tap 411 1915; sleep 0.6; $K shot $1/on.png; }
done
logcat -d -v raw -T "$T0" -s nbfield:I | cut -c1-160
