<p align="center">
  <img src="assets/rear_charge_icon.png" width="88" alt="RearCharge 17PM icon">
</p>

<h1 align="center">RearCharge-17PM</h1>

<p align="center"><a href="README.md">简体中文</a> | <strong>English</strong></p>

<p align="center">A rear-screen charging dashboard for the Xiaomi 17 Pro Max (976×596 panel).</p>

<p align="center">
  <code>Xiaomi 17 Pro Max</code> · <code>976×596 rear panel</code> · <code>296 px camera cutout</code> · <code>Shizuku</code> · <code>no root required</code>
</p>

> **Unofficial fork.** Based on [NiToot/RearCharge](https://github.com/NiToot/RearCharge) v1.3.7 and its upstream [AntiOblivionis/MiRearScreenSwitcher](https://github.com/AntiOblivionis/MiRearScreenSwitcher), licensed under **GPL-3.0**. Not affiliated with or endorsed by Xiaomi, NiToot, or AntiOblivionis.

## What this fork changes

| Area | Change |
| --- | --- |
| Device | 17 Pro Max fallback geometry: **976×596 @ 450 dpi** rear panel, **296 px** left cutout |
| Camera rings | Calibrated only for the 17 Pro. Disabled on the 17 Pro Max with an explanation instead of an unverified layout |
| Background | The main task is hidden from recents; the charging monitor auto-starts on boot, package update, and power connection |
| Identity | Separate package `com.uugod.rearcharge17pm`; launcher name “背屏充电 17PM”; version `1.3.7-17pm.1` |
| Inherited | Dashboard, rear-screen charging page, water level, timed shutdown, cover pause, temperature alerts, power curve, and color settings from 1.3.7 |

## Features

- **Main dashboard**: wattage, battery level, temperature, current, voltage, peak, 3-second average, charging duration, estimated full time, and a two-minute power curve.
- **Rear charging page**: shown through Shizuku when charging and removed when unplugged; optional always-on behavior and lock-screen recovery.
- **Rear effects**: full-screen water level and camera rings (17 Pro only), with RGB/HEX color customisation.
- **Timers and cover pause**: timed rear shutdown; proximity-based pause when the rear sensor is available.
- **Temperature alerts**: reflected on the rear page, dashboard, and system notifications.
- **Background**: the main task is excluded from recents, so the HyperOS swipe-up clean cannot force-stop it; boot/replace/power broadcasts restart the monitor when “auto show when charging” is enabled.

See the [17PM adaptation notes](docs/17PM-适配说明.md) (Chinese) for the full change list, measurements, and test record. Upstream 1.3.7 usage details are in the [1.3.7 guide](docs/RearCharge-1.3.7-使用说明.md) (Chinese).

## Background behavior

On HyperOS, swiping a recent task performs a package **force-stop** (`SwipeUpClean: force-stop pkgName=...` in the system log), which kills foreground services, notifications, alarms, and manifest receivers. No in-app callback can recover from a force-stop.

This fork makes that gesture unavailable and restores the service through supported entry points:

1. `MainActivity` uses `android:excludeFromRecents="true"`; no RearCharge card appears in recents after launch. The launcher icon and notification still open the settings page.
2. `ChargingAutoStartReceiver` handles `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `QUICKBOOT_POWERON`, and `POWER_CONNECTED`, starting the charging foreground service when the feature is enabled.
3. `ChargingService` uses `START_STICKY` and `stopWithTask="false"`; `onTaskRemoved` re-requests the service as a fallback (HyperOS normally force-stops first, so it is not reached there).
4. The foreground notification uses a low-importance silent channel. Android still requires a foreground-service notification for continuous monitoring. Disabling this app's notifications hides it from the shade, while the service remains listed in system running services.

**Not covered:** force-stop from system settings, aggressive OEM battery cleaners, or root cleanup tools. A force-stopped package enters the stopped state; boot broadcasts are not delivered until the app is launched manually. This fork does not install a root/Shizuku watchdog or modify system partitions. For stronger survival you would need a separate system-level daemon and additional privileges.

After the first install, open the app once and enable “auto show when charging”. Set battery policy to “no restrictions” and allow autostart, lock-screen display, and background pop-ups for best results.

## Screenshots

| Main dashboard | Rear charging page |
| --- | --- |
| ![17 Pro Max dashboard](docs/images/17pm/dashboard.png) | ![17 Pro Max rear charging page](docs/images/17pm/rear-charging.png) |

## Install and use

1. Download `RearCharge-17PM-1.3.7-17pm.1-arm64.apk` from [Releases](https://github.com/uugod777-hash/RearCharge-17PM/releases).
2. Install it, start [Shizuku](https://github.com/RikkaApps/Shizuku), and authorize **背屏充电 17PM** (new package name; the original app's grant does not carry over).
3. Open the app, allow notifications, grant lock-screen display / background pop-up / autostart as prompted, and set battery policy to unrestricted.
4. Enable “auto show when charging” (plus always-on if you want it to survive locking the front screen).
5. Plug in and check the rear display. Press Home; the app should no longer appear in recents. Unplug to verify it exits.
6. After a reboot keep Shizuku running. If the system blocks autostart, open the app once.

**Coexistence:** the separate package can sit next to the official app, but do not let both manage the rear screen. Disable the official app's charging animation or stop the official app. Settings are not migrated.

## 17 Pro Max scope and limits

- Rear panel 976×596, 450 dpi, 296 px left cutout, measured on a 17 Pro Max (`2509FPN0BC`, HyperOS OS4.0, Android 17). Live values are preferred; the fallbacks are only for detection failure.
- Camera-ring geometry is calibrated for the 17 Pro only. On the 17 Pro Max the switch is disabled with a note; no unverified stretch is attempted. Water level, chart, colors, and other effects remain available.
- Force-stop, system cleanup, or clearing data prevents automatic recovery until the app is opened again.
- Shizuku must be running for rear-screen control. Without it the service can only keep battery monitoring.
- Autostart-from-background restrictions may reject the boot/power FGS requests on some builds; failures are logged, and the sticky service plus future events still retry.
- This is a personal adaptation, not a guarantee across all HyperOS/Android versions; see the adaptation notes for the tested environment.

## Build

CI (Java 17, Flutter 3.32.8) runs `flutter pub get --enforce-lockfile`, `flutter analyze`, `flutter test`, `pwsh ./scripts/Test-Core.ps1`, the ARM64 release build, and Android Lint, then uploads `RearCharge-ci-arm64` from [Android CI](.github/workflows/build.yml). Without a local Flutter setup, download that artifact from [Actions](https://github.com/uugod777-hash/RearCharge-17PM/actions/workflows/build.yml). CI artifacts use a development signature. Upstream build details are in [BUILDING.md](docs/BUILDING.md).

## Credits and license

| Project | Role |
| --- | --- |
| [NiToot/RearCharge](https://github.com/NiToot/RearCharge) | Direct base; this fork adapts v1.3.7 (upstream commit `4d59979`) |
| [MiRearScreenSwitcher (MRSS)](https://github.com/AntiOblivionis/MiRearScreenSwitcher) | Rear-screen control and Shizuku foundation used by RearCharge |
| [Shizuku](https://github.com/RikkaApps/Shizuku) | Runtime dependency for controlled display access |
| [Flutter](https://github.com/flutter/flutter) | UI, settings, and preview framework |

Upstream `LICENSE`, [third-party notices](docs/THIRD_PARTY_NOTICES.md), and [origin notes](docs/UPSTREAM.md) are retained. This fork is distributed under **GPL-3.0** with no warranty. Upstream usage and validation notes under `docs/` are retained as upstream material; fork-specific facts are in the [adaptation notes](docs/17PM-适配说明.md).
