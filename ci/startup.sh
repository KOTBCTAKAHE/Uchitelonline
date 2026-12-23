#!/usr/bin/env bash
set -euo pipefail
app=tm.uchitel.online
activity=$app/tm.uchitel.Journal
adb install previous.apk
adb logcat -c
adb shell am start -W -n "$activity" || true
sleep 3
adb logcat -b crash -d | grep -E 'ClassCastException|tm.uchitel.Journal' || true
adb uninstall "$app"
adb install smoke.apk
adb logcat -c
trap 'adb logcat -b crash -d' EXIT
adb shell am start -W -n "$activity"
sleep 4
python3 ci/tabs.py || { bash ci/peek.sh; exit 1; }
adb shell am force-stop "$app"
adb shell am start -W -n "$activity"
sleep 4
adb shell pidof "$app"
python3 ci/filled.py || { bash ci/peek.sh; exit 1; }
bash ci/peek.sh
