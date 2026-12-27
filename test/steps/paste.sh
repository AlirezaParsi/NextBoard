# A copied picture in the real Gboard: into its clips, and from there into an app, by the keyboard and by Android's paste. Android's clipboard, the settings and the clips are as before after it. Good: "picture by keyboard" and "picture by paste" in try.log, each with all bytes and a name that begins with nextboard- (another one comes from Gboard's own chip above the letters)
Y=/data/data/com.termux/files/usr/bin/python3; W=/data/data/$G; DB=$W/databases/nextboard.db; C=$W/files/nextboard.conf; X="sh $H/module/settings.sh"
sql() { $Y -I -c "import sqlite3,sys; c=sqlite3.connect('$DB',timeout=5); print(c.execute(sys.argv[1],sys.argv[2:]).rowcount); c.commit()" "$@"; }
[ -f $C ] && cp -p $C $O/conf
undo() {
  am start -f 0x30000000 --display $D -n $P/.Field >/dev/null 2>&1; sleep 0.8
  [ -f $O/conf ] && $X set $(cat $O/conf) || rm -f $C
  [ -n "$N" ] && { echo "clips taken out: $(sql "DELETE FROM clips WHERE substr(head, 1, 33) = char(1) || ?" $N)"; rm -f $W/files/nextboard.pictures/$N.png $W/files/share_content/nextboard-$N.png; }
}
trap 'undo; $K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end' EXIT
field --ei type 145 --ez pictures true; sleep 1.2; shown || exit 4
N=$(sha256sum /data/data/$P/files/share_content/nbtest.png | head -c 32)
echo "clips with it: $(sql "UPDATE clips SET pin=1, time=3999999999999 WHERE substr(head, 1, 33) = char(1) || ?" $N)"
tap 892 1290 Keys 0.6; tap 234 1290 Clipboard 0.8; shot; tap 200 1540 card 0.6
$X set $(cat $O/conf 2>/dev/null) paste=1; tap 200 1540 card 0.8; shown || exit 4
