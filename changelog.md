# NextBoard changelog

## v1.0.7
### New
* A first page: what you copied last, one tap to paste it, and all pages by name. The NextBoard icon beside the microphone opens it, and it is on every page to bring you back
* Put the tool you use most beside the microphone, like the computer keys or the calculator. Tap the pencil on the first page to choose. Hold it there to get to the first page
* Links, numbers and emails have a button on their clip. One tap pastes only that, without the text or the brackets around it
* Icons above the clips show only your links, numbers, emails, pictures, pinned clips and so on
* Short words: give a clip a word like addr. Type addr in any app and the clip is one tap away
* Lock a clip, and it is gone from the list, the search and the first page until you open it with your fingerprint or PIN. Locked clips are hidden, not encrypted
* Deleted a clip by mistake? Undo is there for a few seconds
* Typed in the wrong language? Change the language and tap once, and your last words are typed again with the right letters. It works between all languages of your Gboard, and you can turn it off
* 10 more languages: Arabic, Russian, Turkish, Spanish, Portuguese, Indonesian, Hindi, German, French and Chinese
* The Edit page has icons for cut, copy, paste, undo and more
* Something does not work? The settings page writes a report into Download that you can send. Your clips and what you type are not in it
### Fixed
* The pages follow your Gboard theme now, with its background and the colors of its keys. After you change the theme they have the new one the next time the keyboard opens
* 5/6 shows its result while you type, like other sums. Dates like 5/6/2026 are left alone

## v1.0.6
### New
* Calculator: type 12*8 in any app and two buttons stand above the letters, 96 and 12*8=96. Tap the one you want to write. It knows √ π × ÷ ^ ² ! % and brackets, sin, cos, tan, log and ln, and Persian and Arabic digits. You can turn it off
* A page with a calculator, with keys for all of these
* NextBoard is in the menu of Gboard now, with all its pages by name
* Clips can go by themselves after a day, a week or a month
* The Edit page has upper and lower case, start and end of the text, and Del. Copy with nothing selected copies everything
* Backup: your clips, pictures, pins, settings and fonts in one file, with a password if you want one. Bring it back on this phone or on a new one, what is already there stays
* The settings page is new, with a part for the clipboard, typing, symbols, the look and backups
* The clip editor has pointers to pull: one below the cursor, two when you hold a word to select it. Or slide your finger along a line and the cursor goes with it
* Cut, copy, paste and select all are in the clip editor too, between Cancel and Save
### Fixed
* Moving the cursor, selecting and deleting in the clip editor made the keyboard hang for a moment each time

## v1.0.5
### Fixed
* On some phones NextBoard was gone from Gboard after the update to 1.0.4. It is back, with everything you saved

## v1.0.4
### New
* Select all, Cut and Copy on the Edit page work in Termux too. After Select all the next key, clip or paste replaces the whole line, and a backspace empties it, also with several lines in Claude Code. Cut and Copy know what you typed since the last Enter, with suggestions in Termux turned on
* Ctrl+A can do the same in Termux. It is off, and the settings page tells you what changes before you turn it on
* Select on the Edit page can be Enter in Termux, for games and menus there. It is off too, turn it on in the settings page
### Fixed
* With suggestions in Termux turned on, the bar above the keyboard jumped up and down once whenever Termux opened

## v1.0.3
### Fixed
* In Termux nothing came when you tapped the text you just copied, above the letters. The Paste key on the Edit page and clips that Android pastes had the same problem
* In KernelSU and WebUI X the settings page could say that you should open it from your root manager, and saved nothing

## v1.0.2
### New look
* The menu is one switch with icons now, in the look of Gboard, and all of it is there without moving it. Hold an icon to see its name
* ABC, the way back to the letters, can be on the left too, for the left hand. It is on the settings page
* Icons for all, copy, paste and delete too when several clips are selected

### Fixed
* NextBoard was gone after switching to another keyboard and back, until Gboard or the phone started again

## v1.0.1
### Fixed
* The Clipboard button sometimes opened Gboard's own clipboard. It happened when the keyboard was in another language than the phone, and Text editing, Scan and the emoji button had the same problem
* Suggestions and corrections in Termux sometimes left wrong letters in the word
* Ctrl, Alt and Win work with the letters of more layouts: Arabic, Russian, Ukrainian, Belarusian, Hebrew, Greek, Georgian, Thai and Korean. Before it was only Latin and Persian
* The emoji button in fields that refuse emoji works with the Russian layout too

## v1.0.0
The first public version. NextBoard puts into your Gboard what it is missing, and Gboard keeps its look, languages and updates.

### Clipboard
* Keeps every text and picture you copy, without a limit or with the one you choose. New screenshots too, if you like
* Search in all the texts, pin the ones you need, edit them right there
* Hold a clip to select several, then copy, paste or delete them together
* A tapped clip is typed, so it works in apps that do not allow pasting. Android's own paste is a switch away

### Keys and editing
* A button beside the microphone opens Esc, Tab, Ctrl, Alt, Shift, Win, Home, End, PgUp, PgDn, arrows and F1 to F12
* Ctrl, Alt and the others work together with Gboard's own letters
* Word suggestions in Termux, with or without correction. Switch them on in the settings
* A page to select, cut, copy, paste, undo and move by word or by line

### Scan
* Finds QR codes, barcodes and text, and types the one you tap
* Reads from the camera, a picture, the screen in front of you, or the app you were in before
* Small and dense codes in a picture are read too

### Symbols, fonts and emoji
* Every symbol your phone can draw, coding and math first, with a search by name
* 58 text fonts that everyone can see, with own styles for Persian and Arabic
* Emoji also in the fields where Gboard refuses them
* Any font and any emoji set of yours for the whole keyboard
