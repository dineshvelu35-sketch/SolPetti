#!/usr/bin/env bash
# Installs the minified, sideload-signed release APK, cold-starts it and fails if the process
# dies or logs a FATAL EXCEPTION. Prints what is on screen for diagnosis.
set -uo pipefail
APK=$(ls release-apk/*.apk | head -1)
adb install -r "$APK" || exit 1
adb logcat -c
adb shell am start -W -n com.solpetti.app/.MainActivity
sleep 45   # first launch decompresses the bundled dictionary
adb logcat -d > release-logcat.txt || true
PID=$(adb shell pidof com.solpetti.app | tr -d '\r')
echo "release pid=$PID"
adb shell dumpsys window | grep -E "mCurrentFocus|mFocusedApp" || true
adb shell uiautomator dump /sdcard/r.xml >/dev/null 2>&1 && adb shell cat /sdcard/r.xml | sed 's/></>\n</g' | grep -oE '(text|content-desc)="[^"]+"' | head -40 || echo "uiautomator dump failed (UI never idle?)"
grep -E "FATAL|AndroidRuntime: |DictionaryDb|solpetti" release-logcat.txt | tail -40
if grep -qE "FATAL EXCEPTION|Failed to prepare dictionary|Dictionary DB open failed" release-logcat.txt; then echo "release check failed"; exit 1; fi
[ -n "$PID" ] || { echo "release app process not running"; exit 1; }
echo "RELEASE_LAUNCH_OK"
