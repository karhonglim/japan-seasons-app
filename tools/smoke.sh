#!/usr/bin/env bash
# Opens the release build on the connected device, saves a place, restarts, and fails on any crash.
set -euo pipefail
app=io.github.karhonglim.japanseasons
mkdir -p smoke
tap() { # tap the first thing whose text or description is $1
  for _ in 1 2 3 4 5 6 7 8; do
    adb exec-out uiautomator dump /dev/tty > smoke/ui.xml || true
    xy=$(python3 - "$1" <<'P'
import re, sys
s = open('smoke/ui.xml', errors='ignore').read()
for n in re.findall(r'<node [^>]*>', s):
    if f'text="{sys.argv[1]}"'.lower() in n.lower() or f'content-desc="{sys.argv[1]}"'.lower() in n.lower():
        a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups()); print((a + c) // 2, (b + d) // 2); break
P
)
    if [ -n "$xy" ]; then adb shell input tap $xy; sleep 3; return; fi
    sleep 3
  done
  echo "Not on screen: $1"; adb exec-out screencap -p > smoke/missing.png; adb logcat -d -b crash; exit 1
}
shot() { adb exec-out screencap -p > "smoke/$1.png"; }
adb install -r app/build/outputs/apk/release/app-release.apk
adb logcat -c
adb shell am start -W -n $app/.MainActivity; sleep 6; shot 1-start
# the month strip starts near this month: pull it back to the start of the year
adb exec-out uiautomator dump /dev/tty > smoke/ui.xml
y=$(python3 -c "
import re, datetime
n = [n for n in re.findall(r'<node [^>]*>', open('smoke/ui.xml', errors='ignore').read()) if 'content-desc=\"%s\"' % datetime.date.today().strftime('%B') in n][0]
print(sum(map(int, re.search(r'bounds=\"\[\d+,(\d+)\]\[\d+,(\d+)\]', n).groups())) // 2)")
for _ in 1 2 3; do adb shell input swipe 200 "$y" 950 "$y" 300; sleep 1; done
tap April; tap "Cherry blossom"; shot 2-moment
tap "Save Senso-ji to trip list"; tap Back
tap Map; shot 3-map
tap Trip; tap "Remind me before a season starts"; tap Allow; shot 4-trip
adb shell am force-stop $app; adb shell am start -W -n $app/.MainActivity; sleep 5
tap Trip; tap Senso-ji; shot 5-saved-after-restart
adb shell input tap 300 1000; sleep 4; shot 6-photo
adb shell dumpsys jobscheduler | grep -q "$app" || { echo "The daily check is not scheduled"; exit 1; }
if adb logcat -d -b crash | grep -q "$app"; then adb logcat -d -b crash; exit 1; fi
echo "Release build works"
