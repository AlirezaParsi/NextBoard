# The calculator: 1+8 on the page with the numbers, its result on the button, a tap writes it. In a password field nothing. Needs an English layout. Good in try.log: "text [9]", then "text [1+8]" and "in a password: none"
sum() { tap 85 1920 "?123" 0.6; tap 54 $1 1 0.3; tap 702 1665 + 0.3; tap 810 $1 8 0.6; }
field --ei type 1 --es text ""; shown || field --ei type 1 --es text ""; shown || exit 4
sum 1540; shot; press "= 9" 0.8; shot; shown || exit 4
field --ei type 129 --es text ""; shown || exit 4
sum 1440; log -t nbfield "in a password: $(w=$(where "= [0-9]+"); echo ${w:-none})"
