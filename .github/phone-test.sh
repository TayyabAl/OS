#!/usr/bin/env bash
# Uses the app on an emulator the way a person would, and keeps a picture of every screen.
set -uo pipefail
BAD=0 # a failed step is noted and the rest still runs, so one run shows everything
P=com.tayyab.priora; mkdir -p shots
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true; adb pull /sdcard/ui.xml shots/ui.xml >/dev/null 2>&1 || true; }
shot() { sleep 1; adb exec-out screencap -p > "shots/$1.png"; }
see() { for _ in $(seq 1 10); do dump; if grep -qi -- "$1" shots/ui.xml; then echo "Seen: $1"; return 0; fi; sleep 1; done; echo "Not on screen: $1"; BAD=$((BAD+1)); shot "z-missing-$BAD"; if [ $BAD -ge 14 ]; then echo "Errors found: too many, stopping"; exit 1; fi; return 1; }
tap() { # tap the first thing whose text or label starts with $1
  local q; for q in 0 1 2 3 4 5 6 7 8 9; do dump; grep -qiE "(text|content-desc)=\"[^\"]*$1" shots/ui.xml && break; case $q in 2|3|4) up;; 5|6|7|8) dn;; *) sleep 1;; esac; done
  see "$1" || return 0; read -r x y < <(python3 - "$1" <<'PY'
import re,sys
import xml.etree.ElementTree as E
w=sys.argv[1].lower()
N=list(E.parse('shots/ui.xml').iter('node')); T=lambda n:[n.get(k,'').lower() for k in('text','content-desc')]
for n in [n for n in N if w in T(n)]+[n for n in N if any(x.startswith(w) for x in T(n))]+[n for n in N if any(w in x for x in T(n))]:
    if 1:
        a=list(map(int,re.findall(r'\d+',n.get('bounds')))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
PY
  ); adb shell input tap "$x" "$y"; sleep 1.2; }
typ() { adb shell input text "$(echo "$1" | sed 's/ /%s/g; s/#/\\#/g')"; sleep 1; }
hide() { adb shell dumpsys input_method | grep -q "mInputShown=true" && back; true; } # closes the keyboard only
back() { adb shell input keyevent BACK; sleep 1; }
trap 'adb logcat -d > shots/logcat.txt || true; grep -E "FATAL EXCEPTION|E AndroidRuntime|Priora" shots/logcat.txt | tail -40 || true' EXIT

adb shell settings put global hide_error_dialogs 1
# the size and large text of a common phone
adb shell wm size 720x1600; adb shell wm density 320; adb shell settings put system font_scale 1.3; sleep 3
dn() { adb shell input swipe 360 500 360 1300; sleep 1; }
up() { adb shell input swipe 360 1150 360 500; sleep 1; }
adb install -r Taynum.apk
adb logcat -c
adb shell am start -W -n $P/.MainActivity
see "Get started"; sleep 1; shot 01-welcome
tap "Get started"; see "What should we call you"; shot 02-setup
tap "Your name"; typ "Tayyab"; back
up; tap "Look around with sample"; sleep 2; dump; if grep -q "Allow" shots/ui.xml; then tap "Allow"; fi
see "My Day"; see "Good "; sleep 1; shot 03-myday

