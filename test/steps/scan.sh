# The page Scan by Gboard's own button: from the app before (Show, with two codes) and from this screen, written with a tap; the camera only on and off again. The page has the user's pictures on it, so of it only the upper part is kept. Good: both texts in try.log
upper() { echo /data/local/tmp/nbt/s.png >> /data/local/tmp/nbt/cmd; sleep 0.7; env LD_LIBRARY_PATH=/data/data/com.termux/files/usr/lib /data/data/com.termux/files/usr/bin/ffmpeg -v error -y -i /data/local/tmp/nbt/s.png -vf crop=1080:260:0:1310 $O/$1.png </dev/null; chmod 666 $O/$1.png; }
# waits for it. What stands there instead can be out of the user's apps: only our own words are said
read_is() { for i in 1 2 3 4 5 6; do [ -n "$(where "$1")" ] && { echo "$2 read, look $i"; return; }; sleep 0.5; done
  for w in Reading "Nothing found.*" "No .*" "This needs.*" "That did not work" "Google is.*" "Write all" "Show my pictures here"; do [ -z "$(where "$w")" ] || echo "there is: $w"; done; echo "$2 was not read"; exit 5; }
lens() { dumpsys media.camera | grep -c "Client package: $G"; }
am start -f 0x10000000 --display $D -n $P/dev.nextboard.Show >/dev/null; sleep 1.8
field --ei type 1; shown || field --ei type 1; shown || exit 4
tap 64 1370 menu 1.1
# on one of the pages of the menu
for i in 1 2 3; do [ -n "$(where 'Scan [Tt]ext( with OCR)?')" ] && break; input -d $D swipe 900 1650 150 1650 200; sleep 0.9; done
shot; grep -oE '(content-desc|text)="Scan [^"]*"' /data/local/tmp/nbu.xml | sort -u
press 'Scan [Tt]ext( with OCR)?' 1; upper page
press "Last app" 1; read_is 4006381333931 "the app before"; shot; press 4006381333931
press Back; press "This screen" 1; read_is "NextBoard test" "the screen"; shot; press "NextBoard test"
press Back; tap 180 1480 Camera 2; echo "camera on: $(lens)"; press Back 1; echo "after it: $(lens)"; tap 1010 1370 ABC 0.5; shown || exit 4
