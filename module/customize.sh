# Run by the root app while it installs the zip (sourced: ui_print, abort, ARCH, API are its own).
[ "$ARCH" = arm64 ] || abort "! NextBoard needs a 64-bit ARM phone"
[ "$API" -ge 31 ] || abort "! NextBoard needs Android 12 or newer"
pm path com.google.android.inputmethod.latin >/dev/null 2>&1 || ui_print "! Gboard is not installed, NextBoard does nothing without it"

zygisk=
for z in /data/adb/modules/*; do
  case "$z" in */zygisksu|*/rezygisk|*/yukizygisk) ;; *) [ -f "$z/lib64/libzygisk.so" ] || continue ;; esac
  [ -f "$z/disable" ] || [ -f "$z/remove" ] || zygisk=1
done
[ "$(magisk --sqlite "SELECT value FROM settings WHERE key='zygisk'" 2>/dev/null)" = "value=1" ] && zygisk=1
[ -n "$zygisk" ] || ui_print "! No Zygisk found. Switch it on in Magisk, or install Zygisk Next or ReZygisk"
ui_print "- Restart the phone, then open Gboard"
