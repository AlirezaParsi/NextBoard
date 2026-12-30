# The keyboard goes away while the AI writes, by a touch in the app. The address is one that never answers, so there is time. What the user has set there is put aside. Good in try.log:
# "away: 0", "waits: " and "writes: " with places, "away: 0" again, "tells: " with a place, and the text as it was
D0=/data/data/$G/files; aside() { for f in ai key key.new versions; do [ -f $D0/nextboard.$f$1 ] && mv $D0/nextboard.$f$1 $D0/nextboard.$f$2; done; }
aside .was ""; aside "" .was
trap '$K stop; am force-stop $P; rm -f $F /data/local/tmp/nbu.xml; for f in ai key key.new versions; do rm -f $D0/nextboard.$f; done; aside .was ""; end' EXIT
sh $H/module/settings.sh ai https://10.255.255.1/v1 openai/gpt-oss-120b "" not-a-key
field --ei type 131073 --es text "i has two file" --ei hides 1; shown || { input -d $D tap 500 300; sleep 0.8; }; shown || exit 4
touch() { input -d $D tap 500 300; sleep 1; }
home 0.8; press "Fix it" 0.8; press "Fix, Mistakes only" 0.3
touch; log -t nbfield "away: $(shown && echo 1 || echo 0)"; touch; shown || exit 4; log -t nbfield "waits: $(where "Stop.*")"; log -t nbfield "writes: $(where "The AI is writing.*")"
touch; log -t nbfield "away: $(shown && echo 1 || echo 0)"; sleep 9; touch; shown || exit 4; shot
log -t nbfield "tells: $(where "No internet.*")$(where "The AI does not answer.*")"
