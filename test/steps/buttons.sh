field --ei type 1; shown || field --ei type 1
tap 64 1370 "menu" 1.1; tap 782 1818 "Text editing" 1; shot; tap 143 1500 "a key of the edit page"; tap 1010 1370 "ABC" 0.8; shot
field --ei type 145; tap 472 1290 "Clipboard" 0.8
# only the row with the tabs: what the user copied is not for a picture
echo /data/local/tmp/nbt/s.png >> /data/local/tmp/nbt/cmd; sleep 0.7; /data/data/com.termux/files/usr/bin/env LD_LIBRARY_PATH=/data/data/com.termux/files/usr/lib /data/data/com.termux/files/usr/bin/ffmpeg -v error -y -i /data/local/tmp/nbt/s.png -vf crop=1080:130:0:1225 $O/tabs.png; chmod 666 $O/tabs.png
tap 1010 1290 "ABC"; wm size 2000x1080 -d $D; sleep 1.5; input -d $D tap 900 250; sleep 1; shot; input -d $D tap 1720 640; sleep 0.6; shot; shown || exit 4
