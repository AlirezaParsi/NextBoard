#!/data/data/com.termux/files/usr/bin/bash
# Is all of Android's own that the panel looks into opened by the native start code (zygisk/src/lib.rs, open)? Most phones hide it from apps. The one this was written on hides little,
# so 1.0.4 went out with a field missing: that is why the list itself is compared too. After test/probe.sh, which builds what this runs. NEXTBOARD_ZYGISK: another folder than zygisk.
cd "$(dirname "$0")/.."; P=$PWD/work/probe; Z=${NEXTBOARD_ZYGISK:-$PWD/zygisk}
names=$(cat java/dev/nextboard/*.java | grep -oE 'Reflect\.(field|get)\([^"]*"\w+"|getDeclared(Field|Method)\("\w+"' | grep -oE '"\w+"' | tr -d '"' | sort -u)
open=$(sed -n '/let open = \[/,/\];/p' $Z/src/lib.rs | grep -oE '"L[^"]+"' | tr -d '"' | xargs -d '\n')
NEXTBOARD_DEX=$PWD/out/deck.dex CLASSPATH=$P/classes.dex /system/bin/app_process -Xhidden-api-policy:enabled /system/bin Probe $Z/target/probe/release/libnextboard.so "$open" $names 2>/dev/null
