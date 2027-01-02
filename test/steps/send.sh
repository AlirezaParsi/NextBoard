# The symbols keep their height when a chat sends, also when they were opened beside Gboard's emoji, which are higher than its letters.
# In a field that says of itself what Telegram's does, NB_PLAIN=1 in one that takes only text. Good in try.log. felt.txt: every tap of the user and every vibration of the keyboard, one for each
f() { if [ -n "$NB_PLAIN" ]; then field --ez sends true --es text ""; else field --ez sends true --es text "" --ei type 147457 --ei options 1342177286 --ez takes true; fi; }
# a Gboard that has just started takes its time
for i in 1 2 3 4 5; do f; shown && break; sleep 1; done; shown || { echo "keyboard gone: never came"; exit 4; }
top() { where "Search symbols"; }
send() { tap 335 1620 "a sign" 0.5; tap 930 200 send 1; }
home 0.8; press Symbols 1; A=$(top); send; A2=$(top)
press Emoji 1.5; shot; send; shot; C0=$(where Symbols); [ -n "$C0" ] || { home 0.8; press Symbols 1; press Emoji 1.5; }
press Symbols 1; C=$(top); shot; send; C2=$(top); shot
press Emoji 1.5; tap 84 1932 "ABC of the emoji page" 1; shown || exit 4
[ -n "$A" ] && [ "$A$A$A" = "$A2$C$C2" ] && R=good || R=BAD
S="$R symbols from the first page at $A, sent $A2, beside the emoji $C, sent $C2. Gboard's emoji after sending: ${C0:-gone}"; log -t nbfield "$S"; echo "$S"
{ logcat -d -v time -T "$T0" -s nbfield:I | grep "> " | cut -c7-18,40-; dumpsys vibrator_manager | grep "$G" | grep -oE "^ *[0-9]+-[0-9]+ [0-9:.]+" | sed -E 's/^ *[^ ]+ (.*)/\1 felt/' | sort -u | awk -v t="${T0#* }" '$1 > t'; } | sort > $O/felt.txt; chmod 666 $O/felt.txt
