# Own letters and own emoji in the real Gboard, back to the phone's after it. The emoji file: NB_EMOJI
X="sh $H/module/settings.sh"
ls /data/data/com.google.android.inputmethod.latin/files | grep -qE "^nextboard\.(font|emoji)$" && { echo "own fonts are in use on this phone, left alone"; exit 0; }
trap '$K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end; $X font; $X emoji' EXIT
$X font /system/fonts/DancingScript-Regular.ttf || exit 1; $X emoji "$NB_EMOJI" || exit 1; sleep 3
field --ei type 1; shown || field --ei type 1; shown || field --ei type 1; shot
tap 64 1370 "menu" 0.8; tap 782 1680 "Emoji" 1.8; shot; shown || exit 4
