P=com.tayyab.priora; mkdir -p shots; cp new.apk shots/Taynum.apk; adb root; sleep 4; adb wait-for-device; adb shell wm size 720x1600; adb shell wm density 320; adb install -r old.apk; adb shell pm grant $P android.permission.READ_CALENDAR; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 10; F=/data/data/$P/files; OWN=$(adb shell stat -c %u:%g $F | tr -d '\r'); BAD=0
C="content://com.android.calendar"; Q="caller_is_syncadapter=true\&account_name=me\&account_type=LOCAL"; N=$(adb shell date +%s | tr -d '\r'); H=$((N/3600*3600))000; DAY=$((N/86400*86400))000
for k in 1 2; do adb shell content insert --uri "$C/calendars?$Q" --bind _id:i:$((900+k)) --bind account_name:s:me --bind account_type:s:LOCAL --bind name:s:C$k --bind calendar_displayName:s:C$k --bind calendar_color:i:-14575885 --bind calendar_access_level:i:700 --bind ownerAccount:s:me --bind visible:i:1 --bind sync_events:i:1
adb shell "content insert --uri $C/events --bind calendar_id:i:$((900+k)) --bind title:s:'13. Twin event (Din 4/365)' --bind dtstart:l:$H --bind dtend:l:$((H+900000)) --bind eventTimezone:s:UTC"; for d in 0 1 2 3; do adb shell "content insert --uri $C/events --bind calendar_id:i:$((900+k)) --bind title:s:'Same event' --bind dtstart:l:$((H+d*86400000)) --bind dtend:l:$((H+d*86400000+1800000)) --bind eventTimezone:s:UTC"; done; adb shell "content insert --uri $C/events --bind calendar_id:i:$((900+k)) --bind title:s:'Whole day' --bind dtstart:l:$DAY --bind duration:s:P1D --bind rrule:s:'FREQ=YEARLY' --bind allDay:i:1 --bind eventTimezone:s:UTC"; adb shell "content insert --uri $C/events --bind calendar_id:i:$((900+k)) --bind dtstart:l:$H --bind dtend:l:$H --bind eventTimezone:s:UTC"; done
put() { adb shell am force-stop $P; python3 data.py $1 $(adb shell date +%s | tr -d '\r'); adb push priora.json $F/priora.json >/dev/null; adb shell "chown $OWN $F/priora.json; restorecon $F/priora.json; rm -f $F/priora.json.bak"; }
look() { adb exec-out screencap -p > shots/$1.png; if adb logcat -d | grep -A40 "FATAL EXCEPTION" > shots/$1.txt; [ -s shots/$1.txt ]; then echo "CRASH in $1"; cut -c1-260 shots/$1.txt; BAD=1; adb logcat -c; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 6; else echo "FINE $1 pid $(adb shell pidof $P | tr -d '\r')"; fi; }
t() { adb shell input tap $1 $2; sleep ${3:-3}; }
adb logcat -c; put ticked; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 10; look old-app
adb install -r new.apk; adb logcat -c; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 10; look upgraded
for r in more; do case $r in home) x=72;; calendar) x=216;; projects) x=360;; focus) x=504;; more) x=648;; esac; t $x 1420 4; look tab-$r; for u in 1 2 3 4; do adb shell input swipe 360 1050 360 450 250; sleep 1; done; look low-$r; done
adb shell appops set $P android:get_usage_stats allow; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null
put new; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 8; look n-start
go() { adb shell am start -n $P/.MainActivity --es go $1 >/dev/null 2>&1; sleep 4; look n-$1; adb shell input swipe 360 1150 360 350 300; sleep 2; look n-$1-2; adb shell input swipe 360 1150 360 350 300; sleep 2; look n-$1-3; }
tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; XY=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -F "\"$1\"" | head -1 | grep -o 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && t $XY 4 || echo "CRASH no $1"; }
f() { adb shell am start -n $P/.MainActivity --es go $1 >/dev/null 2>&1; sleep 4; }
look n-home; f more; look m-1; adb shell input swipe 360 1150 360 450 300; sleep 2; look m-2; adb shell input swipe 360 1150 360 350 300; sleep 2; look m-3
for g in aims coach playlist ask house house:Properties house:Clients house:Deals house:Areas listing:l1 client:cl1 meds medical food cleaning private family market frames; do go $g; done
GG=1; FR() { adb shell am force-stop $P; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 7; }
f ask; tap "Dawai kab leni hai"; look a-ask1; FR; f ask; tap "Customer kehta hai mehnga hai"; look a-ask2; FR; f ask; tap "What do you want to know?"; adb shell input text Bilal%sbudget; sleep 4; look a-ask3; FR
f coach; tap "What do you want to achieve?"; f coach; tap "Get married"; look a-plan; tap "Begin"; look a-goal; tap "It is hard"; look a-hard; adb shell input keyevent 4; sleep 1; tap "Done"; look a-next; FR; look a-myday; f aims; look a-aims; FR; f playlist; tap "90s songs"; look a-album; tap "Favourite"; adb shell input keyevent 4; sleep 2; look a-lists; FR
f whole; look a-whole; tap "Habits, 0 written"; look a-area; tap "Fajr on time"; tap "Sleep by 11"; look a-area2; tap "Done, Fajr on time"; adb shell input keyevent 4; sleep 2; look a-whole2; tap "Send as PDF"; sleep 5; look a-wpdf; FR; adb pull /data/data/$P/cache/share shots/pdfs1
f saving; look a-save; adb shell input swipe 360 1150 360 350 300; sleep 2; look a-save2; tap "Begin"; look a-jar; FR
f grocery; look a-groc; tap "Dry fruit"; look a-dry; FR; f security; look a-sec; tap "Set a card PIN"; look a-pin; FR
f house; tap "Add a property"; look a-form; FR; f house; tap "Send to Bilal"; look a-send; FR; f listing:l1; tap "Send"; tap "Brochure as PDF"; sleep 4; look a-broch; FR; adb pull /data/data/$P/cache/share shots/pdfs
f meds; tap "Not taken, Vitamin D 9:00 AM"; look a-taken; FR
f more; tap "Business Hub"; look a-group; tap "Themes and wallpapers"; FR
f trips; tap "Hunza"; look a-trip; tap "Bookings"; look a-book; tap "Photos"; look a-photos; FR
f more; tap "Search everything"; look a-find; adb shell input text medication; sleep 3; look a-found
[ $BAD = 0 ] && echo "ALL FINE"; exit $BAD
