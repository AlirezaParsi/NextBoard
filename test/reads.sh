#!/system/bin/sh
# As root: Google's readers of text and codes in the test app, on pictures with known content. Or with a picture: how long the codes in it are, at several sizes.
P=dev.nextboard.test; cp "$(cd "$(dirname "$0")/.." && pwd)/out/test.apk" /data/local/tmp/nbreads.apk; pm install -r /data/local/tmp/nbreads.apk >/dev/null || exit 1; rm /data/local/tmp/nbreads.apk
D=/data/data/$P/files
[ -z "$1" ] || { mkdir -p $D; cp "$1" $D/pic; chown -R $(stat -c %u:%g /data/data/$P) $D; restorecon -R $D 2>/dev/null; }
T0=$(date '+%m-%d %H:%M:%S.000')
timeout 50 am instrument -w -r --no-hidden-api-checks ${1:+-e file $D/pic} $P/dev.nextboard.Reads | sed -n 's/INSTRUMENTATION_STATUS: stream=//p; /shortMsg/p'
logcat -d -T "$T0" -s nbstand:E AndroidRuntime:E nextboard:W | grep -v "^-----" | cut -c1-220 | head -40
[ -z "$1" ] || rm $D/pic
