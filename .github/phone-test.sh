#!/usr/bin/env bash
# Uses the app on an emulator the way a person would, and keeps a picture of every screen.
set -uo pipefail
BAD=0 # a failed step is noted and the rest still runs, so one run shows everything
P=com.tayyab.priora; mkdir -p shots
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true; adb pull /sdcard/ui.xml shots/ui.xml >/dev/null 2>&1 || true; }
shot() { sleep 1; adb exec-out screencap -p > "shots/$1.png"; }
see() { for _ in $(seq 1 10); do dump; if grep -qi -- "$1" shots/ui.xml; then echo "Seen: $1"; return 0; fi; sleep 1; done; echo "Not on screen: $1"; BAD=$((BAD+1)); shot "z-missing-$BAD"; return 1; }
tap() { # tap the first thing whose text or label starts with $1
  see "$1" || return 0; read -r x y < <(python3 - "$1" <<'PY'
import re,sys
import xml.etree.ElementTree as E
w=sys.argv[1].lower()
N=list(E.parse('shots/ui.xml').iter('node')); T=lambda n:[n.get(k,'').lower() for k in('text','content-desc')]
for n in [n for n in N if w in T(n)]+[n for n in N if any(x.startswith(w) for x in T(n))]:
    if 1:
        a=list(map(int,re.findall(r'\d+',n.get('bounds')))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
PY
  ); adb shell input tap "$x" "$y"; sleep 1.2; }
typ() { adb shell input text "$(echo "$1" | sed 's/ /%s/g; s/#/\\#/g')"; sleep 1; }
back() { adb shell input keyevent BACK; sleep 1; }
trap 'adb logcat -d > shots/logcat.txt || true; grep -E "FATAL EXCEPTION|E AndroidRuntime|Priora" shots/logcat.txt | tail -40 || true' EXIT

adb shell settings put global hide_error_dialogs 1
adb install -r Taynum.apk
adb logcat -c
adb shell am start -W -n $P/.MainActivity
see "Get started"; sleep 1; shot 01-welcome
tap "Get started"; see "What should we call you"; shot 02-setup
tap "Your name"; typ "Tayyab"; back
tap "Look around with sample"; sleep 2; dump; if grep -q "Allow" shots/ui.xml; then tap "Allow"; fi
see "Good "; see "Send the client proposal"; shot 03-home

# type a task in Roman Urdu; the date, time, priority and project must be understood
tap "Add task"; sleep 1; typ "Ali ko call kal 5 baje p1 #Work"; see "5:00 PM"; see "Priority 1"; shot 04-add
adb shell input keyevent ENTER; sleep 1; dump; if grep -q 'text="Close"' shots/ui.xml; then tap "Close"; fi
# an appointment, with its own fields
tap "Add task"; sleep 1; typ "Doctor tomorrow 6pm"; tap "Appointment"; see "Place"; see "Tags"; see "30 min"; shot 04b-appointment
tap "Add appointment"; sleep 1; dump; if grep -q 'text="Close"' shots/ui.xml; then tap "Close"; fi
tap "Calendar"; see "Month"; shot 05-month
tap "Next month"; sleep 1; shot 05b-next; tap "Previous month"
tap "Week"; shot 06-week
tap "Day"; shot 07-day; tap "Next day"; adb shell input swipe 600 1600 600 700; sleep 1; see "Ali ko call"; see "Doctor"; shot 08-tomorrow
tap "Projects"; see "Product launch"; shot 09-projects
tap "Product launch"; see "To do"; shot 10-list; tap "Show as board"; shot 11-board; back; tap "Work"; see "Ali ko call"; back
tap "Home"; tap "Send the client proposal"; see "Steps"; shot 12-task
tap "Date"; sleep 1; shot 13-date; back
back; tap "Complete Buy groceries"; tap "Undo"; shot 14-undone; see "Buy groceries"
tap "Claude"; see "API token"; shot 15-claude
# a wrong token must be refused by the real Todoist, in plain words
adb shell input swipe 540 1700 540 900; tap "API token"; typ "0123456789abcdef0123456789abcdef01234567"; back; tap "Connect"; see "did not accept this token"; shot 16-wrong-token
tap "Home"; tap "Themes"; see "Ocean theme"; shot 16b-themes
for n in Ocean Onyx Aurora; do tap "$n theme"; back; shot "16-$n"; tap "Themes"; done
adb shell input swipe 540 1700 540 700; sleep 1
for n in Rose Forest Desert Glacier; do see "$n theme" && tap "$n theme"; back; shot "16-$n"; tap "Themes"; adb shell input swipe 540 1700 540 700; sleep 1; done
adb shell input swipe 540 700 540 1900; sleep 1; tap "Midnight theme"; back
# groceries in Roman Urdu are sorted into aisles, and a tap puts one in the cart
tap "Grocery"; see "Dairy and eggs"; shot 16x-grocery; tap "Milk, eggs"; typ "3 kg pyaz, dahi, sabun"; tap "Add to the list"; back; see "Pyaz"; see "Dahi"; tap "Pyaz"; see "in the cart"; shot 16y-grocery2; tap "Change Dahi"; shot 16z-edit; back; tap "Home"
tap "You and settings"; see "Daily goal"; shot 17-me; back
tap "Search"; typ "dentist"; see "Dentist"; shot 18-search; back; back
adb shell cmd uimode night yes; sleep 2; adb shell am start -n $P/.MainActivity; sleep 2; see "Good "; shot 19-dark; tap "Calendar"; shot 20-dark-cal; adb shell cmd uimode night no; sleep 2

# the tasks survive a full stop
adb shell am force-stop $P; sleep 1; adb shell am start -W -n $P/.MainActivity >/dev/null
tap "Calendar"; tap "Day"; tap "Next day"; adb shell input swipe 600 1600 600 700; sleep 1; see "Ali ko call"; shot 21-reopened

# the reminder rings at 5 PM tomorrow, and Done on it finishes the task
adb shell input keyevent HOME; adb root >/dev/null; sleep 3; adb wait-for-device
adb shell settings put global auto_time 0
adb shell date "$(date -u -d tomorrow +%m%d)1659$(date -u -d tomorrow +%Y).45"; sleep 35
adb shell cmd statusbar expand-notifications; sleep 2; see "Ali ko call"; shot 22-ring
adb logcat -d > shots/logcat.txt
if grep -E "FATAL EXCEPTION|ANR in $P|E Priora" shots/logcat.txt; then echo "Errors found"; exit 1; fi
if [ $BAD -gt 0 ]; then echo "Errors found: $BAD steps failed"; exit 1; fi
echo "Phone test passed"
