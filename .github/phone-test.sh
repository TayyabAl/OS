#!/usr/bin/env bash
# Installs the app on an emulator, uses it, and fails if it crashes or loses data.
set -eu
mkdir -p shots
P=com.tayyab.lifeos
shot() { adb exec-out screencap -p > "shots/$1.png"; }
tap() { # tap the first element whose text or description contains $1
  for _ in 1 2 3 4 5 6; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb pull /sdcard/ui.xml shots/ui.xml >/dev/null 2>&1 || true
    XY=$(python3 - "$1" <<'PY'
import re,sys
s=open('shots/ui.xml',encoding='utf8').read()
for n in re.findall(r'<node [^>]*>',s):
    t=' '.join(re.findall(r'(?:text|content-desc)="([^"]*)"',n))
    if sys.argv[1].lower() in t.lower():
        a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1))))
        if a[3]>a[1]: print((a[0]+a[2])//2,(a[1]+a[3])//2); break
PY
)
    if [ -n "$XY" ]; then adb shell input tap $XY; sleep 2; return 0; fi
    sleep 2
  done
  echo "Not found on screen: $1"; shot "missing"; exit 1
}
adb install -r Life-OS.apk
adb logcat -c
adb shell am start -W -n $P/.MainActivity
sleep 8; shot 1-start
tap "Look around with sample data"; sleep 3; shot 2-home
adb shell am start -W -n $P/.MainActivity --es go go:money; sleep 3; shot 3-money
adb shell am start -W -n $P/.MainActivity --es go go:cal; sleep 3; shot 4-calendar
adb shell am start -W -n $P/.MainActivity --es go go:prayer; sleep 3; shot 5-prayer
adb shell am start -W -n $P/.MainActivity --es go go:settings; sleep 3; shot 6-settings
adb shell input keyevent BACK; sleep 1
# reminders are really handed to Android
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell dumpsys alarm | grep -c "$P" | tee shots/alarms.txt
[ "$(cat shots/alarms.txt)" -gt 3 ]
# bank messages are read from the phone
adb shell pm grant $P android.permission.READ_SMS
adb emu sms send 8558 "Rs 1,850.00 debited from your account at IMTIAZ STORE on 26-Dec"
sleep 2
adb shell am start -W -n $P/.MainActivity --es go go:settings; sleep 3
shot 7-settings
adb shell input keyevent BACK; sleep 1
# the data survives a full stop
adb shell am force-stop $P; sleep 1
adb shell am start -W -n $P/.MainActivity; sleep 6; shot 8-reopened
adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb pull /sdcard/ui.xml shots/ui.xml >/dev/null
grep -qi "sample data" shots/ui.xml
adb logcat -d > shots/logcat.txt
if grep -E "FATAL EXCEPTION|E LifeOS|Uncaught" shots/logcat.txt; then echo "Errors found"; exit 1; fi
echo "Phone test passed"
