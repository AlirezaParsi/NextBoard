#!/system/bin/sh
# As root: again.sh <another keyboard, a name from "ime list -s">. Real Gboard, new, then the other keyboard and back three times; in between Android renews what it knows of Gboard, as after a change of
# colors. The panel has to come in every time. Gboard is the keyboard after it.
P=com.google.android.inputmethod.latin; G=$P/com.android.inputmethod.latin.LatinIME; [ -n "$1" ] || { echo "which other keyboard?"; exit 1; }
trap 'ime set $G >/dev/null' EXIT; T=$(date '+%m-%d %H:%M:%S.000')
came() { logcat -d -T "$T" -s nextboard:I | grep -c "in, build"; }
turn() { was=$(came); ime set $1 >/dev/null; sleep 1.5; ime set $G >/dev/null; sleep 2; [ $(came) -gt $was ] && echo "good $2" || echo "BAD  $2: the panel did not come back"; }
kill $(pidof $P); sleep 3; [ $(came) -gt 0 ] && echo "good a new Gboard" || echo "BAD  not in a new Gboard"
turn $1 "after the other keyboard"; am update-appinfo 0 $P >/dev/null; sleep 1; turn $1 "after a change of look"; turn $1 "once more"
logcat -d -T "$T" -s nextboard:E AndroidRuntime:E | grep -v "^-----" | head
