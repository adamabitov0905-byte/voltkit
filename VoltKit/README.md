# VoltKit

[![Android CI](https://github.com/adamabitov0905-byte/voltkit/actions/workflows/android.yml/badge.svg)](https://github.com/adamabitov0905-byte/voltkit/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

**VoltKit** is a small, dependency-light Android toolbox that executes system actions through the ADB daemon running on the phone itself (`127.0.0.1:5555`) or through [Shizuku](https://shizuku.rikka.app/). No root required.

- English by default, with Russian localization
- Light / dark / system theme — applies to every screen
- 17 features grouped by safety level: **Simple**, **Medium**, **Dangerous**
- Rounded, calm UI with custom vector icons (no emoji)
- First-run user agreement
- **Remote control from a PC** over the local Wi-Fi network (see below)

## Features

### Simple — safe actions

| Feature | What it does |
| --- | --- |
| Set battery level | Spoofs the charge percentage shown by the system (`cmd battery set level N`) |
| Restore real charge | Returns the real battery value and turns auto-apply off (`cmd battery reset`) |
| Auto-apply saved level | Applies the saved percentage when the app opens |
| Battery information | Status, level, temperature and voltage (`dumpsys battery`) |
| Device information | Manufacturer, model, Android version, build id |

### Medium — system settings (ask for confirmation)

| Feature | What it does |
| --- | --- |
| Screen timeout | 15 seconds – 10 minutes (`settings put system screen_off_timeout`) |
| Animation speed | Off / 0.5x / 1x (`window`, `transition`, `animator` animation scales) |
| Show touch points | On / Off (`settings put system show_touches`) |
| Stay awake while charging | On / Off (`settings put global stay_on_while_plugged_in`) |
| Auto-rotate | On / Off (`settings put system accelerometer_rotation`) |
| Display density | Set custom DPI or reset (`wm density`) |

### Dangerous — require extra confirmation

| Feature | What it does |
| --- | --- |
| Reboot | `reboot` |
| Power off | `reboot -p` |
| Force stop app | `am force-stop <package>` |
| Clear app data | `pm clear <package>` |
| Disable package | `pm disable-user --user 0 <package>` |
| Enable package | `pm enable <package>` |

## Remote control from a PC

The phone app exposes a tiny LAN server while it is open:

- **UDP 47891** — discovery: send `VOLTKIT_DISCOVER`, the phone answers with JSON `{"name":"VoltKit","model":…,"port":47890,"version":…}`
- **TCP 47890** — newline-delimited JSON:
  - `{"cmd":"hello","token":"<6-digit code>"}` → `{"ok":true,"name":"VoltKit","model":…,"version":…}`
  - `{"cmd":"exec","command":"<shell command>"}` → `{"ok":true/false,"output":"…"}`

The 6-digit access code and the phone address are shown on the main screen of the app (`PC remote control` card), together with a link to download the PC program.

The PC companion **VoltKit PC** (`VoltKitPC/`, Windows, .NET Framework + WebView2) provides:

- Devices tab — scan the network, pick a phone, connect with the access code
- Terminal tab — remote shell and quick actions (battery, device info, charge, reset, reboot)
- USB / ADB tab — download Google `platform-tools`, list USB devices, run `adb tcpip 5555`, run `adb shell` commands
- Settings — theme (system / light / dark), language (system / English / Русский), links, user agreement

Build the PC program (Windows):

```powershell
$csc = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
& $csc /nologo /target:winexe /out:VoltKitPC.exe /resource:index.html `
  /r:System.dll /r:System.Drawing.dll /r:System.Windows.Forms.dll `
  /r:System.Web.Extensions.dll /r:System.Net.Http.dll `
  /r:System.IO.Compression.dll /r:System.IO.Compression.FileSystem.dll `
  /r:Microsoft.Web.WebView2.Core.dll /r:Microsoft.Web.WebView2.WinForms.dll `
  VoltKitPC.cs
```

Required next to `VoltKitPC.exe`: `Microsoft.Web.WebView2.Core.dll`, `Microsoft.Web.WebView2.WinForms.dll`, `WebView2Loader.dll` (from the Microsoft.Web.WebView2 NuGet package), plus the Microsoft Edge **WebView2 Runtime** on the PC.

## How it works

1. The app connects to the ADB daemon on the phone via `127.0.0.1:5555` using its own RSA key (standard ADB protocol, no external `adb` binary needed).
2. If local ADB is not available, it falls back to Shizuku (if installed and running).
3. Every feature is executed as a single shell command (`cmd`, `settings`, `wm`, `pm`, `am`, `dumpsys`, `getprop`).

## One-time setup

1. Open **Developer options** and enable **USB debugging**.
2. Connect the phone to a computer with a USB cable.
3. Run on the computer: `adb tcpip 5555`
4. Unplug the cable. ADB keeps working over Wi-Fi / localhost until the phone restarts.
5. Open VoltKit and pick a feature. If Android asks to allow USB debugging, confirm it.

After a reboot ADB over Wi-Fi resets — connect USB once and run `adb tcpip 5555` again, or use Shizuku.

## Build

Requirements: JDK 17+ and Android SDK (compile SDK 37, build-tools 36). The project uses Gradle 9.6.0 and Android Gradle Plugin 9.4.1.

```bash
# with a local Gradle 9.6.0 (CI installs it via gradle/actions/setup-gradle)
gradle assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

`local.properties` is not included in the repository — create it with `sdk.dir=...` or set `ANDROID_HOME`.

## Project structure

```
VoltKit/app/src/main/java/com/voltkit/app/
  MainActivity.java        main screen, feature sections, connection status, PC card
  SettingsActivity.java    theme, language, links, legal
  GuideActivity.java       localized instructions
  Terms.java               first-run user agreement dialog
  RemoteServer.java        LAN server: UDP discovery + TCP exec with access code
  Features.java            feature registry with safety categories
  FeatureActions.java      dialogs and shell commands for every feature
  Shell.java               ADB / Shizuku command executor
  AdbLocalClient.java      minimal ADB protocol client with RSA auth
  AdbKeyStore.java         app-specific ADB key storage
  Prefs.java               settings storage
  Localizer.java           language override
  Palette.java             light / dark color palettes
  Ui.java                  rounded backgrounds and text helpers
  BaseActivity.java        locale, theme + system bar colors
VoltKit/app/src/main/res/
  values/strings.xml       English (default)
  values-ru/strings.xml    Russian
  drawable/                vector icons
VoltKitPC/
  VoltKitPC.cs             WinForms + WebView2 host (settings, discovery, TCP, ADB)
  index.html               user interface (EN/RU, theme, tabs, terms)
```

## Links

- Repository — https://github.com/adamabitov0905-byte/voltkit
- ADB documentation — https://developer.android.com/tools/adb
- Shizuku — https://shizuku.rikka.app/

## Disclaimer

VoltKit (APK) and the companion PC program (EXE) are provided as is, without any warranty. The author is not responsible for any consequences, including device malfunction or damage, data loss or any other harm caused directly or indirectly by using these programs. Everything you do is at your own risk.

VoltKit runs commands on your own device with the privileges you have explicitly granted via ADB or Shizuku. The **Dangerous** section can reboot the device, stop apps or erase app data.

## License

[MIT](LICENSE)
