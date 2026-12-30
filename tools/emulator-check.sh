#!/usr/bin/env bash
# Drives the debug build on the emulator and leaves screenshots + evidence behind.
# Run as one command from the CI: the emulator action runs each line in its own shell,
# so all the state lives in this file instead.
set -x
PKG=com.moaz.appforge
# "عايز تطبيق مطعم بيتزا" as base64, so no shell encoding can mangle it.
PROMPT=2LnYp9mK2LIg2KrYt9io2YrZgiDZhdi32LnZhSDYqNmK2KrYstin

shot() { adb exec-out screencap -p > "$1"; }
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$1" >/dev/null 2>&1; }
tap_text() {
  local coord
  coord=$(python3 tools/tap.py "$1" "$2" 2>/dev/null)
  if [ -n "$coord" ]; then
    adb shell input tap $coord
    echo "TAPPED '$2' at $coord"
  else
    echo "NO NODE for '$2'"
  fi
}

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm list packages | grep appforge

echo "=== 1. empty library"
adb shell am start -n $PKG/.LibraryActivity
sleep 8
shot 01-library-empty.png

echo "=== 2. generate screen before any key is set"
adb shell am start -n $PKG/.GenerateActivity
sleep 5
shot 02-generate.png
adb shell am force-stop $PKG

echo "=== 3. end to end through the real generate path (mock Gemini)"
adb shell am start -n $PKG/.MockGenerateActivity --es prompt_b64 "$PROMPT"
sleep 18
shot 03-viewer.png
adb shell dumpsys activity activities | grep -m1 mResumedActivity

echo "=== 3b. tap the first + inside the generated app (fixed point: web content is not in the a11y tree)"
dump ui-viewer.xml
tap_text ui-viewer.xml "+"
adb shell input tap 107 383
sleep 3
shot 04-viewer-cart.png

echo "=== 4. cold start: the app must still be in the library"
adb shell am force-stop $PKG
adb shell am start -n $PKG/.LibraryActivity
sleep 6
shot 05-library-one.png

echo "=== 5. reopen it from the library"
dump ui-library.xml
tap_text ui-library.xml "بيتزا النور"
sleep 8
shot 06-viewer-reopened.png
adb shell dumpsys activity activities | grep -m1 mResumedActivity

echo "=== 6. settings"
adb shell am force-stop $PKG
adb shell am start -n $PKG/.SettingsActivity
sleep 5
shot 07-settings.png

echo "=== 7. a real Gemini call with a deliberately invalid key"
adb shell am force-stop $PKG
adb shell am start -n $PKG/.SettingsActivity --es test_key "AIzaSyDELIBERATELYINVALIDKEY0000000000000"
sleep 3
adb shell am start -n $PKG/.GenerateActivity --ez autostart true --es prompt_b64 "$PROMPT"
sleep 22
shot 08-bad-key.png

echo "=== evidence"
adb logcat -d -v time > logcat.txt
adb shell run-as $PKG cat files/last_request.json > last_request.json 2>/dev/null || true
adb shell run-as $PKG cat files/library.json > library.json 2>/dev/null || true
adb shell run-as $PKG ls -lR files > library_files.txt 2>/dev/null || true
ls -l *.png *.txt *.json || true
