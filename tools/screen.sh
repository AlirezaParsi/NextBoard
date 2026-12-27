#!/system/bin/sh
# A screen nobody sees, to try the keyboard on. As root: start | do <input args> | shot <file> | stop
T=/data/local/tmp/nbt; H=$(cd "$(dirname "$0")/.." && pwd)
id() { sed -n 's/^display //p' $T/log; }
case $1 in
start)
  [ -f $T/tail ] && kill $(cat $T/tail) # the screen of a run that was cut off
  mkdir -p $T; : > $T/cmd; : > $T/log
  cp $H/out/screen.dex $T/screen.dex; chmod 444 $T/screen.dex
  (tail -n +1 -f $T/cmd & echo $! > $T/tail; wait) | CLASSPATH=$T/screen.dex app_process /system/bin Screen 2000 >> $T/log 2>&1 &
  for i in 1 2 3 4 5 6 7 8 9 10; do [ -n "$(id)" ] && break; sleep 0.5; done
  echo "display $(id)"; [ -n "$(id)" ] || { cat $T/log; exit 1; } ;;
do) shift; input -d $(id) "$@" ;;
shot) echo $T/s.png >> $T/cmd; sleep 0.6; cp $T/s.png $2; chmod 666 $2 ;;
stop) [ -f $T/tail ] && kill $(cat $T/tail); sleep 0.5; rm -rf $T ;;
esac
