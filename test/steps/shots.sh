# A new picture in the phone's screenshot folder: into the clips of the real Gboard, selected there and pasted. It and its clip are gone after it, nothing else is touched, and no picture is taken of the clips. Good: "in the clips: 1" and "picture by keyboard" with a name that begins with nextboard-
T=/data/data/com.termux/files/usr/bin; W=/data/data/$G; DB=$W/databases/nextboard.db; PIC=/storage/emulated/0/Pictures/Screenshots/nbtest-shot.png
sql() { $T/python3 -I -c "import sqlite3,sys; c=sqlite3.connect('$DB',timeout=5); print(c.execute(sys.argv[1],sys.argv[2:]).rowcount); c.commit()" "$@"; }
scan() { content call --uri content://media --method scan_file --arg $PIC >/dev/null 2>&1; }
undo() {
  rm -f $PIC; scan
  [ -n "$N" ] && { echo "clips taken out: $(sql "DELETE FROM clips WHERE substr(head, 1, 33) = char(1) || ?" $N)"; rm -f $W/files/nextboard.pictures/$N.png $W/files/share_content/nextboard-$N.png; }
}
trap 'undo; $K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end' EXIT
field --ei type 145 --ez takes true; shown || exit 4
$T/ffmpeg -v error -y -f lavfi -i color=c=0x226644:s=700x1500 -frames:v 1 $O/shot.png </dev/null; N=$(sha256sum $O/shot.png | head -c 32)
cp $O/shot.png $PIC; scan; tap 892 1290 Keys 0.6; tap 115 1290 Clipboard 1.5
R=$(sql "UPDATE clips SET pin=1, time=3999999999999 WHERE substr(head, 1, 33) = char(1) || ?" $N); echo "in the clips: $R"; [ "$R" = 1 ] || exit 5
tap 280 1290 Keys 0.6; tap 115 1290 Clipboard 0.8; hold 200 1540 card 0.6
press Select; press Paste 1; shown || exit 4
