# Gboard writes its buttons in the language of the layout: with Persian and with English our clipboard has to open and never Gboard's own, also by a slow tap and a sliding one. For a phone in English with both languages in Gboard; it is on the same one after it.
# Good: own.log has "page 0" after every "==", and "letters" follow without another "page 0"
lang() { settings get secure selected_input_method_subtype; }
where_is() { [ "$(lang)" = "$L" ] && echo "$1" || echo "$2"; }
field --ei type 145; shown || field --ei type 145; shown || exit 4
L=$(lang); trap '[ "$(lang)" = "$L" ] || { shown && input -d $D tap 325 1926; sleep 1; }; [ "$(lang)" = "$L" ] && echo "language as before" || echo "LANGUAGE IS ANOTHER ONE"; $K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end' EXIT
three() { # the button is at $2
  for how in "tap $2 1290" "swipe $2 1290 $2 1290 450" "swipe $(($2-22)) 1290 $(($2+22)) 1290 120"; do
    shown || exit 4; log -t nextboard "== $1: $how"; input -d $D $how; sleep 1; log -t nextboard "letters"; input -d $D tap 1010 1290; sleep 0.7
  done; }
# where the button is with the layout that is on now, and with the other one
three first ${NB_X1:-606}; tap 325 1926 globe 1.2; three second ${NB_X2:-472}; tap 325 1926 globe 1
