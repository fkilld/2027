#!/bin/bash
# Run from the repo root with one emulator booted: installs dist/YearLeft.apk, tries each feature, saves screenshots to docs/screens.
set -u
OUT=docs/screens
LOG=$OUT/result.txt
mkdir -p "$OUT"
rm -f "$OUT"/*
FAILED=0

say() { echo "$*" | tee -a "$LOG"; }
fail() { say "FAIL: $*"; FAILED=1; }
shot() { sleep "${2:-4}"; adb exec-out screencap -p > "$OUT/$1.png"; }
home() { adb shell input keyevent KEYCODE_HOME; sleep 3; }
relock() { adb shell input keyevent KEYCODE_SLEEP; sleep 4; adb shell input keyevent KEYCODE_WAKEUP; }
unlock() { adb shell wm dismiss-keyguard; sleep 2; }
app() { adb shell am start -W -n app.yearleft/.MainActivity >/dev/null; sleep 4; }

# Taps the first thing on screen whose text is, or else contains, $1.
tap() {
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
    python3 - "$1" <<'PY'
import re, subprocess, sys, xml.etree.ElementTree as ET
want = sys.argv[1].lower()
nodes = list(ET.parse('/tmp/ui.xml').iter('node'))
label = lambda n: (n.get('text') or n.get('content-desc') or '').lower()
hits = [n for n in nodes if label(n) == want] or [n for n in nodes if want in label(n)]
if not hits:
    print('on screen:', [label(n) for n in nodes if label(n)])
    sys.exit(1)
x1, y1, x2, y2 = map(int, re.findall(r'\d+', hits[0].get('bounds')))
subprocess.run(['adb', 'shell', 'input', 'tap', str((x1 + x2) // 2), str((y1 + y2) // 2)], check=True)
PY
}

adb logcat -c
# The image ships with no lock screen; turn the swipe one on so it can be checked.
adb shell locksettings set-disabled false
adb install -r dist/YearLeft.apk || { fail "install"; exit 1; }
say "Android $(adb shell getprop ro.build.version.release | tr -d '\r'): installed"

app; shot 1-app

tap "set live wallpaper" || fail "no 'Set live wallpaper' button"
shot 2-preview 10
tap "set wallpaper" | tee -a "$LOG" || tap "set" | tee -a "$LOG"
sleep 4
tap "home screen" | tee -a "$LOG"
sleep 5
home
if adb shell dumpsys wallpaper | grep -q "app.yearleft"; then say "live wallpaper: set"; else fail "live wallpaper not set"; fi
shot 3-home
shot 4-home-a-minute-later 65
relock; shot 5-lock-before 5
unlock

app
tap "lock screen picture" || fail "no picture switch"
sleep 5
home
relock; shot 6-lock-picture 5
unlock

adb shell pm grant app.yearleft android.permission.POST_NOTIFICATIONS
app
tap "lock screen notification" || fail "no notification switch"
sleep 3
home
adb shell cmd statusbar expand-notifications; shot 7-notification
adb shell cmd statusbar collapse; sleep 2
relock; shot 8-lock-picture-and-notification 5
unlock

app
tap "lock screen picture" || fail "no picture switch"
sleep 5
home
relock; shot 9-lock-after-picture-off 5
unlock

adb logcat -d -s AndroidRuntime:E YearLeft:V > "$OUT/logcat.txt"
if grep -q "app.yearleft" "$OUT/logcat.txt"; then fail "the app crashed, see logcat.txt"; fi
if grep -q "Could not" "$OUT/logcat.txt"; then fail "a lock screen step failed, see logcat.txt"; fi
[ "$FAILED" = 0 ] && say "PASSED"
exit "$FAILED"
