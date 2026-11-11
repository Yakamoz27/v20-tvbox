#!/usr/bin/env bash
set -euo pipefail

PKG="com.v20.tvbox"
APK="${1:-app-debug.apk}"

echo "=== V20 TvBox provisioning ==="

if ! adb get-state >/dev/null 2>&1; then
  echo "[!] 没有检测到设备：请开启 USB 调试并在手机上确认授权" >&2
  exit 1
fi

echo "[1/7] 安装 ${APK}"
adb install -r "${APK}"

echo "[2/7] 授予 WRITE_SECURE_SETTINGS"
adb shell pm grant "${PKG}" android.permission.WRITE_SECURE_SETTINGS

echo "[3/7] 设为默认桌面"
adb shell cmd package set-home-activity "${PKG}/.MainActivity"

echo "[4/7] 锁定 1920x1080 / 320dpi"
adb shell wm size 1920x1080
adb shell wm density 320

echo "[5/7] 屏幕常亮"
adb shell settings put system screen_off_timeout 2147483647

echo "[6/7] 屏蔽锁屏、关闭动画"
adb shell settings put secure lockscreen_disabled 1
adb shell settings put global animator_duration_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global window_animation_scale 0

echo "[7/7] 启动电视桌面"
adb shell am start -n "${PKG}/.MainActivity"

echo
echo "完成。插上 USB-C 转 HDMI，用遥控器按 Home 即可。"
echo "还原：scripts/tvbox-restore.sh"
