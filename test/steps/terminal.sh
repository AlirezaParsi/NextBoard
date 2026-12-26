# Suggestions in a terminal (Term takes text like Termux), NB_TERM: 1 suggestions, 2 also correction, NB_MIC=1: with the microphone. Good: the letters are in try.log one by one, a tapped suggestion replaces the word.
C=/data/data/com.google.android.inputmethod.latin/files/nextboard.conf; [ -f $C ] && cp -p $C $C.was
trap '$K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; end; if [ -f $C.was ]; then mv $C.was $C; else rm -f $C; fi' EXIT
sh $H/module/settings.sh set term=${NB_TERM:-1} mic=${NB_MIC:-0}
word() { for w in $1; do case $w in q) p="54 1505";; w) p="162 1505";; e) p="270 1505";; r) p="378 1505";; t) p="486 1505";; y) p="594 1505";; o) p="918 1505";; h) p="645 1640";; l) p="970 1640";; _) p="560 1910";; esac; tap $p "$w" 0.35; done; sleep 0.5; }
am start -f 0x10008000 --display $D -n $P/.Term >/dev/null; sleep 0.8; input -d $D tap 500 300; sleep 1.3; shown || { input -d $D tap 500 300; sleep 1.3; }; shown || exit 4
shot; word "h e l"; shot; word "l o _"; shot; word "t e h _"; shot; word "t e h"; tap 460 1370 "second suggestion" 0.8; shot; tap 1010 1910 Enter 0.6; word "h e"; for i in 1 2 3; do tap 1010 1775 backspace 0.4; done
# a tap in the terminal in mid-word: "he" is no longer ours, so a suggestion for "te" deletes no more than that. Then Ctrl from our page, with Gboard's own letter
word "h e"; tap 500 600 terminal 0.6; word "t e"; tap 460 1370 "a suggestion" 0.8; log -t nbfield "== Ctrl"; tap 892 1370 Keys 0.8; press Ctrl 0.4; press ABC 0.6; word "e"; word "h"; shot; shown || exit 4
