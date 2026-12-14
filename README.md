<p align="center">
  <img src="assets/rear_charge_icon.png" width="88" alt="背屏充电 17PM 图标">
</p>

<h1 align="center">RearCharge-17PM · 背屏充电 17PM</h1>

<p align="center"><strong>简体中文</strong> | <a href="README.en.md">English</a></p>

<p align="center">让小米 17 Pro Max 的 976×596 背屏，在充电时变成一块可自定义的仪表盘。</p>

<p align="center">
  <code>小米 17 Pro Max</code> · <code>976×596 背屏</code> · <code>296 px 摄像头缺口</code> · <code>Shizuku</code> · <code>免 Root</code>
</p>

> **非官方适配版。** 本项目基于 [NiToot/RearCharge](https://github.com/NiToot/RearCharge) v1.3.7 及其上游 [AntiOblivionis/MiRearScreenSwitcher](https://github.com/AntiOblivionis/MiRearScreenSwitcher) 的代码，按 **GPL-3.0** 发布，与小米、NiToot、AntiOblivionis 均无官方关联或背书。请先阅读[来源与许可](#来源与许可)。

## 这个版本改了什么

| 项目 | 说明 |
| --- | --- |
| 设备适配 | 按 17 Pro Max 的背屏 **976×596 @ 450 dpi**、左侧 **296 px** 摄像头缺口补全检测失败时的回退值 |
| 双摄圆环 | 仅小米 17 Pro 有逐像素校准，**17 Pro Max 上会关闭并说明原因**，不伪装对位 |
| 后台运行 | 主界面不再出现在最近任务；开机、应用更新、接入电源时自动拉起充电监测服务 |
| 包名与名称 | 独立包名 `com.uugod.rearcharge17pm`，可与原版共存；启动器名称「背屏充电 17PM」 |
| 版本 | `1.3.7-17pm.1`（versionCode 2026），关于页与背景标题标注 17PM |
| 其他 | 继承 1.3.7 的主屏仪表盘、背屏大字页、水位、定时关闭、遮挡暂停、温度提醒与配色设置 |

## 功能

- **主屏电池仪表盘**：功率、电量、温度、电流、电压、峰值、3 秒均值、充电时长、预计充满与最近两分钟功率曲线。
- **背屏充电页**：插电后通过 Shizuku 让背屏显示充电信息；拔线退出。可开启常亮，锁屏后尝试恢复。
- **背屏外观**：满屏水位（随电量和倾斜变化）与双摄圆环（仅 17 Pro 校准）；自定义 RGB / HEX 配色。
- **定时与遮挡**：按分钟定时关闭背屏；后置接近传感器可用时，遮挡暂停、移开恢复。
- **温度提醒**：达到阈值时背屏、主屏和系统通知联动。
- **后台省心**：开启「插电自动显示」后，不需要把应用卡片留在最近任务里；主界面隐藏于最近任务，服务在后台持续监测。
- **免 Root**：通过 [Shizuku](https://github.com/RikkaApps/Shizuku) 获得背屏控制所需的系统能力。

上游 1.3.7 的完整功能与使用细节见 [1.3.7 使用说明](docs/RearCharge-1.3.7-使用说明.md)；本适配的改动、限制与实测记录见 [17PM 适配说明](docs/17PM-适配说明.md)。

## 后台行为（为什么划不掉）

HyperOS 的最近任务上滑不是普通 Android 的「移除任务」：实测日志为 `SwipeUpClean: force-stop pkgName=...`，会直接**强制停止整个应用包**，前台服务、通知、闹钟和静态广播接收器一并失效。应用内没有任何回调能在强制停止后自救。

因此本版的策略是**不让它被最近任务误杀**，并在系统允许的入口自动恢复：

1. `MainActivity` 声明 `android:excludeFromRecents="true"`，打开应用后最近任务里**不会出现本应用卡片**，也就无法通过上滑清掉它。桌面图标和通知仍可正常打开设置页。
2. `ChargingAutoStartReceiver` 监听 `BOOT_COMPLETED`、`MY_PACKAGE_REPLACED`、`QUICKBOOT_POWERON` 与 `POWER_CONNECTED`，在「插电自动显示」开启时启动充电监测前台服务。
3. `ChargingService` 使用 `START_STICKY`、`stopWithTask="false"`，并保留 `onTaskRemoved` 的兜底重拉逻辑（在 HyperOS 上通常轮不到它执行，因为系统先做了 force-stop）。
4. 服务通知位于低优先级、静默的常驻通道；Android 对持续监测仍要求前台服务通知。若你在系统设置里关闭本应用的通知权限，通知抽屉里不会再显示它，但系统「正在运行的服务」里仍会列出该前台服务。

**仍然无法覆盖的情况**：在系统设置里对本应用点「强行停止」，或由系统省电策略、Root 清理工具强制停掉。强制停止会让应用进入 stopped 状态，之后开机广播也不会送达，需要重新打开一次应用。本版没有安装额外的 Root / Shizuku 守护进程，也不修改系统分区；如果你需要连「强行停止」也能自恢复，那需要另做系统级守护，代价和权限要求都更高。

首次安装后需要手动打开一次并开启「插电自动显示」，之后才会在开机 / 更新 / 插电时自动启动。要更稳的后台存活，请在系统设置中将本应用的省电策略设为「无限制」，并允许自启动、锁屏显示和后台弹出界面。

## 截图

以下为小米 17 Pro Max 实机截图（演示数据或实际充电读数）：

| 主屏电池仪表盘 | 背屏充电页 |
| --- | --- |
| ![17 Pro Max 主屏电池仪表盘](docs/images/17pm/dashboard.png) | ![17 Pro Max 背屏充电页](docs/images/17pm/rear-charging.png) |

> 截图尚未补入时，本文档的表格图片会在发布前更新；文档内其余上游示例图仅用于说明 1.3.7 的通用外观，不代表 17 Pro Max 的镜头对位效果。

## 安装与使用

1. 从 [Releases](https://github.com/uugod777-hash/RearCharge-17PM/releases) 下载 `RearCharge-17PM-1.3.7-17pm.1-arm64.apk`。
2. 安装 APK，启动 [Shizuku](https://github.com/RikkaApps/Shizuku)，在 Shizuku 的授权列表中允许 **背屏充电 17PM**（新包名，不能沿用原版的授权）。
3. 打开「背屏充电 17PM」，允许通知；按主屏提示检查「锁屏显示」「后台弹出界面」「自启动」，并将省电策略设为「无限制」。
4. 打开「插电自动显示」。需要正面锁屏后继续显示时，再打开「充电期间常亮」。
5. 插电检查背屏读数；按 Home 回到桌面，最近任务中不应再出现本应用卡片。拔线确认背屏退出。
6. 手机重启后请确保 Shizuku 正在运行；本应用的服务会等待 Shizuku 的 binder 并继续工作。如果系统限制了自启动，打开一次应用即可。

**与原版共存**：本版使用独立包名，不需要卸载原版。但两个应用同时管理背屏会互相抢占，请关闭原版应用中的「充电动画」或直接停用原版。原版的设置不会迁移到本版。

## 17 Pro Max 适配范围

- **背屏参数**：实测为 976×596、450 dpi、左侧 296 px 摄像头缺口；正常设备会从系统实时读取，回退值只在读取失败时使用。
- **双摄圆环**：上游圆环的上下环位置和弧段按 17 Pro 的镜头位置逐像素校准，17 Pro Max 的镜头布局不同。本版不做未经验证的拉伸或硬套，改为在检测到 17 Pro Max 时关闭该开关并显示说明；水位、曲线、配色等其余效果不受影响。
- **文字**：启动器名、关于页、版本号标注 17PM；Flutter 内部页面标题保持上游的「背屏充电 / 背屏充電」，以免破坏既有测试与语言切换。
- **未改动**：充电读数规则、温度提醒、定时关闭、遮挡暂停、功率曲线和背屏生命周期逻辑均沿用 1.3.7。

## 已知限制

- 强制停止、系统级省电清理或清除数据后，自动恢复不会生效；需要重新打开应用并重新授权。
- 背屏控制依赖 Shizuku；Shizuku 未运行时只能保留电池监测，无法显示背屏。
- 17 Pro Max 的双摄圆环未校准，默认关闭；这是有意的取舍。
- 部分系统版本可能限制从 `POWER_CONNECTED` / 开机广播启动前台服务；日志中会记录失败原因，服务自身的 `START_STICKY` 和下次事件仍会尝试恢复。
- 本版是个人适配项目，不保证在所有 HyperOS / Android 版本上表现一致；测试环境见适配说明。
- 双摄圆环在 17 Pro 上继续可用，17 Pro Max 暂不可用。

## 构建与发布

构建由 [Android CI](.github/workflows/build.yml) 完成：Java 17、Flutter 3.32.8、`flutter pub get --enforce-lockfile`、`flutter analyze`、`flutter test`、`pwsh ./scripts/Test-Core.ps1`、ARM64 release 构建与 Android Lint，最后上传 `RearCharge-ci-arm64` 产物。

```sh
flutter pub get --enforce-lockfile
flutter analyze --no-pub
flutter test --no-pub
pwsh -File scripts/Test-Core.ps1
flutter build apk --release --split-per-abi --target-platform android-arm64 --no-pub
```

本地没有 Flutter 环境时，直接看仓库的 [Actions](https://github.com/uugod777-hash/RearCharge-17PM/actions/workflows/build.yml) 最新运行，下载 `RearCharge-ci-arm64` 制品即可。CI 产物为开发签名；正式 Release 如使用不同签名，安装前需要卸载旧包或确认签名一致。详细工具链要求见上游[构建指南](docs/BUILDING.md)。

## 来源与许可

| 项目 | 在本项目中的作用 |
| --- | --- |
| [NiToot/RearCharge](https://github.com/NiToot/RearCharge) | 直接基础；本版基于其 **v1.3.7**（上游提交 `4d59979`）适配 |
| [MiRearScreenSwitcher（MRSS）](https://github.com/AntiOblivionis/MiRearScreenSwitcher) | RearCharge 的背屏控制与 Shizuku 基础 |
| [Shizuku](https://github.com/RikkaApps/Shizuku) | 运行依赖，提供背屏控制所需的系统 API |
| [Flutter](https://github.com/flutter/flutter) | 主屏界面、设置与预览 |

本仓库保留上游的 `LICENSE`、[第三方许可声明](docs/THIRD_PARTY_NOTICES.md)、[来源说明](docs/UPSTREAM.md) 和版权信息，并按 **GPL-3.0** 分发。上游使用说明与历史验证记录保留在 `docs/` 中，仅作为上游资料；本版的差异、测试与限制以 [17PM 适配说明](docs/17PM-适配说明.md) 为准。GPL-3.0 允许修改与再分发，但不提供任何担保；使用本软件造成的设备、数据或保修问题由使用者自行承担。
