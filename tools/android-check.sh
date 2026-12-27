#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
image="system-images;android-30;default;x86_64"
sdkmanager --install 'emulator' "$image" >/dev/null
echo no | avdmanager create avd -n tiho -k "$image" --device pixel_4
sudo chmod 666 /dev/kvm
emulator -avd tiho -no-window -no-snapshot -no-boot-anim -no-audio -gpu swiftshader_indirect -camera-back none -camera-front none > "$RUNNER_TEMP/boot.log" 2>&1 &
pid=$!
trap 'kill "$pid" || true' EXIT
for t in {1..120}; do
    if ! kill -0 "$pid"; then tail -50 "$RUNNER_TEMP/boot.log"; exit 1; fi
    if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]]; then break; fi
    sleep 2
done
adb shell getprop ro.build.version.release
adb shell input keyevent 82
adb install -t dist/Tiho-Ryadom.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
timeout 130 adb shell am instrument -w ru.tihoryadom.test/ru.tihoryadom.Smoke | tee "$RUNNER_TEMP/result.txt"
if ! grep -q 'result=TIHO_OK' "$RUNNER_TEMP/result.txt"; then
    adb logcat -d -b crash | tail -100
    exit 1
fi
for name in home dog garden; do
    adb pull "/sdcard/Android/data/ru.tihoryadom/files/$name.png" dist/
done