if [ "${1:-a}" = a ]; then
# a task in Roman Urdu with a description: the time, priority and project are understood
tap "Add a task"; sleep 1; shot 04-add-empty; typ "Ali ko call kal 5 baje p1 #Work"; see "5:00 PM"; see "High priority"; tap "Add a description"; typ "Ask about the price"; shot 05-add
tap "Full screen"; tap "Bold"; typ " today"; tap "Bullets"; shot 05b-full; back; see "Subtasks"; tap "Add a subtask"; tap "Subtask"; typ "Find his number"; back; tap "Describe this subtask"; tap "Description of the subtask"; typ "Look in the old phone"; back; shot 05c-subtask
tap "Add task"; sleep 1; dump; if grep -q 'text="Close"' shots/ui.xml; then tap "Close"; fi
# a task two minutes from now: the gold bar must count down to it
T=$(date -u -d "+3 hours" +%H:%M); true
tap "Add a task"; typ "Client meeting $(adb shell date -d @$(( $(adb shell date +%s | tr -d '\r') + 240 )) +%H:%M | tr -d '\r')"; tap "Add event"; sleep 1; dump; if grep -q 'text="Close"' shots/ui.xml; then tap "Close"; fi
see "Next at"; see "Client meeting"; shot 06-countdown; sleep 3; shot 06b-countdown
adb shell cmd statusbar expand-notifications; sleep 2; shot 07-notification; adb shell dumpsys notification --noredact | grep -q "android.title=String (Client meeting)" && echo "Seen: countdown notification" || { echo "Not on screen: countdown notification"; BAD=$((BAD+1)); }; adb shell cmd statusbar collapse; sleep 1
up; shot 08-myday-scrolled
tap "Calendar"; see "Client meeting"; shot 09-days; tap "Month"; shot 10-month; tap "Week"; shot 11-week; tap "Day"; shot 12-day
tap "Lists"; see "Inbox"; shot 13-lists; up; tap "Product launch"; see "To do"; shot 14-project; tap "Show as board"; shot 15-board; back
adb shell pm grant $P android.permission.READ_CALENDAR; tap "Home"; tap "Client meeting"; see "Place"; tap "Notes"; see "What we talked about"; shot 16b-meeting; back; see "Open the meeting notes"; shot 16-task; back
tap "Focus"; see "Start focus"; shot 17-focus; tap "Start focus"; see "Pause"; shot 18-focus-on; tap "Pause"; see "Go on"; tap "Stop"
tap "Clock"; sleep 1; shot 19-clock; tap "Full screen clock"; sleep 1; shot 20-desk; back
tap "Counter"; tap "New counter"; tap "Name"; typ "Istighfar"; back; tap "Create counter"; see "Istighfar"; tap "Istighfar"; for _ in 1 2 3 4 5; do adb shell input tap 360 700; done; see "5"; shot 21-counter; tap "Take back 1"; back; shot 22-counters
tap "More"; see "Groceries"; shot 23-more; tap "Groceries"; see "Dairy and eggs"; tap "Milk, 2 kg"; typ "3 kg pyaz rs 450, dahi rs 200, sabun"; tap "Add to the list"; back; see "Rs 650"; see "Pyaz"; tap "Pyaz"; see "in the cart"; see "Rs 450"; shot 24-grocery; tap "Change Dahi"; see "Price in Rs"; shot 24b-price; back; back
tap "Notes"; tap "New notebook"; tap "Notebook name"; typ "Work"; back; tap "Create notebook"; see "Work"; tap "New page"; see "Meeting"; shot 24c-templates; tap "Meeting"; see "Decided"; shot 24d-page
tap "Write here"; typ " Client said yes"; tap "Bold"; back; shot 24e-page2; tap "Add to the page"; tap "Drawing or handwriting"; adb shell input swipe 150 500 500 800 400; adb shell input swipe 500 500 150 800 400; shot 24f-draw; tap "Done"; see "Meeting"; up; up; shot 24g-page3; back
see "Meeting"; shot 24h-notes; tap "Diary"; see "Tap to write"; tap "Good"; shot 24i-diary; tap "Tap to write"; tap "What happened today?"; typ "A calm and useful day"; back; shot 24j-diarypage; back; see "A calm and useful day"; back; see "Habits"
tap "Habits"; tap "New habit"; tap "Habit, such as"; typ "Morning walk"; back; shot 25a-habit; tap "Create habit"; see "Morning walk"; tap "Morning walk, Today"; see "1 of 1 done today"; shot 25b-habits; back
up; tap "Daily review"; see "Tomorrow"; shot 25c-review; back; up; tap "Monthly report"; see "Tasks finished"; shot 25d-report; back
tap "Lists"; up; up; tap "Start from a template"; shot 25e-templates; tap "Job interview"; see "Read about the company"; shot 25f-project; tap "More"
up; tap "Themes and wallpapers"; see "Harbour theme"; sleep 1; shot 25-themes
for n in Harbour Maple Coffee; do see "$n theme" && tap "$n theme"; tap "Home"; sleep 1; shot "26-$n"; tap "Themes"; done
up; for n in Strategy Horizon Valley Study Grove Summit; do dump; if ! grep -q "$n theme" shots/ui.xml; then adb shell input swipe 360 600 360 1100; sleep 1; dump; grep -q "$n theme" shots/ui.xml || { up; up; }; fi; tap "$n theme"; tap "Home"; sleep 1; shot "27-$n"; tap "Themes"; done
adb shell cmd uimode night yes; sleep 2; tap "Home"; shot 28-dark; adb shell cmd uimode night no; sleep 2
tap "Themes"; tap "Emerald theme"; tap "More"; up; tap "Claude"; see "API token"; shot 29-claude; back
# a PIN: set, asked for after a full stop, wrong one refused, right one opens
up; tap "App lock"; tap "Set a PIN"; for d in 2 5 8 0 2 5 8 0; do tap "$d"; done; see "Change PIN"; back; up; up; tap "Backup"; see "Daily copies"; back; up; up; tap "Settings"; up; see "Keep ringing"; back
adb shell am force-stop $P; sleep 1; adb shell am start -W -n $P/.MainActivity >/dev/null; see "Enter your PIN"; for d in 1 1 1 1; do tap "$d"; done; see "Wrong PIN"
for d in 2 5 8 0; do tap "$d"; done; see "My Day"
tap "Calendar"; tap "Day"; tap "Next day"; up; see "Ali ko call"; tap "Ali ko call"; see "Ask about the price"; shot 29b-task; up; up; see "Find his number"; see "Photo or file"; shot 29c-subtasks; back
tap "More"; up; tap "App lock"; tap "Turn off the lock"; tap "Turn off"; see "Set a PIN"

