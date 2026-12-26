# Emoji by Gboard's menu in fields where it refuses them: numbers and phone numbers yes, a real password no
told() { logcat -d -T "$T0" -s nextboard:I | grep -c "field told as type 80001"; }
for t in 129 2 3; do field --ei type $t; shown || field --ei type $t; was=$(told); press "Open features menu" 1; press "Emoji keyboard.*" 1.6; echo "type $t: $(($(told) - was)) ($([ $t = 129 ] && echo 0 || echo 1) is right)"; done
