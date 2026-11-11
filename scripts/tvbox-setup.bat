@echo off
setlocal
set PKG=com.v20.tvbox
set APK=%~1
if "%APK%"=="" set APK=app-debug.apk

echo.
echo === V20 TvBox provisioning ===
echo.

adb get-state >nul 2>&1
if errorlevel 1 (
  echo [!] No device. Enable USB debugging and confirm the RSA prompt, then run "adb devices".
  exit /b 1
)

echo [1/7] Installing %APK%
adb install -r "%APK%"
if errorlevel 1 (
  echo [!] Install failed. If it says INSTALL_FAILED_UPDATE_INCOMPATIBLE, uninstall the old copy first.
  exit /b 1
)

echo [2/7] Granting WRITE_SECURE_SETTINGS
adb shell pm grant %PKG% android.permission.WRITE_SECURE_SETTINGS

echo [3/7] Setting as default Home
adb shell cmd package set-home-activity %PKG%/.MainActivity

echo [4/7] Forcing 1920x1080 @ 320dpi
adb shell wm size 1920x1080
adb shell wm density 320

echo [5/7] Screen always on
adb shell settings put system screen_off_timeout 2147483647

echo [6/7] Disabling lockscreen and animations
adb shell settings put secure lockscreen_disabled 1
adb shell settings put global animator_duration_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global window_animation_scale 0

echo [7/7] Launching TV home
adb shell am start -n %PKG%/.MainActivity

echo.
echo Done. Plug in USB-C to HDMI, then press Home on your remote.
echo To undo everything: scripts\tvbox-restore.bat
echo.
