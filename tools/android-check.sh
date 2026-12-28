#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$HOME/.android/avd"
export ANDROID_EMULATOR_HOME="$HOME/.android"
mkdir -p "$ANDROID_AVD_HOME"
image="system-images;android-30;default;x86_64"
sdkmanager --install 'emulator' "$image" >/dev/null
echo no | avdmanager create avd -n tiho -k "$image" --device pixel_4 -p "$ANDROID_AVD_HOME/tiho.avd"
if [[ ! -e "$ANDROID_AVD_HOME/tiho.ini" ]]; then
    test -f "$ANDROID_AVD_HOME/tiho.avd/config.ini"
    printf 'avd.ini.encoding=UTF-8\npath=%s/tiho.avd\ntarget=android-30\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/tiho.ini"
fi
cat "$ANDROID_AVD_HOME/tiho.ini"
emulator -list-avds
sudo setfacl -m "u:$(id -un):rw" /dev/kvm || sudo chown "$(id -un)" /dev/kvm
emulator -avd tiho -no-window -no-snapshot -no-boot-anim -no-audio -gpu swiftshader -camera-back none -camera-front none > "$RUNNER_TEMP/boot.log" 2>&1 &
pid=$!
trap 'kill "$pid" || true' EXIT
for t in {1..120}; do
    if ! kill -0 "$pid"; then tail -50 "$RUNNER_TEMP/boot.log"; exit 1; fi
    if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]]; then break; fi
    sleep 2
done
adb shell getprop ro.build.version.release
adb shell svc power stayon true
adb shell settings put system screen_off_timeout 1800000
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell input keyevent 82
adb install -t dist/Ryadom.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
status=0
timeout 480 adb shell am instrument -w -r ru.tihoryadom.preview9.test/ru.tihoryadom.Smoke > "$RUNNER_TEMP/result.txt" || status=$?
grep -v 'INSTRUMENTATION_STATUS: frame_' "$RUNNER_TEMP/result.txt" | tail -40
if ((status != 0)) || ! grep -q 'result=TIHO_OK' "$RUNNER_TEMP/result.txt"; then
    adb logcat -d -s RyadomTest:I | tail -20
    adb logcat -d -b crash | tail -100
    adb shell dumpsys power | grep -E 'mWakefulness=|Display Power:' || true
    adb shell dumpsys window | grep -E 'mCurrentFocus=|mFocusedApp=' || true
    exit 1
fi
# Preview the exact short PCM buffer used for correct selections.
python3 - "$RUNNER_TEMP/result.txt" <<'PY'
import base64,struct,sys,wave,cmath,math
prefix=b'INSTRUMENTATION_STATUS: frame_chime='
with open(sys.argv[1],'rb') as stream:
    pcm=base64.b64decode(b''.join(line[len(prefix):].strip() for line in stream if line.startswith(prefix)),validate=True)
rate=24000
assert len(pcm)==43200
samples=struct.unpack('<21600h',pcm)
peak=lambda seq:max(map(abs,seq))
assert samples[0]==samples[-1]==0 and 1800<peak(samples)<4900
assert peak(samples[:240])<650 and peak(samples[-1200:])<45
for start,hz in [(0,329.63),(3720,493.88),(7440,440)]:
    tail=samples[start+1440:start+3840]
    energy=abs(sum(v*cmath.exp(-2j*math.pi*hz*k/rate) for k,v in enumerate(tail)))/len(tail)
    assert energy>120, (hz,energy)
print("Chime: %.2fs, peak %.1f dBFS" % (len(samples)/rate,20*math.log10(peak(samples)/32768)))
with wave.open('dist/chime.wav','wb') as out:
    out.setparams((1,2,rate,0,'NONE','not compressed'))
    out.writeframes(pcm)
PY
python3 -m pip install -q pillow==11.3.0
# Rendered by the app's own motion code on a clean emulator.
python3 - "$RUNNER_TEMP/result.txt" <<'PY'
import base64, io, re, sys
from PIL import Image, ImageChops
parts = {}
with open(sys.argv[1],"rb") as stream:
    for line in stream:
        m = re.match(rb'INSTRUMENTATION_STATUS: frame_(motion|movement|muscles|daisy)([0-9]+)=(.*)',line)
        if m:
            parts.setdefault((m[1],int(m[2])),bytearray()).extend(m[3].strip())
for prefix,name,duration in [
        (b'motion','together',150), (b'movement','movement',120),
        (b'muscles','muscles',150), (b'daisy','daisy',150)]:
    missing = [i for i in range(40) if (prefix,i) not in parts]
    assert not missing, (name, "Missing frames", missing)
    frames = [Image.open(io.BytesIO(base64.b64decode(parts.pop((prefix,i)),validate=True))).convert("RGB") for i in range(40)]
    assert ImageChops.difference(frames[0], frames[10]).getbbox(), (name, 'No movement between frames 0 and 10')
    frames[0].save('dist/'+name+'.gif',save_all=True,append_images=frames[1:],duration=duration,loop=0,disposal=2)
    if prefix==b'motion':
        frames[20].save('dist/still.png')
    del frames
PY
for name in still poses expressions anger angernote corner blanket sip scent teatime contact feelings fear questions ground objects squat jump companions switch home menu choices ember daisy snail dog care garden game squares yellow pink green white bows stars flowers butterflies colordone sisters sea peach park piano zoom digits praise five outcomes calendar daymean reminders checkin pause clarity wallpaper preview branch movesdone breathingdone fearsad fearsos feelingstep feelinghelp needsstart warmth roundwin musclescreen cool sound feet touch; do
    if [ "$name" != still ]; then
        sed -n "s/^INSTRUMENTATION_STATUS: frame_$name=//p" "$RUNNER_TEMP/result.txt" | tr -d '\r\n' | base64 -d > "dist/$name.png"
    fi
    test -s "dist/$name.png"
    # Only the clean test installation with synthetic example data.
    python3 - "$name" <<'PY'
import sys, base64, io
from PIL import Image
img = Image.open("dist/" + sys.argv[1] + ".png").convert('RGB')
img.thumbnail((900,700) if sys.argv[1] in ("expressions","poses") else (414,898) if sys.argv[1] in ('still','home','squares','stars','ground','game','blanket','contact','squat','jump','teatime','feelings','calendar','daymean','reminders','checkin',
        'movesdone','breathingdone','feelinghelp','needsstart','warmth','roundwin','musclescreen','cool','touch',
        'objects','bows','five','menu','scent','sound','sip','care','garden','anger','angernote','expressions','fearsad','feet') else (198,431))
out = io.BytesIO()
img.save(out, format="JPEG", quality=72 if img.width>200 else 46)
print("PREVIEW_" + sys.argv[1] + "=" + base64.b64encode(out.getvalue()).decode())
PY
done
