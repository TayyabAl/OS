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
see() { # wait until $1 is on screen
  for _ in $(seq 1 12); do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb pull /sdcard/ui.xml shots/ui.xml >/dev/null 2>&1 || true
    if grep -qi "$1" shots/ui.xml; then echo "Seen: $1"; return 0; fi
    sleep 2
  done
  echo "Not on screen: $1"; shot "missing"; exit 1
}
page() { adb shell am start -W -n $P/.MainActivity --es go "$1" >/dev/null; sleep 3; }
trap 'adb logcat -d > shots/logcat.txt || true; grep -E "FATAL EXCEPTION|AndroidRuntime|LifeOS|chromium.*(Uncaught|ERROR:CONSOLE)" shots/logcat.txt | tail -20 || true' EXIT

# the emulator's own launcher sometimes hangs; its popup must not cover the app
adb shell settings put global hide_error_dialogs 1
adb install -r Life-OS.apk
adb logcat -c
adb shell am start -W -n $P/.MainActivity
sleep 6; see "Look around"; shot 1-start
tap "Look around with sample data"; see "Left this month"; shot 2-home
page go:money; see "Where it went"; shot 3-money
page go:cal; see "Calendar"; shot 4-calendar
page go:prayer; see "Fajr"; shot 5-prayer

# a bank message becomes an expense by itself
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell pm grant $P android.permission.READ_SMS
adb emu sms send 8558 "Rs 1,850.00 debited from your account at IMTIAZ STORE on 26-Dec"
sleep 4
page go:settings; see "Bank SMS"; shot 6-settings
tap "Turn on"; page go:money; see "IMTIAZ"; shot 7-sms-added

# forms, and the dark look
page new:txn; see "Amount"; shot 7b-form; adb shell input keyevent BACK; sleep 1; adb shell input keyevent BACK; sleep 1
adb shell cmd uimode night yes; sleep 3; page go:today; see "Left this month"; shot 7c-dark; adb shell cmd uimode night no; sleep 2

# the data survives a full stop
adb shell am force-stop $P; sleep 1
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 5
see "Left this month"; page go:money; see "IMTIAZ"; shot 8-reopened

# an alarm really rings: move the clock to just before 7:30 tomorrow
adb shell dumpsys alarm | grep -c "$P"
adb shell input keyevent HOME
adb root >/dev/null; sleep 3; adb wait-for-device
adb shell settings put global auto_time 0
adb shell date "$(date -u -d tomorrow +%m%d)0729$(date -u -d tomorrow +%Y).40" || true
adb shell date
sleep 45
adb shell dumpsys notification --noredact | grep -A25 "pkg=$P" | grep -E "android.title|android.text" | head -4 | tee shots/ring.txt
adb shell cmd statusbar expand-notifications; sleep 2; shot 9-alarm
grep -q "android.title" shots/ring.txt
adb shell dumpsys notification --noredact > shots/n.txt; grep -q "1 meeting, 2 overdue. First: Client review" shots/n.txt; rm shots/n.txt

adb logcat -d > shots/logcat.txt
echo "App uid: $(adb shell pm list packages -U $P)"
grep "Uncaught remote exception" shots/logcat.txt | grep -o "UID [0-9]*" | sort | uniq -c || true
U=$(adb shell pm list packages -U $P | tr -d '\r' | sed 's/.*uid://')
for u in $(grep "Uncaught remote exception" shots/logcat.txt | grep -o "UID [0-9]*" | cut -d' ' -f2 | sort -u); do echo "Uid $u is $(adb shell pm list packages --uid $u | tr '\r\n' '  ')"; done
# errors of this app only: a crash, its own log, a page error, or a system call it made that failed
if grep -E "FATAL EXCEPTION|ANR in $P|E LifeOS|chromium.*Uncaught|Uncaught remote exception.*UID $U\." shots/logcat.txt; then echo "Errors found"; exit 1; fi
echo "Phone test passed"
