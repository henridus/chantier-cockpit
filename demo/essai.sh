#!/bin/bash
# End-to-end test: installs the app in a running emulator, taps through it, and checks what reached the demo server.
APP=io.github.henridus.chantier
mkdir -p captures; rm -f clics.jsonl; : > captures/checks.txt
python3 demo/serveur.py 8765 > captures/server.log 2>&1 &
SERVEUR=$!; trap 'kill $SERVEUR' EXIT

adb wait-for-device
for k in $(seq 1 30); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 5; done
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher   # the stock launcher often freezes on CI machines
sleep 20
adb install -r chantier.apk || exit 1
adb shell pm grant $APP android.permission.POST_NOTIFICATIONS
adb logcat -c

ecran() { adb shell uiautomator dump --compressed /sdcard/ui.xml > /dev/null 2>&1; adb pull /sdcard/ui.xml ui.xml > /dev/null 2>&1; }
calme() { for k in 1 2 3; do ecran; grep -q "isn't responding" ui.xml || return 0
  w=$(python3 demo/trouver.py ui.xml "Wait"); [ -n "$w" ] && adb shell input tap $w; sleep 3; done; }
cap() { sleep "${2:-2}"; calme; adb exec-out screencap -p > "captures/$1.png"; }
lancer() { adb shell am force-stop $APP; adb shell am start -n $APP/.MainActivity > /dev/null; sleep "${1:-8}"; }
note() { echo "$1  $2" | tee -a captures/checks.txt; }
# finds a text, scrolling down if needed; prints its position
chercher() { for k in 1 2 3 4 5 6 7 8; do ecran; p=$(python3 demo/trouver.py ui.xml "$1" $2); [ -n "$p" ] && { echo "$p"; return; }
  adb shell input swipe 540 1700 540 1100 400; sleep 1; done; }
voir() { [ -n "$(chercher "$1" partial)" ] && note OK "visible: $1" || note KO "visible: $1"; }
tap() { p=$(chercher "$1" $2); if [ -n "$p" ]; then adb shell input tap $p; sleep 2; else note KO "tap: $1"; fi; }
recu() { grep -q "$1" clics.jsonl 2>/dev/null && note OK "server received: $1" || note KO "server received: $1"; }

for k in 1 2 3 4; do lancer 10; ecran; grep -q "Serveur injoignable" ui.xml || break; done
cap 01-home
voir "à décider avant"; voir "Les modules"; cap 02-modules 1

lancer; tap "Prospection"; cap 03-prospection
tap "C'est fait"; recu '"cle": "ecrire:exemple-1", "fait": true'

lancer; tap "Décisions"; cap 04-decisions
tap "Oui, 10 CHF par jour"; recu '"sujet": "budget-terrassement", "choix": "opt1"'; cap 05-decision-made

lancer; tap "Publicité"; cap 06-ads
tap "Google Ads"; cap 07-ads-channel; adb shell input keyevent 4; sleep 2
tap "Google · demande 1"; cap 08-lead; tap "Oui, vrai chantier"; recu '"id": "google:1", "choix": "chantier"'

lancer; tap "Réglages"; voir "Serveur de démo"; cap 09-settings 1
lancer; tap "Clients"; voir "Page clients"; cap 10-page-in-app 1

adb shell cmd uimode night yes; lancer; cap 11-home-dark; tap "Décisions"; cap 12-decisions-dark; adb shell cmd uimode night no
adb shell wm size 1968x2184; adb shell wm density 320; lancer 10; cap 13-unfolded; adb shell wm size reset; adb shell wm density reset

adb logcat -d > logcat.txt
grep -A1 "FATAL EXCEPTION" logcat.txt | grep -q "Process: $APP" && note KO "no crash" || note OK "no crash"
cp clics.jsonl captures/ 2>/dev/null
! grep -q "^KO" captures/checks.txt
