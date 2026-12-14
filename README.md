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
| 后台运行 | 主界面离开后自动从最近任务收起，充电前台服务与常驻通知继续运行；不需要把卡片留在最近任务；提供通知重入与开机/更新/插电自启动尝试 |
| 包名与名称 | 独立包名 `com.uugod.rearcharge17pm`，可与原版共存；启动器名称「背屏充电 17PM」 |
| 版本 | `1.3.7-17pm.1`（versionCode 2026），关于页与背景标题标注 17PM |
| 其他 | 继承 1.3.7 的主屏仪表盘、背屏大字页、水位、定时关闭、遮挡暂停、温度提醒与配色设置 |

## 功能

- **主屏电池仪表盘**：功率、电量、温度、电流、电压、峰值、3 秒均值、充电时长、预计充满与最近两分钟功率曲线。
- **背屏充电页**：插电后通过 Shizuku 让背屏显示充电信息；拔线退出。可开启常亮；锁屏恢复行为与上游一致（主屏安全锁定时不会新建背屏任务，见已知限制）。
- **背屏外观**：满屏水位（随电量和倾斜变化）与双摄圆环（仅 17 Pro 校准）；自定义 RGB / HEX 配色。
- **定时与遮挡**：按分钟定时关闭背屏；后置接近传感器可用时，遮挡暂停、移开恢复。
- **温度提醒**：达到阈值时背屏、主屏和系统通知联动。
- **后台静默**：回到桌面、切到其他应用或锁屏后，主界面任务从最近任务收起，充电前台服务继续监测；点按常驻通知可重新打开主界面。不需要把应用卡片挂在最近任务。
- **免 Root**：通过 [Shizuku](https://github.com/RikkaApps/Shizuku) 获得背屏控制所需的系统能力。

上游 1.3.7 的完整功能与使用细节见 [1.3.7 使用说明](docs/RearCharge-1.3.7-使用说明.md)；本适配的改动、限制与实测记录见 [17PM 适配说明](docs/17PM-适配说明.md)。

## 后台行为（离开即收起，不靠卡片留在最近任务）

HyperOS 的最近任务上滑不是普通 Android 的「移除任务」，而是包级强制停止：实测日志为 `SwipeUpClean: force-stop pkgName=...`，前台服务、通知、闹钟和静态广播接收器会一起失效，应用内没有回调能在强制停止后自救。

本版不要求你把应用卡片留在最近任务，也不声称对上滑免疫；做法是让主界面在离开时主动收起：

1. `MainActivity.onStop()` 在离开界面（按 Home、切到其他应用或锁屏）时调用 `finishAndRemoveTask()`，把任务从最近任务移除；`ChargingService` 前台服务继续运行，常驻通知仍在。因此正常使用时不需要、也不会留下一个可被上滑的卡片。
2. 常驻通知位于低优先级静默通道，点按它可重新打开设置页；Android 对持续监测仍要求前台服务通知。若关闭本应用通知权限，通知抽屉不再显示，但系统「正在运行的服务」仍会列出该前台服务。
3. 应用内的「应用权限与后台设置」以独立任务打开系统设置（`FLAG_ACTIVITY_NEW_TASK`），界面自动收起时不会把设置页一起关掉；从系统设置返回桌面即可，需要再次进入时点常驻通知。
4. `ChargingAutoStartReceiver` 是 `exported="false"` 的不对外导出广播接收器，监听 `BOOT_COMPLETED`、`MY_PACKAGE_REPLACED`、`QUICKBOOT_POWERON` 与 `POWER_CONNECTED`；只在开启「插电自动显示」时尝试启动充电监测前台服务。启动失败会记录日志；系统可能限制后台启动 FGS，`QUICKBOOT_POWERON` 也并非所有机型都会发送。
5. `ChargingService` 声明 `stopWithTask="false"`、`START_STICKY`；`onTaskRemoved` 会记录日志并做一次重拉尝试。它是尽力而为，不是强制停止后的恢复机制。

**仍然无法覆盖的情况**：在系统设置里「强行停止」、系统省电清理、Root 清理或清除数据。强制停止会让应用进入 stopped 状态，之后的 `BOOT_COMPLETED` 也不会送达，需要重新打开一次应用。本版没有安装额外的 Root / Shizuku 守护进程，也不修改系统分区；要覆盖「强行停止」需要另做系统级守护。

**首次安装**后需要手动打开一次并开启「插电自动显示」，之后才会在开机 / 更新 / 插电时尝试拉起。系统设置中请把省电策略设为「无限制」，并允许自启动、锁屏显示和后台弹出界面。

## 安装与使用

1. 从 [Releases](https://github.com/uugod777-hash/RearCharge-17PM/releases) 下载 `RearCharge-17PM-1.3.7-17pm.1-arm64.apk`。
2. 安装 APK，启动 [Shizuku](https://github.com/RikkaApps/Shizuku)，在 Shizuku 的授权列表中允许 **背屏充电 17PM**（新包名，不能沿用原版的授权）。
3. 打开「背屏充电 17PM」，允许通知；按主屏提示检查「锁屏显示」「后台弹出界面」「自启动」，并将省电策略设为「无限制」。
4. 打开「插电自动显示」。需要正面锁屏后继续显示时，再打开「充电期间常亮」。
5. 插电检查背屏读数；按 Home 回到桌面，主界面会自动从最近任务收起（不需要手动清卡片），常驻通知仍在；要再次修改设置时点按常驻通知。拔线确认背屏退出。
6. 手机重启后请确保 Shizuku 正在运行；本应用的服务会等待 Shizuku 的 binder 并继续工作。如果系统限制了自启动，打开一次应用即可。

**重新安装与 Shizuku 授权**：Release 使用 CI 开发签名，每次构建的签名可能不同；安装新包前需要先卸载旧包，应用数据会随卸载清除。卸载会改变应用 UID，Shizuku 的旧授权不会沿用，需要在 Shizuku / 应用内重新授权。卸载重装还会重置 HyperOS 的自启动、省电策略、锁屏显示、后台弹出界面和通知权限，需要按第 3 步重新检查。

**与原版共存**：本版使用独立包名，不需要卸载原版。但两个应用同时管理背屏会互相抢占，请关闭原版应用中的「充电动画」或直接停用原版。原版的设置不会迁移到本版。原版可能仍在最近任务中留下旧卡片（包名 `com.tgwgroup.MiRearScreenSwitcher.rearcharge`）；本版包名是 `com.uugod.rearcharge17pm`，请勿混淆。

## 17 Pro Max 适配范围

- **背屏参数**：实测为 976×596、450 dpi、左侧 296 px 摄像头缺口；正常设备会从系统实时读取，回退值只在读取失败时使用。
- **双摄圆环**：上游圆环的上下环位置和弧段按 17 Pro 的镜头位置逐像素校准，17 Pro Max 的镜头布局不同。本版不做未经验证的拉伸或硬套，改为在检测到 17 Pro Max 时关闭该开关并显示说明；水位、曲线、配色等其余效果不受影响。
- **文字**：启动器名、关于页、版本号标注 17PM；Flutter 内部页面标题保持上游的「背屏充电 / 背屏充電」，以免破坏既有测试与语言切换。
- **未改动**：充电读数规则、温度提醒、定时关闭、遮挡暂停、功率曲线和背屏生命周期逻辑均沿用 1.3.7。

## 已知限制

- 强制停止、系统级省电清理或清除数据后，自动恢复不会生效；需要重新打开应用并重新授权。
- 主屏处于安全锁定状态时，应用不会新建背屏充电任务（`canPrepareChargingTask()` 要求主屏未锁定）；要插电即显示，请先解锁主屏。已存在背屏会话的锁屏恢复逻辑沿用上游实现。
- 背屏控制依赖 Shizuku；Shizuku 未运行时只能保留电池监测，无法显示背屏。
- 17 Pro Max 的双摄圆环未校准，默认关闭；这是有意的取舍。
- Release APK 使用 CI 开发签名，不是稳定的发布签名；重新构建后可能需要卸载重装并重新授权 Shizuku。
- 部分系统版本可能限制从 `POWER_CONNECTED` / 开机广播启动前台服务；日志中会记录失败原因，服务自身的 `START_STICKY` 和下次事件仍会尝试恢复。
- 本次验证的主屏处于安全锁屏，应用界面在虚拟屏上操作；离开路径实测了应用内打开系统设置和直接切换到系统设置，Home/锁屏离开与真实通知点按未单独覆盖。详见 [17PM 适配说明](docs/17PM-适配说明.md)。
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
