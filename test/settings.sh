#!/data/data/com.termux/files/usr/bin/bash
# As root: module/settings.sh against folders of its own: what it writes, what it lists and what it refuses.
cd "$(dirname "$0")/.."; W=$(mktemp -d); mkdir -p "$W/own" "$W/sd/Download/with space" "$W/sd/Android"
export NEXTBOARD_DIR=$W/own NEXTBOARD_STORAGE=$W/sd; bad=0
# the way a root app runs it, with its own busybox when there is one
B=$(ls /data/adb/ksu/bin/busybox /data/adb/ap/bin/busybox /data/adb/magisk/busybox 2>/dev/null | head -1)
run() { ASH_STANDALONE=1 PATH=/system/bin ${B:-/system/bin/env} sh module/settings.sh "$@"; }
is() { [ "$2" = "$3" ] && echo "good $1" || { echo "BAD  $1: [$2] and not [$3]"; bad=1; }; }
F="$W/sd/Download/with space/it's \$HOME [a].ttf"
cp /system/fonts/DancingScript-Regular.ttf "$F"; cp /system/fonts/NotoColorEmoji.ttf "$W/sd/Download/e.ttf"; cp "$F" "$W/sd/Android/no.ttf"; echo no font at all > "$W/sd/Download/x.otf"
run set greek=0 clips=100 shots=1; is "set and get" "$(run get | tr '\n' ' ')" "greek=0 clips=100 shots=1 "
is "files, sorted by kind" "$(run files | sort)" "$(printf '%s\n' "emoji $W/sd/Download/e.ttf" "font $F" "font $W/sd/Download/x.otf" | sort)"
echo x > "$W/own/nextboard.tries"
run font "$F"; is "a font with a hard name" "$? $(run get | tail -1) $(cmp "$F" "$W/own/nextboard.font" && echo same) $(ls "$W/own" | grep -c tries)" "0 font=it's \$HOME [a].ttf same 0"
run font "$W/sd/Download/x.otf"; is "no font is refused, the old one stays" "$? $(run get | tail -1)" "2 font=it's \$HOME [a].ttf"
run emoji "$W/sd/Download/e.ttf"; run font; is "back to the phone's, emoji stay" "$(run get | tr '\n' ' ')$(ls "$W/own" | tr '\n' ' ')" "greek=0 clips=100 shots=1 emoji=e.ttf nextboard.conf nextboard.emoji nextboard.emoji.name "
# as from WebUI X, where Gboard's folder is hidden. The empty folder over it is only for this one process: it stops if others would get it too
G=/data/data/com.google.android.inputmethod.latin; unset NEXTBOARD_DIR NEXTBOARD_STORAGE
if [ -d $G ]; then
  hidden=$(unshare -m --propagation private bash -c 'grep -q shared: /proc/self/mountinfo && exit 9; mount -t tmpfs none '$G' && [ ! -d '$G'/files ] && ASH_STANDALONE=1 PATH=/system/bin '${B:-/system/bin/env}' sh "$PWD/module/settings.sh" get'); code=$?
  is "from an app that does not see Gboard's folder" "$code $hidden" "0 $(run get)"
  is "and Gboard still has it" "$([ -d $G/files ] && echo yes)" yes
fi
exit $bad
