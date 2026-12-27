# The row of Fonts follows the globe key while nothing is typed. For a keyboard with two languages, English and Persian; it is on the same one after it. Good: one picture has only English names, the other only Persian words
lang() { settings get secure selected_input_method_subtype; }
globe() { tap 325 1926 globe 1.2; }
field --ei type 1; shown || field --ei type 1; shown || exit 4
L=$(lang); trap '[ "$(lang)" = "$L" ] || { shown && input -d $D tap 325 1926; sleep 1; }; [ "$(lang)" = "$L" ] && echo "language as before" || echo "LANGUAGE IS ANOTHER ONE"; $K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end' EXIT
tap 892 1370 Keys 0.7; tap 690 1370 Fonts 1; shot; globe; shot; [ "$(lang)" = "$L" ] && echo "the globe key changed nothing"; globe; shown || exit 4
