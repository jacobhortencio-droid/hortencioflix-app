#!/usr/bin/env bash
set -euo pipefail

if [[ ! -c /dev/kvm ]]; then
  echo 'O executor precisa de /dev/kvm para o emulador de migração.' >&2
  exit 1
fi
sudo chown "$(id -u)" /dev/kvm

export ANDROID_USER_HOME="$RUNNER_TEMP/hf-migration-android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
export ADB_VENDOR_KEYS="$ANDROID_USER_HOME/adbkey"
mkdir -p "$ANDROID_AVD_HOME" migration
avd_path="$ANDROID_AVD_HOME/migration.avd"
printf 'no\n' | avdmanager create avd --force --name migration \
  --package 'system-images;android-34;google_apis;x86_64' --device pixel_5 --path "$avd_path"
test -s "$avd_path/config.ini"
if [[ ! -f "$ANDROID_AVD_HOME/migration.ini" ]]; then
  printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-34\n' "$avd_path" > "$ANDROID_AVD_HOME/migration.ini"
fi
adb keygen "$ADB_VENDOR_KEYS"
adb start-server

"$ANDROID_HOME/emulator/emulator" -avd migration -port 5554 -no-window -no-audio \
  -no-boot-anim -no-snapshot -no-metrics -gpu swiftshader_indirect > migration/emulator.txt 2>&1 &
emulator_pid=$!
trap 'kill "$emulator_pid" 2>/dev/null || true' EXIT
boot=''
for attempt in {1..90}; do
  kill -0 "$emulator_pid"
  if boot=$(timeout 5 adb -s emulator-5554 shell getprop sys.boot_completed 2>/dev/null) && [[ "${boot//$'\r'/}" == 1 ]]; then
    break
  fi
  sleep 3
done
[[ "${boot//$'\r'/}" == 1 ]]
adb -s emulator-5554 shell wm dismiss-keyguard
"$@"
