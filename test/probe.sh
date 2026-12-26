#!/data/data/com.termux/files/usr/bin/bash
# The native start code (zygisk/src/lib.rs, start) in a process of its own. If it crashed in Gboard, there would be no keyboard.
set -e
cd "$(dirname "$0")/.."; W=$PWD/work/probe; mkdir -p "$W"
(cd zygisk && cargo build -j2 --release --quiet --features probe --target-dir target/probe)
javac -nowarn -Xlint:-options -source 17 -target 17 -d "$W" test/probe/Probe.java
d8 --min-api 31 --output "$W" "$W/Probe.class"; chmod 444 "$W/classes.dex"
NEXTBOARD_DEX=$PWD/out/deck.dex CLASSPATH=$W/classes.dex /system/bin/app_process /system/bin Probe "$PWD/zygisk/target/probe/release/libnextboard.so"
