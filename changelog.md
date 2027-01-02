# NextBoard changelog

## v1.1.1
### Changed
* The Emoji button is gone from the NextBoard menu, Gboard has its own. Symbols is in its place

### Fixed
* Symbols opened from the emoji page got smaller when you sent a message
* The way from Symbols to emoji did nothing when the phone was busy
* One tap on it is one vibration now, not several

## v1.1.0
### New: Format
* **Bold, code, lists, links** and more with one tap
* Writes them the way GitHub, .md files, Telegram, WhatsApp or Discord want
* Changes only what you selected, or the word at the cursor
* A second tap takes it off again
* Works in Termux too

Open it from the Edit page or the NextBoard menu.

### Also new
* **Paste as code:** hold a clip
* **Calmer bar:** Symbols and Fonts moved to the NextBoard menu

### Fixed
* Short messages were hidden when Gboard's notifications are off

## v1.0.9
### Fixed
* The button was missing after a restart on some phones, until Gboard started again
* While the phone is locked, nobody can open your clips, Scan or Fix it
* Tapping "Write a report" many times could turn NextBoard off

## v1.0.8
### New page: Fix it
* **Tidy** repairs copied commands with broken lines
* **Fix** corrects your mistakes and adds nothing
* **Cleaner** makes your text ready to send
* Works in every app. In Termux, turn on suggestions first

Tidy needs no AI. Fix and Cleaner send your text to the AI you choose, only when you tap them. You need your own key, a free one works.

### Also new
* **Dates:** type a date and tap it in your other language
* **Scan:** copy any code, link or number it finds
* **Clipboard:** doubles can go by themselves
* **Short words:** their clips stay when you clean up

### Fixed
* Undo always brings back the newest clip

## v1.0.7
### Clipboard
* **Only the link:** links, numbers and emails have a button on their clip. One tap pastes just that
* **Filters:** icons above the clips show only links, numbers, emails or pictures
* **Short words:** name a clip addr, type addr in any app, and it is one tap away
* **Locked clips:** hidden until you use your fingerprint or PIN. They are not encrypted
* **Undo:** a deleted clip can come back for a few seconds

### Typing
* **Wrong language?** Change it and tap once, your last words are typed again with the right letters
* **5/6** shows its result while you type, like other sums

### Look
* **First page:** your last clips and all tools in one place. Hold the button beside the microphone
* **Your own button:** a tap on it opens the PC keys as before. Want the clipboard or the first page there? Tap the pencil on the first page and choose
* **Your theme:** the pages have the background and key colors of your Gboard
* **Icons** for cut, copy, paste and undo on the Edit page

### More
* **About:** the sign at the top of the settings page has the version, the Telegram channel and the chat
* **10 new languages:** Arabic, Russian, Turkish, Spanish, Portuguese, Indonesian, Hindi, German, French and Chinese
* **Report a problem:** the settings page writes a file you can send. Your clips and what you type are not in it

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
