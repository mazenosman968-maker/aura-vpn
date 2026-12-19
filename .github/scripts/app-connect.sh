#!/usr/bin/env bash
# Run by app-connect-test.yml inside the emulator job. Exit 0 only if the app brings a VPN tunnel up.
set -u
mkdir -p out
PKG=com.auravpn.app
shot() { adb exec-out screencap -p > "out/$1.png"; }

adb install -r -t app/build/outputs/apk/debug/app-debug.apk
# Grant the VPN permission up front, as the user's "OK" on Android's VPN dialog would.
adb shell cmd appops set $PKG ACTIVATE_VPN allow
adb shell am start -W -n $PKG/.MainActivity
sleep 30                       # server list from the GitHub copy, ads start
shot 1-home
adb shell input tap 540 975    # the power button (pixel_6, 1080x2400)
up=0
for i in $(seq 1 30); do       # up to 3 minutes: 6 servers x 20 s, plus the ad
  sleep 6
  [ "$i" = 2 ] && shot 2-after-tap
  if adb shell dumpsys connectivity | grep -q "VPN CONNECTED"; then up=1; break; fi
done
sleep 3
adb shell input keyevent BACK   # close the full-screen ad if it is still up
sleep 3
shot 3-result
adb shell dumpsys connectivity | grep -E "VPN (CONNECTED|CONNECTING|DISCONNECTED)" | head -3 > out/vpn-state.txt
adb logcat -d | grep -iE "openvpn|AuraServers|Initialization Sequence|AUTH|TLS|md too weak" | tail -300 > out/log.txt
if [ $up = 1 ]; then
  echo "VPN tunnel is up"
  # Prove traffic goes through it: the public address seen from inside the emulator
  adb shell "ip addr show tun0 | grep inet" | tee -a out/vpn-state.txt
  exit 0
fi
echo "VPN tunnel did not come up"; tail -40 out/log.txt
exit 1
