#!/usr/bin/env bash
# Runs the real app on the emulator, against the real JSON over HTTPS, and saves one screenshot per README scene.
# Each scene waits for its expected text, so a loading, error or home screen is never committed.
set -euo pipefail

APP_ID="com.gayatripatel.accountdashboard"
APK="$1"
OUT="docs/screenshots/android"
mkdir -p "$OUT" debug

adb wait-for-device
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done
sleep 60   # a cold-booted emulator is slow for the first minute

adb install -r "$APK"
adb shell pm grant "$APP_ID" android.permission.ACCESS_FINE_LOCATION
adb shell pm grant "$APP_ID" android.permission.ACCESS_COARSE_LOCATION
adb shell settings put secure location_mode 3
adb shell settings put global hide_error_dialogs 1   # a slow launcher must not cover the app
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null

expected() {
  case "$1" in
    *activity*) echo "Green Basket Market" ;;
    *profile*) echo "37\.[0-9]*, -122\.[0-9]*" ;;
    *offline*) echo "Showing saved data" ;;
    *) echo "Total balance" ;;
  esac
}

for scene in $(cat .github/scripts/scenes.txt); do
  case "$scene" in *offline*) adb shell svc wifi disable; adb shell svc data disable; sleep 5 ;; esac
  found=""
  # Up to 3 launches: the first location fix on a fresh emulator can take longer than the app is willing to wait.
  for _ in 1 2 3; do
    adb shell am force-stop "$APP_ID"
    adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
    adb shell am start -W -n "$APP_ID/.MainActivity" --es scene "$scene" >/dev/null
    for _ in $(seq 1 15); do
      adb emu geo fix -122.4194 37.7749 >/dev/null 2>&1 || true
      sleep 2
      adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || continue
      if adb shell cat /sdcard/ui.xml | grep -qE "$(expected "$scene")"; then found=1; break 2; fi
    done
  done
  if [ -z "$found" ]; then
    echo "::error::$scene never showed: $(expected "$scene")"
    echo "--- text on screen"
    adb shell cat /sdcard/ui.xml | grep -oE 'text="[^"]+"' || true
    echo "--- location providers"
    adb shell dumpsys location | grep -iE "last location|gps provider|fused provider|enabled" | head -20 || true
    adb exec-out screencap -p > "debug/android-$scene.png"
    adb logcat -d -s AccountDashboard:D AndroidRuntime:E | tail -60 || true
    exit 1
  fi
  sleep 1
  adb exec-out screencap -p > "$OUT/$scene.png"
  echo "Saved $OUT/$scene.png"
done
