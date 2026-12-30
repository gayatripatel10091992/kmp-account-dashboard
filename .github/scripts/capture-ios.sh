#!/usr/bin/env bash
# Runs the real app on an iPhone simulator, against the real JSON over HTTPS, and saves one screenshot per README scene.
set -euo pipefail

python3 -c "import PIL" 2>/dev/null || python3 -m pip install --quiet --break-system-packages pillow

APP_ID="com.gayatripatel.accountdashboard"
APP="$1"
OUT="docs/screenshots/ios"
mkdir -p "$OUT" debug

# Newest iPhone Pro simulator on this Xcode.
DEVICE=$(xcrun simctl list devices available -j | python3 -c '
import json, sys, re
best = None
for runtime, items in json.load(sys.stdin)["devices"].items():
    if "iOS" not in runtime:
        continue
    version = tuple(int(x) for x in re.findall(r"\d+", runtime.split("iOS")[-1]))
    for d in items:
        if re.fullmatch(r"iPhone \d+ Pro", d["name"]):
            key = (version, d["name"])
            if best is None or key > best[0]:
                best = (key, d["udid"], d["name"] + " / " + runtime)
print(best[1]); print("Simulator: " + best[2], file=sys.stderr)
')
xcrun simctl boot "$DEVICE" || true
xcrun simctl bootstatus "$DEVICE" -b
xcrun simctl status_bar "$DEVICE" override --time "9:41" --batteryState charged --batteryLevel 100 --wifiBars 3 --cellularBars 4
xcrun simctl install "$DEVICE" "$APP"
xcrun simctl privacy "$DEVICE" grant location "$APP_ID"
xcrun simctl location "$DEVICE" set 37.7749,-122.4194
xcrun simctl launch "$DEVICE" "$APP_ID"
sleep 25   # first launch on a fresh simulator is slow; it also saves the copy the offline scene shows
xcrun simctl terminate "$DEVICE" "$APP_ID" || true

for scene in $(cat .github/scripts/scenes.txt); do
  case "$scene" in *dark*) xcrun simctl ui "$DEVICE" appearance dark ;; *) xcrun simctl ui "$DEVICE" appearance light ;; esac
  args=(-scene "$scene")
  # A simulator shares the Mac's network, so "offline" is an address that cannot be resolved.
  case "$scene" in *offline*) args+=(-baseUrl "https://offline.invalid") ;; esac
  xcrun simctl terminate "$DEVICE" "$APP_ID" 2>/dev/null || true
  sleep 1
  out=$(xcrun simctl launch "$DEVICE" "$APP_ID" "${args[@]}")
  pid=${out##*: }
  sleep 8   # let the request finish before checking that the screen has settled
  if ! python3 .github/scripts/settle.py "$DEVICE" "$OUT/$scene.png" || ! ps -p "$pid" >/dev/null 2>&1; then
    echo "::error::The app ($out) did not settle on $scene"
    ls -t ~/Library/Logs/DiagnosticReports/*iosApp* 2>/dev/null | head -n 1 | xargs -I{} head -c 6000 {} || true
    xcrun simctl io "$DEVICE" screenshot debug/ios-failure.png >/dev/null || true
    exit 1
  fi
  echo "Saved $OUT/$scene.png"
done
