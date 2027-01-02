#!/system/bin/sh
# As root: until.sh <folder> <steps file>. gboard.sh again and again until it got to the end, nine minutes at most.
E=$(($(date +%s) + 520))
while [ $(date +%s) -lt $E ]; do timeout 110 sh "$(cd "$(dirname "$0")" && pwd)/gboard.sh" "$@" </dev/null && [ ! -f /data/local/tmp/nb.run.ended ] && { echo through; exit 0; }; sleep 3; done; exit 2
