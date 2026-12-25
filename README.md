# Glass TV Launcher

# Built by Prakul Patel

A lightweight, ad-free, Apple TV-inspired glassmorphism launcher for **Fire TV (Fire OS 8+)** and **Android TV**.

![Glass TV Home](screenshots/glass-tv-home.png)

## Features (v2.1.0)
- **Apple TV-Style Floating Glass Dock**: Frosted translucent dock with rounded widescreen banners, dynamic brand-color gradient tinting for square-icon apps, smooth focus zoom, and glowing focus ring.
- **20 Bundled HD Landscapes + Ken Burns Motion**: Works 100% offline with subtle slow zoom, smooth crossfades, location descriptions, and progress dots (Yosemite, Caribbean, Alaska Range, Mount Fuji, Aurora Borealis, Dolomites, Iceland, Banff, Sahara, Grand Canyon, Swiss Alps, Emerald Forest, Provence, New England, Emerald Coast, Milky Way, Multnomah Falls, Scottish Highlands, Santorini, European Alps).
- **In-App Launcher Preferences**: Long-press the **Settings** pill (or select *Launcher Preferences* from any app's long-press menu) to toggle **12h/24h clock**, **seconds**, **greeting**, **wallpaper interval** (`15s / 30s / 60s / Off`), pick a specific landscape, or restore hidden apps.
- **Smart Fire OS 8 Home Override**: `GlassAccessibilityService` intercepts only stock Home screen activities (`HomeActivity`, `HomeActivity_vNext`, `HomeActivityLegacy`, `FallbackHome`) so **Amazon Settings**, **Quick Settings**, and system dialogs work without interference.
- **Live Network & App Sync**: Top-right `Wi-Fi` pill (with signal icon) switches to `Offline` automatically when disconnected. Dock auto-refreshes when apps are installed, updated, or removed.
- **App Management**: Press **▼ Down** for the All Apps overlay; **long-press any app** to **Move Left**, **Move Right**, **Hide**, view **App Info**, open **Launcher Preferences**, or **Restore All Hidden Apps**.
- **Zero Telemetry / Zero Ads**: No analytics, no sponsored rows, no background bloat.

## Build & Install via ADB
1. Open this folder in **Android Studio** (or build with Gradle 8.5 + JDK 17 + Android SDK 34).
2. Build the APK:
   ```bash
   ./gradlew assembleDebug
   ```
3. Install on your Fire TV:
   ```powershell
   adb connect <FIRE_TV_IP>:5555
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
4. Enable Home Override via ADB:
   ```powershell
   adb shell settings put secure enabled_accessibility_services com.glasstv.launcher/com.glasstv.launcher.GlassAccessibilityService
   adb shell settings put secure accessibility_enabled 1
   ```

## Restore Fire TV to Factory-Shipped State
Run [`restore-firetv-factory.bat`](restore-firetv-factory.bat) from your PC while connected via ADB to re-enable disabled Amazon packages, restore default animations/DNS/screensaver/privacy flags, remove the Accessibility override, and optionally uninstall Glass TV Launcher.

## License
Released under the [MIT License](LICENSE).
