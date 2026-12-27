# Gboard's own chip with what was just copied, tapped in a terminal, NB_TERM as in terminal.sh, NB_CLIP: the text. NB_CARD=1: not the chip but its card on our page, with "It is pasted by Android" and something else copied after it. Good: it is in try.log. Android's clipboard, the settings and the clips are as before after it
Y=/data/data/com.termux/files/usr/bin/python3; W=/data/data/$G; DB=$W/databases/nextboard.db; C=$W/files/nextboard.conf; T=${NB_CLIP:-/storage/emulated/0/Pictures/nbtest.png}
[ -f $C ] && cp -p $C $C.was
undo() {
  am start -f 0x30000000 --display $D -n $P/.Field >/dev/null 2>&1; sleep 0.8
  if [ -f $C.was ]; then mv $C.was $C; else rm -f $C; fi
  $Y -I -c "import sqlite3,sys; c=sqlite3.connect('$DB',timeout=5); print('clips taken out:', c.execute('DELETE FROM clips WHERE head IN (?,?)',(sys.argv[1],'nbtest other')).rowcount); c.commit()" "$T"
}
trap 'undo; $K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end' EXIT
sh $H/module/settings.sh set term=${NB_TERM:-1} paste=${NB_CARD:-0}
U=$(stat -c %u /data/data/$P); mkdir -p /data/data/$P/files
put() { echo -n "$1" > /data/data/$P/files/put; chown $U:$U /data/data/$P/files /data/data/$P/files/put; restorecon -R /data/data/$P/files; field --ez put true; sleep 1.5; }
put "$T"
if [ -n "$NB_CARD" ]; then
  # on top, where it can be tapped
  $Y -I -c "import sqlite3,sys; c=sqlite3.connect('$DB',timeout=5); print('clips with it:', c.execute('UPDATE clips SET pin=1, time=3999999999999 WHERE head=?',(sys.argv[1],)).rowcount); c.commit()" "$T"
  put "nbtest other"
fi
am start --display $D -n $P/.Term >/dev/null; sleep 0.8; input -d $D tap 500 300; sleep 1.5; shown || { input -d $D tap 500 300; sleep 1.5; }; shown || exit 4
# no picture of the page: the user's own clips are on it
if [ -n "$NB_CARD" ]; then tap 892 1370 Keys 0.8; press Clipboard 0.8; press "$T" 1; else shot; tap ${NB_AT:-460 1370} chip 1; shot; fi
