#!/usr/bin/env bash
# Run by app-connect-test.yml inside the emulator job. Exit 0 only if the app brings a VPN tunnel up.
# Flow under test: tap Connect -> "watch an ad to connect" notice (starts by itself after 3 s)
# -> rewarded ad -> once it is earned the app connects. The VPN state is read from the system.
set -u
mkdir -p out
PKG=com.auravpn.app
shot() { adb exec-out screencap -p > "out/$1.png"; }
# Taps the centre of the first on-screen element whose text is exactly $1; returns 1 if there is none.
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 1
  b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -o 'bounds="[^"]*"' | grep -oE '[0-9]+' | tr '\n' ' ')
  [ -z "$b" ] && return 1
  set -- $b
  adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); echo "tapped [$*]"
}
# The emulator's own apps sometimes show "isn't responding" on a busy runner: answer "Wait".
clear_system_dialogs() { tap_text "Wait" && sleep 2; true; }

adb install -r -t app/build/outputs/apk/debug/app-debug.apk
# Grant the VPN permission up front, as the user's "OK" on Android's VPN dialog would.
adb shell cmd appops set $PKG ACTIVATE_VPN allow
adb shell am start -W -n $PKG/.MainActivity
sleep 30                       # server list from the GitHub copy, ads load
clear_system_dialogs
shot 1-home
adb shell input tap 540 975    # the power button (pixel_6, 1080x2400)
up=0
for i in $(seq 1 40); do       # up to 4 minutes: notice, the ad, then up to 6 servers x 20 s
  sleep 6
  clear_system_dialogs
  [ "$i" = 1 ] && shot 2-notice
  [ "$i" = 3 ] && shot 3-ad
  if adb shell dumpsys connectivity | grep -q "VPN CONNECTED"; then up=1; break; fi
done
sleep 3
shot 4-while-connected
adb shell input keyevent BACK   # leave the ad if it is still on screen
sleep 4
clear_system_dialogs
shot 5-result
adb shell dumpsys connectivity | grep -oE "VPN (CONNECTED|CONNECTING|DISCONNECTED)[^,]*" | head -3 > out/vpn-state.txt
adb logcat -d | grep -iE "openvpn|AuraServers|Initialization Sequence|AUTH_FAILED|TLS Error|md too weak|Ads  " | tail -300 > out/log.txt
if [ $up = 1 ]; then
  echo "VPN tunnel is up"
  adb shell "ip addr show tun0 | grep inet" | tee -a out/vpn-state.txt
  exit 0
fi
echo "VPN tunnel did not come up"; tail -40 out/log.txt
exit 1
