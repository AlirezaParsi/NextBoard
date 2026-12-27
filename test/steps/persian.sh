# Persian text selected in the app, opened in Fonts and changed by the first style. Good: the last text in try.log is it in that style, once
field --ei type 1 --es text "سلام دنیا"; shown || field --ei type 1 --es text "سلام دنیا"; shown || exit 4
input -d $D keycombination 113 29; sleep 0.4
tap 892 1370 Keys 0.7; tap 840 1370 Fonts 1; shot; tap 180 1240 "first style" 0.7; shown || exit 4
