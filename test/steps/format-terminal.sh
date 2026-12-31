# Format in a terminal (Term takes text like Termux). With suggestions "te te" is typed after an Enter: the last word bold, the one before it italic after going back by a word, the line a list. Then one sign by one on a line it does not know.
# Good in try.log, with the letters your layout has there: "[te **te**|]", "[_|te_ **te**]", "[- _|te_ **te**]" and at last "[- _te_ **te**`]" with the key Code lit in the picture before it. NB_TERM=0: "[**|]" and "[****|]"
C=/data/data/com.google.android.inputmethod.latin/files/nextboard.conf; [ -f $C ] && cp -p $C $C.was
trap '$K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end; if [ -f $C.was ]; then mv $C.was $C; else rm -f $C; fi' EXIT
sh $H/module/settings.sh set term=${NB_TERM:-1}
am start -f 0x10008000 --display $D -n $P/.Term >/dev/null; sleep 0.8; input -d $D tap 500 300; sleep 1.3; shown || { input -d $D tap 500 300; sleep 1.3; }; shown || exit 4
if [ "${NB_TERM:-1}" = 0 ]; then home 0.8; press Format 0.7; press Bold 0.8; press Bold 0.8; shown; exit; fi
tap 1000 1920 Enter 0.5; for i in 1 2; do [ $i = 2 ] && tap 540 1920 space 0.35; tap 486 1505 t 0.35; tap 270 1505 e 0.5; done
home 0.8; press Format 0.7; press Bold 0.7; press Edit 0.5; press "Word ←" 0.4; press "Word ←" 0.4; press Format 0.6; press Italic 0.7; press List 0.7
press Edit 0.5; press "Line end" 0.5; press Format 0.6; press Code 0.8; shot; press Code 0.7; press ABC 0.6; shown || exit 4
