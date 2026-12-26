# Edit a clip (test/stand.sh has the long and odd ones). test/clips.py says after it what changed in them. Good: only "hi" in small letters, and no long wait of the keyboard in own.log
Y="/data/data/com.termux/files/usr/bin/python3 $H/test/clips.py"
$Y gone; $Y put; kill $(pidof $G); sleep 3
field --ei type 145; shown || field --ei type 145; shown || field --ei type 145
# by position, looking for each button takes longer than the phone stays quiet
edit() { tap 470 1290 Clipboard 0.8; hold 540 $1 "$2" 0.4; tap 127 $3 Edit 1.1; }
edit 1520 plain 1663; tap 645 1640 h 0.3; tap 805 1505 i 0.4; shot; tap 978 661 Save 0.5
shown || exit 4
