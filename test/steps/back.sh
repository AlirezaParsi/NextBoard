# The heart among Gboard's numbers, and Back from a search there: to the symbols, to the letters, and only then the keyboard closes. NB_FIELD=Old: in an app that gets Back as a key
one() { am start -f 0x10008000 --display $D -n $P/.${NB_FIELD:-Field} --ei type 1 >/dev/null; sleep 0.7; input -d $D tap 500 300; sleep 0.8; }
is() { log -t nbfield "> $1: $(shown && echo there || echo gone)"; }
back() { input -d $D keyevent BACK; sleep 0.6; is "Back $1"; }
one; shown || one; shown || one
tap 77 1930 "?123" 0.5; shot; tap 767 1925 heart 0.6; tap 64 1420 search 0.8; is search; back 1; shot; back 2; shown || exit 4; back 3