# the reminder rings at 5 PM tomorrow
adb shell input keyevent HOME; adb root >/dev/null; sleep 3; adb wait-for-device
adb shell settings put global auto_time 0
adb shell date "$(date -u -d tomorrow +%m%d)1659$(date -u -d tomorrow +%Y).45"; sleep 35
adb shell cmd statusbar expand-notifications; sleep 2; shot 30-ring; adb shell dumpsys notification --noredact | grep -q "android.title=String (Ali ko call)" && echo "Seen: reminder" || { echo "Not on screen: reminder"; BAD=$((BAD+1)); }
elif [ "$1" = e ]; then
see "Waypoint"; shot 80-home; tap "More"; shot 81-more; tap "Family"; tap "Add a person"; tap "Name"; for i in 1 2 3 4 5 6 7 8; do adb shell input keyevent DEL; done; typ "Hamza"; hide; up; tap "Date of birth"; tap "Set"; up; adb shell input tap 640 1290; dump; shot 82-person; tap "Save"; see "Sizes for the tailor"; shot 83-member0
tap "New measurements"; shot 84-size0; for f in "Kameez length:42" "Chest:40" "Shoulder:18"; do tap "${f%%:*}"; typ "${f##*:}"; hide; done; shot 84-size; see "text=\"42\""; up; up; up; up; tap "Save"; see "Send to the tailor"; shot 85-member; up; up; shot 86-member2; back; shot 87-family; back
tap "House"; tap "Add a rent"; tap "Receive the rent"; tap "Which house"; typ "G-11 flat"; hide; tap "Name of the other side"; typ "Bilal"; hide; tap "Rent a month"; typ "45000"; hide; shot 88-lease; up; up; up; tap "Save"; see "G-11 flat"; shot 89-house; tap "G-11 flat"; see "Months"; shot 90-lease; tap "Paid, "; see "Received so far"; back
tap "Find"; tap "Add a house"; tap "House, such as"; typ "Street 5"; hide; tap "Rent or price"; typ "60000"; hide; up; up; up; up; tap "Save"; see "Street 5"; shot 91-find; tap "Societies"; tap "Start with"; see "Bahria Town"; tap "Bahria Town"; tap "Add a rate"; tap "Rent or price"; typ "55000"; hide; up; tap "Save"; see "Rs 55,000"; shot 92-society; back; tap "Marla calculator"; see "Sq ft"; shot 93-marla; back; back
tap "Marketing"; tap "Add"; tap "Brand"; typ "Haier"; tap "Product, such"; typ "LED 43"; hide; tap "Price before"; typ "80000"; tap "Offer price"; typ "60000"; hide; tap "11.11"; shot 94-offer; up; up; up; tap "Save"; see "25%"; shot 95-offers; tap "Boards"; shot 96-boards; tap "Calendar"; tap "Add a post on"; tap "What is it about"; typ "New year sale"; hide; up; up; tap "Save"; see "New year sale"; shot 97-calendar; back
tap "Cleaning"; tap "Start with 8"; see "Sweep and mop"; shot 98-cleaning; tap "Done, "; back; tap "Bills"; tap "Add a bill"; tap "Amount"; typ "4500"; hide; up; up; tap "Save"; see "4,500"; shot 99-bills; tap "Paid, "; back; tap "Car"; tap "Add a vehicle"; tap "Car or bike"; typ "Civic"; hide; up; tap "Save"; tap "Civic"; tap "Fuel"; tap "Meter reading"; typ "12000"; tap "Litres"; typ "30"; tap "Paid"; typ "8000"; hide; up; tap "Save"; see "30 litres"; tap "Wash"; see "Last wash"; shot 100-car; back; back
tap "Laundry"; shot 101-laundry; back; tap "Inventory"; tap "Add a thing"; tap "What is it"; typ "Fridge"; hide; tap "Kitchen"; up; up; up; tap "Save"; see "Fridge"; shot 102-things; back; tap "Helpers"; shot 103-helpers; back; tap "Loans"; tap "Add a loan"; tap "Name"; typ "Ali"; hide; tap "Amount"; typ "5000"; hide; up; up; tap "Save"; see "Rs 5,000"; shot 104-loans; back
tap "Namaz"; see "Next at"; shot 105-namaz; tap "Remind me at"; up; up; shot 106-namaz2; back; tap "Documents"; see "Set a PIN first"; shot 107-docs; back; tap "Search everything"; tap "Search everything"; typ "civic"; hide; see "vehicle"; shot 108-find; back
( for i in $(seq 1 60); do adb emu geo fix 73.0565 33.7206 >> /tmp/geo; sleep 2; done ) &
sleep 1; tail -2 /tmp/geo; adb shell dumpsys location | grep -iE "provider( \[|:)|enabled" | head -8; tap "My area"; tap "Show my area"; for w in "While using"; do tap "$w"; done; sleep 14; shot 112-here; see "Islamabad"; tap "Keep it in"; dump; python3 - <<'PY' > /tmp/sw
import re
import xml.etree.ElementTree as E
N=[n for n in E.parse('shots/ui.xml').iter('node') if n.get('checkable')=='true']
a=list(map(int,re.findall(r'\d+',N[-1].get('bounds')))) if N else [600,900,600,900]; print((a[0]+a[2])//2,(a[1]+a[3])//2)
PY
adb shell input tap $(cat /tmp/sw); sleep 8; adb shell cmd statusbar expand-notifications; sleep 2; shot 113-herenote; adb shell cmd statusbar collapse; adb shell dumpsys activity services $P | grep -q HereService && echo "Seen: area service" || { echo "Not on screen: area service"; BAD=$((BAD+1)); }; back; tap "Home"; shot 114-herehome; tap "More"
tap "Help and about"; see "Poore din"; shot 115-help; tap "App mein kya"; shot 116-news; tap "App mein kya"; tap "Kya karna"; typ "rehmanabad"; tap "Waypoint"; hide; see "Rehmanabad se"; shot 117-helpway; tap "English"; shot 118-helpen; back
up; up; tap "Backup and restore"; tap "Save"; sleep 3; shot 109-save; tap "Save"; see "Backup saved\|Last saved"; shot 110-saved
back; tap "Focus"; tap "Lengths and beep"; see "Beep when"; shot 119-beep; back; tap "Start focus"; see "Pause"; adb root >/dev/null; sleep 3; adb wait-for-device; adb shell settings put global auto_time 0; adb shell date "$(date -u -d "$(adb shell date -u "+%Y-%m-%d\ %H:%M:%S") 24 minutes 30 seconds" +%m%d%H%M%Y.%S)"; for _ in $(seq 1 60); do adb logcat -d | grep -q "beep x4" && break; sleep 2; done; adb logcat -d | grep -q "beep x4" && echo "Seen: beep" || { echo "Not on screen: beep"; BAD=$((BAD+1)); }; shot 120-over; adb pull "/sdcard/Download/" shots/dl >/dev/null 2>&1; ls -la shots/dl; adb shell pm clear $P >/dev/null; adb shell pm grant $P android.permission.POST_NOTIFICATIONS; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 3; shot 111-fresh
# a new phone: everything must come back from the file
tap "Get started"; tap "Your name"; typ "Tayyab"; hide; up; tap "Start"; sleep 2; tap "More"; tap "Backup and restore"; tap "Restore"; sleep 3; shot 121-pick; tap "TAYNUM backup"; see "Backup restored"; shot 122-restored; back; dn; dn; dn; dn; tap "Family"; see "Hamza"; tap "Hamza"; see "Send to the tailor"; shot 123-hamza; back; back; tap "House"; see "G-11 flat"; back; tap "Loans"; see "Rs 5,000"; back; tap "Car"; see "Civic"; shot 124-back
elif [ "$1" = f ]; then
tap "More"; tap "Waypoint"; tap "From"; tap "Stop, such as"; typ "rehman"; hide; shot 130-pick; tap "Rehmanabad"; tap "To"; tap "Stop, such as"; typ "26 num"; hide; tap "26 Number"; see "Route 1"; see "Route 2"; shot 131-routes; tap "Route 1"; see "Get on at"; shot 132-open; up; up; shot 133-stops; tap "Faizabad"; tap "Hub"; tap "Signal"; tap "Heavy traffic"; tap "When is it busy"; typ "5 to 7 PM"; hide; shot 134-stop; up; up; tap "Save"; see "busy 5 to 7"; shot 135-marked; up; up; tap "Keep this route"; tap "Wake me before"; see "Stop alarm"; tap "Allow the location"; tap "While using"; sleep 6; shot 136-ride; tap "Start by the minutes"; see "On the way to"; shot 137-riding; adb shell dumpsys activity services $P | grep -q RideService && echo "Seen: ride service" || { echo "Not on screen: ride service"; BAD=$((BAD+1)); }; tap "Turn off"; see "By the minutes"; back
dn; dn; dn; dn; dn; tap "All buses"; see "Metro lines"; shot 138-buses; tap "Bus number"; typ "fr7"; hide; tap "PIMS to High Court"; see "Karachi Company"; shot 139-line; tap "Karachi Company"; up; tap "Get on here"; up; up; tap "G-11 Markaz"; up; tap "Get off here"; dn; dn; dn; see "Karachi Company to G-11 Markaz"; shot 140-segment; tap "Correct the stops"; sleep 1; shot 141-edit; back; hide; back; back; back
tap "Meal planner"; see "No more asking"; tap "Diet and dislikes"; tap "Everybody"; tap "No beef"; tap "Does not like"; typ "karela"; hide; shot 142-diet; up; up; tap "Save"; tap "Make a plan"; shot 143-make; tap "Fill the days"; see "Breakfast"; shot 144-plan; tap "Dinner"; tap "Another one"; shot 145-meal; back; tap "Add to Groceries"; tap "At home"; tap "Onions"; tap "Tomatoes"; tap "Potatoes"; up; up; shot 146-cook; back
tap "Food diary"; tap "Add the first one"; tap "What did you eat"; typ "Doodh patti"; tap "Hotel or"; typ "Quetta Cafe"; hide; tap "Tea"; tap "5 stars"; tap "Yes"; shot 147-taste; up; up; up; tap "Save"; see "Quetta Cafe"; shot 148-tastes; tap "Tea, karahi"; typ "tea"; hide; see "The best"; shot 149-best; back
dn; dn; dn; tap "Groceries"; shot 150-groc; tap "Vegetables"; see "Pyaz"; shot 151-veg; tap "Add Carrots"; tap "Staples"; see "Atta"; shot 152-staples; tap "Prices"; shot 153-prices; back
tap "Marketing"; tap "Calendar"; tap "Plan my posts"; tap "Name of the business"; typ "City Electronics"; tap "What you sell"; typ "LED, AC, Fridge"; hide; shot 154-plan; up; up; tap "Make the plan"; see "posts planned"; shot 155-cal; up; shot 156-cal2; back
up; tap "Medical"; tap "Men's care"; see "Look ready"; tap "Start with the usual"; see "Haircut"; shot 157-groom; tap "Done, Haircut"; up; shot 158-groom2; dn; dn; tap "Health"; see "Checkups"; shot 159-health; tap "Private"; see "Set a PIN first"; back; back; tap "App lock"; tap "Set a PIN"; for r in 1 2; do for d in 1 2 3 4; do tap "$d"; done; sleep 1; done; back; dn; dn; dn; tap "More"; up; tap "Medical"; tap "Men's care"; tap "Private"; see "Enter your PIN"; for d in 1 2 3 4; do tap "$d"; done; see "Private log"; tap "Add now"; see "Today"; back; back
tap "Home"; shot 160-home; tap "Choose the parts on Home"; tap "Family"; tap "Bills"; tap "Meal planner"; up; up; tap "Done"; shot 161-home8; tap "More"; up; up; up; tap "Backup and restore"; tap "Turn on daily"; sleep 3; shot 162-auto; tap "Save"; see "Last saved"; shot 163-on; adb logcat -d | grep -q "auto backup saved" && echo "Seen: auto backup" || { echo "Not on screen: auto backup"; BAD=$((BAD+1)); }
adb root >/dev/null; sleep 3; adb wait-for-device; ls -la /dev/null; adb shell ls -la /sdcard/Download/; adb shell settings put global auto_time 0; adb shell date "$(date -u -d tomorrow +%m%d)0700$(date -u -d tomorrow +%Y).00"; adb shell am force-stop $P; sleep 1; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 2; if grep -q PIN <(adb exec-out uiautomator dump /dev/tty 2>/dev/null); then for d in 1 2 3 4; do tap "$d"; done; fi; see "Your morning"; shot 164-morning
elif [ "$1" = c ]; then
tap "More"; up; tap "Waypoint"; see "Where do you go"; shot 40-ways0; tap "Start with Rehmanabad"; see "5 ways"; shot 41-ways; tap "Rehmanabad to 26 Number"; see "Red and Orange Metro"; shot 42-pair; tap "Red and Orange Metro"; see "Faiz Ahmed Faiz"; shot 43-way; tap "Start this journey"; see "On the way to"; shot 44-going; tap "I have arrived"; see "Start this journey"; up; up; tap "Add something along the way"; tap "Name, or what"; typ "Chai Dhaba"; back; tap "4 stars"; tap "Save"; see "Chai Dhaba"; shot 45-pin; back
tap "By IJP Road"; tap "Choose the ride"; tap "Wagon"; tap "Minutes"; typ "15"; tap "Fare Rs"; typ "60"; back; shot 46-leg; tap "Save"; see "15 min"; back; up; tap "Add the way back"; see "To Rehmanabad"; shot 47-back; back; back; up; tap "Today's stops"; tap "Add a stop"; tap "Place, such as"; typ "G-9 Markaz"; tap "What to do there"; typ "Cheque jama karna"; back; tap "Save"; see "Cheque jama"; tap "Add a stop"; tap "Place, such as"; typ "Blue Area"; back; tap "Save"; see "Find a shorter order"; tap "Move Blue Area up"; shot 48-stops; tap "Find a shorter order"; sleep 4; shot 48b-order; back; up; shot 49-hubs; tap "Faizabad"; see "Find near"; shot 50-hub; back; back
tap "Markaz"; see "Jinnah Super"; shot 51-markaz; tap "F-7 Markaz"; see "Clothes"; shot 52-area0; tap "Clothes"; see "Junaid Jamshed"; shot 52-area; tap "Junaid Jamshed"; see "Your rating"; tap "5 stars"; tap "What is good here"; typ "Kurta acha hai"; back; shot 53-shop; tap "Save"; see "5.0 stars by you"; tap "Add a shop"; tap "Shop name"; typ "Ali Tailor"; back; tap "3 stars"; tap "Save"; see "Ali Tailor"; back; see "Your best"; shot 54-best; tap "Islamabad"; see "Karachi"; shot 55-cities; tap "Rawalpindi"; see "Commercial"; shot 55-pindi; back
up; tap "Wardrobe"; see "Hang up your first"; shot 56-wardrobe0; add() { tap "Add clothes"; tap "Name, such as"; typ "$1"; back; tap "$2"; up; tap "Save"; sleep 1; }; add "Sky one" "T-shirt"; add "Night one" "Trousers"; add "White one" "Shalwar"; see "An idea for"; shot 57-idea; tap "Another"; tap "Wear this"; see "You wear today"; shot 58-worn; tap "Clothes"; shot 59-clothes; tap "Outfits"; tap "New outfit"; tap "Name, such as"; typ "Interview"; back; tap "Sky one"; tap "Night one"; shot 60-outfit; up; tap "Save"; see "Wear today"; shot 61-outfits; back
elif [ "$1" = d ]; then
tap "More"
up; tap "Medical"; see "Who is it for"; tap "Add a person"; tap "B+"; tap "Allergies"; typ "Dust"; back; shot 62-person; up; tap "Save"; see "Emergency card"; tap "Add a medicine"; tap "Name of the medicine"; typ "Vitamin D"; back; tap "9:00 AM"; tap "9:00 PM"; up; tap "How many you have"; typ "8"; back; shot 63-med; up; tap "Save"; see "Vitamin D"; tap "Taken, Vitamin D"; see "enough for"; shot 64-medical; up; tap "Blood pressure"; tap "Upper"; typ "120"; tap "Lower"; typ "80"; back; tap "Save the reading"; see "120/80"; shot 65-reading; up; tap "Add a visit"; tap "What for"; typ "Fever"; tap "Doctor or lab"; typ "Dr Ahmed"; back; shot 66-visit; up; tap "Save"; up; see "Dr Ahmed"; shot 67-visits
adb shell input swipe 360 500 360 1400; adb shell input swipe 360 500 360 1400; tap "Medical options"; tap "Send a summary"; sleep 3; shot 68-share; back; back
# a medicine rings at 9 in the morning, and can be ticked from the notification
adb shell input keyevent HOME; adb root >/dev/null; sleep 3; adb wait-for-device; adb pull "/data/data/$P/cache/share/" shots/share >/dev/null 2>&1; adb shell settings put global auto_time 0; adb shell date "$(date -u -d tomorrow +%m%d)0859$(date -u -d tomorrow +%Y).45"; sleep 35; adb shell cmd statusbar expand-notifications; sleep 2; shot 69-ring; adb shell dumpsys notification --noredact | grep -q "android.title=String (Vitamin D)" && echo "Seen: medicine" || { echo "Not on screen: medicine"; BAD=$((BAD+1)); }
adb shell input tap 185 648; sleep 2; adb shell cmd statusbar collapse; adb shell am start -W -n $P/.MainActivity >/dev/null; tap "More"; tap "Medical"; see "Not taken, Vitamin D 9:00 AM"; shot 70-after
adb shell am force-stop $P; sleep 1; adb shell am start -W -n $P/.MainActivity >/dev/null; tap "More"; up; see "Medical"; shot 71-restart
else
tap "More"
# books: one through the file picker, one opened from outside
python3 .github/books.py; adb push /tmp/morning.epub /sdcard/Download/ >/dev/null; adb push /tmp/plan.pdf /data/local/tmp/plan.pdf >/dev/null; adb shell chmod 644 /data/local/tmp/plan.pdf; adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/morning.epub >/dev/null
tap "Library"; see "Add your first book"; shot 24k-library; tap "Add a book"; sleep 3; shot 24l-picker; tap "morning.epub"; sleep 2; see "The Morning Walk"; tap "The Morning Walk"; see "Chapter One"; shot 24m-book; tap "Text and paper"; tap "Sepia"; tap "Larger"; tap "Larger"; shot 24n-look; back; shot 24o-sepia
tap "Read aloud"; sleep 2; shot 24p-aloud; dump; grep -q "Stop reading aloud" shots/ui.xml && tap "Stop reading aloud"; tap "Bookmark this page"; adb shell input swipe 300 760 300 760 900; sleep 1; see "Keep in Notes"; shot 24q-line; tap "Highlight"; adb shell input swipe 300 760 300 760 900; tap "Keep in Notes"; up; up; tap "Contents and marks"; see "Chapter Two"; shot 24r-contents; tap "Chapter Two"; see "صبح"; shot 24s-urdu; tap "Search in the book"; tap "Word or line"; typ "river"; back; see "river"; shot 24t-find; back; back; see "Go on reading"; shot 24u-shelf
adb shell am start -W -n $P/.MainActivity -a android.intent.action.VIEW -d file:///data/local/tmp/plan.pdf -t application/pdf >/dev/null; sleep 3; see "Page 1"; shot 24v-pdf; adb shell input tap 360 800; sleep .05; adb shell input tap 360 800; sleep 2; shot 24w-zoom; tap "Text and paper"; tap "Night"; back; up; shot 24x-night; back; see "Go on reading"; shot 24y-shelf2; back; see "Habits"
# life
tap "Life"; see "For today"; shot 24a1-life; tap "For today"; tap "Keep this line"; see "Kept"; shot 24a2-lines; back; tap "Last time"; tap "Add the first one"; tap "Went to Islamabad"; shot 24a3-new; tap "Start counting"; see "Just now"; tap "Went to Islamabad"; see "Usually\|All times"; shot 24a4-since; back; back
tap "Dates"; tap "Add a date"; tap "Whose birthday?"; typ "Ammi"; back; shot 24a5-date; up; tap "Save"; see "Tomorrow"; shot 24a6-dates; back; tap "Memories"; see "Bring back your photos"; shot 24a7-memories; back
tap "Trips"; tap "Plan a trip"; tap "Place, such as"; typ "Hunza"; back; tap "Create the trip"; see "Day 1"; tap "Add to day 1"; tap "Place or plan"; typ "Attabad Lake"; back; tap "Save"; see "Attabad Lake"; shot 24a8-trip; tap "Packing"; see "ID card"; shot 24a9-packing; tap "Money"; shot 24b1-money; back; shot 24b2-trips; back
up; tap "Calories"; tap "Add to Lunch"; tap "Chicken biryani"; tap "Roti"; back; see "620"; shot 24b3-food; back; back; up; tap "Private"; see "Set a PIN first"; shot 24b4-private; back; dn; dn; see "Studio"
# the studio: sound, camera, screen, and the PDF with links
for x in RECORD_AUDIO CAMERA; do adb shell pm grant $P android.permission.$x; done
tap "Studio"; see "Interview practice"; shot 24A-studio; tap "Audio"; tap "Write a script"; tap "Start from an example"; shot 24B-script; tap "Save the script"; see "Script speed"; tap "Start recording"; sleep 5; shot 24C-audio; tap "Stop recording"; see "Pause\|Play"; shot 24D-rec; tap "Play"; sleep 1; up
tap "Paste the link"; tap "https://"; typ "https://drive.google.com/file/d/test/view"; back; tap "Save"; sleep 1; tap "Make the PDF"; see "Your details"; shot 24E-details; tap "Phone"; typ "0300-0000000"; tap "Email"; typ "test@example.com"; back; tap "Save"; sleep 3; shot 24F-share; adb root >/dev/null; sleep 3; adb wait-for-device; F=$(adb shell ls /data/data/$P/cache/share/ | tr -d '\r' | grep -i intro.*pdf); adb pull "/data/data/$P/cache/share/$F" shots/intro.pdf || BAD=$((BAD+1)); back; back
see "Recordings"; tap "Video"; sleep 3; tap "Start recording"; sleep 5; shot 24G-video; tap "Stop recording"; see "Script"; shot 24H-videorec; tap "Play"; sleep 2; shot 24I-play; back
tap "Screen"; sleep 1; tap "Start recording"; sleep 2; shot 24J-ask; dump; if grep -q "A single app" shots/ui.xml; then tap "A single app"; sleep 1; tap "Entire screen"; sleep 1; fi; dump; if grep -q 'text="Start now"' shots/ui.xml; then tap "Start now"; else tap "Start"; fi; sleep 5; adb shell dumpsys notification --noredact | grep -q "Recording the screen" && echo "Seen: recording notification" || { echo "Not on screen: recording notification"; BAD=$((BAD+1)); }
back; see "Recording the screen"; shot 24K-live; tap "Stop"; sleep 2; shot 24L-recs; tap "Interview practice"; see "Tell me about yourself"; shot 24M-interview; tap "Tell me about yourself"; shot 24N-question; back; back; back; see "Habits"
up; tap "App lock"; tap "Set a PIN"; for d in 2 5 8 0 2 5 8 0; do tap "$d"; done; see "Change PIN"; back; tap "Private"; for d in 2 5 8 0; do tap "$d"; done; see "Period"; tap "Add something"; tap "Time together"; tap "Start counting"; see "Just now"; tap "Private" ; tap "It started"; tap "Set"; see "Next around"; up; tap "Last period"; tap "Set"; see "0 weeks"; back; see "App lock"; adb shell input keyevent HOME; adb logcat -d | grep -i "time together" && { echo "Errors found: a private title in the log"; BAD=$((BAD+1)); }
fi
adb logcat -d > shots/logcat.txt
if grep -E "FATAL EXCEPTION|ANR in $P|E Priora" shots/logcat.txt; then echo "Errors found"; exit 1; fi
if [ $BAD -gt 0 ]; then echo "Errors found: $BAD steps failed"; exit 1; fi
echo "Phone test passed"
