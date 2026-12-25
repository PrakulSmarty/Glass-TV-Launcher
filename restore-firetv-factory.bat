@echo off
:: ============================================================================
:: Fire TV Stick 4K Plus - Full Revert to Factory-Shipped Amazon State
:: Re-enables all disabled Amazon system packages, restores default animations,
:: resets Private DNS & privacy flags, removes Glass TV Launcher override,
:: and optionally uninstalls Glass TV Launcher.
::
:: Usage:
::   1. Connect ADB:  adb connect <FIRE_TV_IP>:5555
::   2. Run script:   restore-firetv-factory.bat
:: ============================================================================

echo.
echo =========================================================
echo   Fire TV Stick 4K Plus - Factory State Restore Script
echo =========================================================
echo.

adb devices
echo.
set /p confirm=Make sure your Fire TV is listed as "device" above. Continue? (y/n): 
if /i not "%confirm%"=="y" goto END

echo.
echo [1/5] Re-enabling all disabled Amazon system packages (38 total)...
for %%P in (
    com.amazon.bueller.music
    com.amazon.bueller.photos
    com.amazon.client.metrics.api
    com.amazon.d3
    com.amazon.device.telemetry.emitter
    com.amazon.firebat
    com.amazon.fireos.cirruscloud
    com.amazon.firetv.troubleshooting
    com.amazon.ftv.profilepicker
    com.amazon.ftv.screensaver
    com.amazon.gamehub
    com.amazon.hedwig
    com.amazon.hybridadidservice
    com.amazon.logan
    com.amazon.media.recommendations
    com.amazon.minitv.android.app
    com.amazon.perfc
    com.amazon.prism.android.service
    com.amazon.shoptv.client
    com.amazon.shoptv.firetv.client
    com.amazon.smarthomemapviewapp
    com.amazon.sneakpeek
    com.amazon.spiderpork
    com.amazon.ssm
    com.amazon.storm.lightning.tutorial
    com.amazon.tahoe
    com.amazon.tigris
    com.amazon.tmm.tutorial
    com.amazon.tv.acr
    com.amazon.tv.alexaalerts
    com.amazon.tv.alexanotifications
    com.amazon.tv.earlyaccess
    com.amazon.tv.forcedotaupdater.v2
    com.amazon.tv.ftvambient
    com.amazon.tv.ottssocompanionapp
    com.amazon.tv.releasenotes
    com.amazon.whasettings
    com.amazon.wirelessmetrics.service
) do (
    echo   Enabling %%P...
    adb shell pm enable %%P >nul 2>&1
)

echo.
echo [2/5] Restoring default animation speeds, DNS, and privacy flags...
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb shell settings put global private_dns_mode off
adb shell settings delete global private_dns_specifier >nul 2>&1
adb shell settings put secure limit_ad_tracking 0
adb shell settings put global limit_ad_tracking 0
adb shell settings put secure usage_stats_enabled 1
adb shell settings put global send_action_app_error 1
adb shell settings put secure send_security_reports 1
adb shell settings put secure screensaver_enabled 1
adb shell settings put secure screensaver_components com.amazon.ftv.screensaver/.app.services.ScreensaverService

echo.
echo [3/5] Disabling Glass TV Accessibility override...
adb shell settings put secure enabled_accessibility_services ""
adb shell settings put secure accessibility_enabled 0

echo.
set /p rmglass=[4/5] Uninstall Glass TV Launcher completely? (y/n): 
if /i "%rmglass%"=="y" (
    adb uninstall com.glasstv.launcher
)

echo.
echo [5/5] Done! Rebooting Fire TV back to stock Amazon Home...
echo.
echo TIP: For a complete hardware wipe (like brand new out of the box),
echo      go to Settings ^> My Fire TV ^> Reset to Factory Defaults, OR
echo      hold BACK + RIGHT on the remote for 10 seconds.
echo.
set /p rebootnow=Reboot Fire TV now? (y/n): 
if /i "%rebootnow%"=="y" (
    adb shell reboot
)

:END
echo.
pause
