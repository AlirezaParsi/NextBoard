# Format from the Edit page: the word at the cursor bold, its line a task, the word plain again, then back to Edit and there once more. Good in try.log: "text [one **two**/three four]", "text [- [ ] one **two**//three four]", "text [- [ ] one two//three four]" and "text [- [ ] one _two_//three four]". The empty line is meant: without it GitHub takes the next one into the list
field; shown || field; shown || exit 4
tap 62 1366 "the menu" 1.2; press NextBoard 0.8; press Edit 0.6; press "Text start" 0.3; press "Line end" 0.4; press Format 0.7; shot
press Bold 0.7; press Tasks 0.7; shot; press Plain 0.7; press Edit 0.6; shot; press Format 0.6; press Italic 0.7; press ABC 0.6; shot; shown || exit 4
