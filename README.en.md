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
| Background | Leaving the dashboard removes its recents task; the foreground charging monitor and ongoing notification stay alive. No need to keep a card in recents; notification re-entry and boot/update/power autostart attempts are included |
| Identity | Separate package `com.uugod.rearcharge17pm`; launcher name “背屏充电 17PM”; version `1.3.7-17pm.1` |
| Inherited | Dashboard, rear-screen charging page, water level, timed shutdown, cover pause, temperature alerts, power curve, and color settings from 1.3.7 |

## Features

- **Main dashboard**: wattage, battery level, temperature, current, voltage, peak, 3-second average, charging duration, estimated full time, and a two-minute power curve.
- **Rear charging page**: shown through Shizuku when charging and removed when unplugged; optional always-on behavior and lock-screen recovery (a securely locked main display prevents creating a new rear task; see limits).
- **Rear effects**: full-screen water level and camera rings (17 Pro only), with RGB/HEX color customisation.
- **Timers and cover pause**: timed rear shutdown; proximity-based pause when the rear sensor is available.
- **Temperature alerts**: reflected on the rear page, dashboard, and system notifications.
- **Silent background**: going home, switching apps, or locking the screen removes the dashboard task while the foreground service keeps monitoring; tap the ongoing notification to reopen it. No need to pin the app in recents.

See the [17PM adaptation notes](docs/17PM-适配说明.md) (Chinese) for the full change list, measurements, and test record. Upstream 1.3.7 usage details are in the [1.3.7 guide](docs/RearCharge-1.3.7-使用说明.md) (Chinese).

## Background behavior (leave and it collapses; no recents card needed)

On HyperOS, swiping a recent task performs a package **force-stop** (`SwipeUpClean: force-stop pkgName=...` in the system log). Foreground services, notifications, alarms, and static receivers all stop, and no in-app callback can recover from a force-stop.

This fork does not ask you to keep a card in recents, and does not claim swipe immunity. It makes the dashboard collapse when you leave it:

1. When you leave the dashboard (Home, another app, or locking the screen), `MainActivity.onStop()` calls `finishAndRemoveTask()`. The task disappears from recents while the `ChargingService` foreground service and its ongoing notification keep running. In normal use there is no card to swipe away.
2. The ongoing notification uses the low-importance silent channel; tapping it reopens the dashboard. Android still requires a foreground-service notification for continuous monitoring. If you deny notification permission, it disappears from the shade while the service remains in system running-services.
3. The in-app “App permissions & background” button opens system Settings in its own task (`FLAG_ACTIVITY_NEW_TASK`), so Settings stays open when the dashboard closes itself. Return to the launcher when done; tap the ongoing notification to enter the dashboard again.
4. `ChargingAutoStartReceiver` is not exported; it handles the system broadcasts `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `QUICKBOOT_POWERON`, and `POWER_CONNECTED`, and attempts to start the foreground charging service only when “auto show when charging” is enabled. Failures are logged; the system may block background FGS starts, and `QUICKBOOT_POWERON` is not sent by every vendor.
5. `ChargingService` declares `stopWithTask="false"` and `START_STICKY`. `onTaskRemoved` logs and makes a best-effort restart request; it is not a recovery mechanism after a force-stop.

**Not covered:** force-stop from system settings, aggressive OEM battery cleaners, root cleanup, or clearing app data. A force-stopped package enters the stopped state; boot broadcasts are not delivered until you launch the app once. This fork installs no root/Shizuku watchdog and does not modify system partitions; surviving a force-stop would need a system-level daemon.

After the first install, open the app once and enable “auto show when charging”; boot/update/power attempts start after that. Set battery policy to “no restrictions” and allow autostart, lock-screen display, and background pop-ups.

## Install and use

1. Download `RearCharge-17PM-1.3.7-17pm.1-arm64.apk` from [Releases](https://github.com/uugod777-hash/RearCharge-17PM/releases).
2. Install it, start [Shizuku](https://github.com/RikkaApps/Shizuku), and authorize **背屏充电 17PM** (new package name; the original app's grant does not carry over).
3. Open the app, allow notifications, grant lock-screen display / background pop-up / autostart as prompted, and set battery policy to unrestricted.
4. Enable “auto show when charging” (plus always-on if you want it to survive locking the front screen).
5. Plug in and check the rear display. Press Home; the dashboard removes itself from recents (no need to clear the card) and the ongoing notification stays. Tap the notification to change settings again. Unplug to verify it exits.
6. After a reboot keep Shizuku running. If the system blocks autostart, open the app once.

**Reinstalling and Shizuku authorization:** Release APKs are CI development-signed, and each rebuild can have a different signature; uninstall the old package first and expect app data to be cleared. Uninstalling changes the app UID, so the old Shizuku grant does not carry over; reauthorize in Shizuku / the app. Uninstalling also resets HyperOS permissions and policy (autostart, battery policy, lock-screen display, background pop-ups, notifications); recheck them as in step 3.

**Coexistence:** the separate package can sit next to the official app, but do not let both manage the rear screen. Disable the official app's charging animation or stop the official app. Settings are not migrated. The official app may still leave old cards in recents (`com.tgwgroup.MiRearScreenSwitcher.rearcharge`); this fork is `com.uugod.rearcharge17pm`.

## 17 Pro Max scope and limits

- Rear panel 976×596, 450 dpi, 296 px left cutout, measured on a 17 Pro Max (`2509FPN0BC`, HyperOS OS4.0, Android 17). Live values are preferred; the fallbacks are only for detection failure.
- Camera-ring geometry is calibrated for the 17 Pro only. On the 17 Pro Max the switch is disabled with a note; no unverified stretch is attempted. Water level, chart, colors, and other effects remain available.
- Force-stop, system cleanup, or clearing data prevents automatic recovery until the app is opened again.
- While the main display is securely locked, the app does not create a new rear charging task (`canPrepareChargingTask()` requires an unlocked primary display); unlock it before plugging in if you need the rear page immediately. Lock recovery for an existing rear session follows upstream behavior.
- Shizuku must be running for rear-screen control. Without it the service can only keep battery monitoring.
- Release APKs use the CI development signature, not a stable release key; rebuilding may require uninstalling, reinstalling, and reauthorizing Shizuku.
- Autostart-from-background restrictions may reject the boot/power FGS requests on some builds; failures are logged, and the sticky service plus future events still retry.
- Validation ran with a securely locked main display and the app UI on a virtual display; the leave path was exercised by opening system Settings, while Home/lock-screen leaving and a real notification tap were not separately tested. See the [adaptation notes](docs/17PM-适配说明.md).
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
