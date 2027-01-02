# Sourced by what runs as root on the unseen screen, one at a time. The phone is its user's: what takes the keyboard from the real screen (gboard.sh) starts only when nobody touches it and ends at the first touch there. The others have all of their own and go on beside the user.
LOCK=/data/local/tmp/nb.run; P=dev.nextboard.test
PAD=$(for e in /dev/input/event*; do getevent -p $e 2>/dev/null | grep -q " 0035 " && echo $e; done | head -1)
# the number alone is not enough: after a restart another app can have it
alone() { grep -qE "(gboard|stand|page)\.sh" /proc/$(cat $LOCK 2>/dev/null)/cmdline 2>/dev/null && { echo "another run is going"; exit 2; }; echo $$ > $LOCK; rm -f $LOCK.ended; }
# quiet [what else has to be true]: nine tries at most
quiet() { i=0; until [ -z "$(timeout ${NB_QUIET:-15} getevent -q -c 1 $PAD 2>/dev/null)" ] && ${1:-true}; do i=$((i+1)); [ $i -gt 9 ] && { echo busy; exit 2; }; sleep 2; done; }
# the app and the screen go at once, what the script itself cleans up comes after the command that runs now
watch() { { getevent -q -c 1 $PAD >/dev/null 2>&1 & echo $! > $LOCK.pad; wait $! && { echo "touched, so it ends here" | tee $LOCK.ended; kill $$; am force-stop $P; $K stop; }; } & GUARD=$!; }
unwatch() { kill $GUARD $(cat $LOCK.pad) 2>/dev/null; rm -f $LOCK.pad; }
