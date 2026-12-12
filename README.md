# AppMarket

一个基于 **Kotlin** 与 **Jetpack Compose** 的现代化 Android 应用商店，聚合多家主流应用源。使用 **Miuix** 库，拥有流畅优雅的视觉交互。

> 基于 [HSSkyBoy/AppMarket](https://github.com/HSSkyBoy/AppMarket) 二次开发

[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-blue.svg?logo=kotlin)](https://kotlinlang.org)
![Miuix](https://img.shields.io/badge/Miuix-0.9.5--rc06-orange?logo=data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCA2ODAgNjgwIj48ZGVmcz48cGF0aCBpZD0iaCIgZD0iTS4wOTctMS4wNjcuOTAzLS42NDVRMS0uNTk0IDEtLjQ4NFYuNDg0UTEgLjU5NC45MDMuNjQ1TC4wOTcgMS4wNjdRMCAxLjExOC0uMDk3IDEuMDY3TC0uOTAzLjY0NVEtMSAuNTk0LTEgLjQ4NFYtLjQ4NFEtMS0uNTk0LS45MDMtLjY0NUwtLjA5Ny0xLjA2N1EwLTEuMTE4LjA5Ny0xLjA2N1oiLz48Y2xpcFBhdGggaWQ9ImNsaXAiPjx1c2UgaHJlZj0iI2giIHRyYW5zZm9ybT0ic2NhbGUoMjI5KSIvPjwvY2xpcFBhdGg+PGNsaXBQYXRoIGlkPSJyaW5nIj48cGF0aCBkPSJNMjIuMzEyLTI0NC4zMyAyMDYuNjg4LTE0Ny43MThRMjI5LTEzNi4wMjYgMjI5LTExMC44MzZWMTEwLjgzNlEyMjkgMTM2LjAyNiAyMDYuNjg4IDE0Ny43MThMMjIuMzEyIDI0NC4zM1EwIDI1Ni4wMjItMjIuMzEyIDI0NC4zM0wtMjA2LjY4OCAxNDcuNzE4US0yMjkgMTM2LjAyNi0yMjkgMTEwLjgzNlYtMTEwLjgzNlEtMjI5LTEzNi4wMjYtMjA2LjY4OC0xNDcuNzE4TC0yMi4zMTItMjQ0LjMzUTAtMjU2LjAyMiAyMi4zMTItMjQ0LjMzWk04Ljk2NC05OC4xNTkgODMuMDM2LTU5LjM0NVE5Mi01NC42NDggOTItNDQuNTI4VjQ0LjUyOFE5MiA1NC42NDggODMuMDM2IDU5LjM0NUw4Ljk2NCA5OC4xNTlRMCAxMDIuODU2LTguOTY0IDk4LjE1OUwtODMuMDM2IDU5LjM0NVEtOTIgNTQuNjQ4LTkyIDQ0LjUyOFYtNDQuNTI4US05Mi01NC42NDgtODMuMDM2LTU5LjM0NUwtOC45NjQtOTguMTU5UTAtMTAyLjg1NiA4Ljk2NC05OC4xNTlaIiBjbGlwLXJ1bGU9ImV2ZW5vZGQiLz48L2NsaXBQYXRoPjxyYWRpYWxHcmFkaWVudCBpZD0iZlRvcCIgZ3JhZGllbnRVbml0cz0idXNlclNwYWNlT25Vc2UiIGN4PSIwIiBjeT0iLTI1NiIgcj0iMzAwIj48c3RvcCBvZmZzZXQ9IjAiIHN0b3AtY29sb3I9IiMzQUE2RkYiLz48c3RvcCBvZmZzZXQ9Ii41IiBzdG9wLWNvbG9yPSIjMzM5MUY3Ii8+PHN0b3Agb2Zmc2V0PSIxIiBzdG9wLWNvbG9yPSIjMkU2QkU1Ii8+PC9yYWRpYWxHcmFkaWVudD48cmFkaWFsR3JhZGllbnQgaWQ9ImZMZWZ0IiBncmFkaWVudFVuaXRzPSJ1c2VyU3BhY2VPblVzZSIgY3g9Ii0yMjkiIGN5PSIxMzYiIHI9IjMwMCI+PHN0b3Agb2Zmc2V0PSIwIiBzdG9wLWNvbG9yPSIjMzU4M0ZGIi8+PHN0b3Agb2Zmc2V0PSIuNSIgc3RvcC1jb2xvcj0iIzJGNzFFQiIvPjxzdG9wIG9mZnNldD0iMSIgc3RvcC1jb2xvcj0iIzJENjZERiIvPjwvcmFkaWFsR3JhZGllbnQ+PHJhZGlhbEdyYWRpZW50IGlkPSJmUmlnaHQiIGdyYWRpZW50VW5pdHM9InVzZXJTcGFjZU9uVXNlIiBjeD0iMjI5IiBjeT0iMTM2IiByPSIzMDAiPjxzdG9wIG9mZnNldD0iMCIgc3RvcC1jb2xvcj0iIzM0ODJGRiIvPjxzdG9wIG9mZnNldD0iLjUiIHN0b3AtY29sb3I9IiMyRjZGRTkiLz48c3RvcCBvZmZzZXQ9IjEiIHN0b3AtY29sb3I9IiMyQzY0REIiLz48L3JhZGlhbEdyYWRpZW50PjxsaW5lYXJHcmFkaWVudCBpZD0ibmF2eSIgZ3JhZGllbnRVbml0cz0idXNlclNwYWNlT25Vc2UiIHgxPSIwIiB5MT0iLTE1NSIgeDI9IjAiIHkyPSIxNTUiPjxzdG9wIG9mZnNldD0iMCIgc3RvcC1jb2xvcj0iIzJDNEE5MyIvPjxzdG9wIG9mZnNldD0iMSIgc3RvcC1jb2xvcj0iIzJGNTM5QiIvPjwvbGluZWFyR3JhZGllbnQ+PC9kZWZzPjxnIHRyYW5zZm9ybT0idHJhbnNsYXRlKDM0MCAzNDApIj48ZyBjbGlwLXBhdGg9InVybCgjY2xpcCkiPjxwYXRoIGQ9Ik0wLTI1NiAyMjktMTM2IDAgMC0yMjktMTM2WiIgZmlsbD0idXJsKCNmVG9wKSIvPjxwYXRoIGQ9Ik0tMjI5LTEzNiAwIDBWMjU2TC0yMjkgMTM2WiIgZmlsbD0idXJsKCNmTGVmdCkiLz48cGF0aCBkPSJNMjI5LTEzNlYxMzZMMCAyNTZWMFoiIGZpbGw9InVybCgjZlJpZ2h0KSIvPjx1c2UgaHJlZj0iI2giIHRyYW5zZm9ybT0ic2NhbGUoMTM2KSIgZmlsbD0idXJsKCNuYXZ5KSIvPjx1c2UgaHJlZj0iI2giIHRyYW5zZm9ybT0ic2NhbGUoOTIpIiBmaWxsPSIjRTlGM0ZGIi8+PHBhdGggZD0iTTAgMC0yMjktMTM2TTAgMCAyMjktMTM2TTAgMFYyNTYiIGNsaXAtcGF0aD0idXJsKCNyaW5nKSIgc3Ryb2tlPSIjMkE1RkQwIiBzdHJva2Utb3BhY2l0eT0iLjM1IiBzdHJva2Utd2lkdGg9IjIuNSIgZmlsbD0ibm9uZSIvPjwvZz48L2c+PC9zdmc+)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-brightgreen.svg?logo=android)

> [!IMPORTANT]
>
> **零中转服务器**：本项目是一个**纯客户端应用**，**不设立、不运营、不持有任何用于存储、托管或分发第三方应用安装包的服务器**。
>
> **数据源直连**：应用内展示的所有应用信息、元数据、图标截图、评论以及 APK 安装包/增量差分补丁，**全部直接获取自对应应用源**。
>
> **原包与安全**：客户端不对提供的任何应用进行二次打包、注入或篡改；增量更新（差分补丁）均在用户本地与已安装的原版 APK 完成合成。
>
> **版权与合规**：所有应用、图标、商标等的版权均归各自原厂商/开发者所有。用户需自行判断应用的合法性，并遵守应用源的服务条款与版权规范。

## 目录

- [特性概览](#特性概览)
- [支持的应用源](#支持的应用源)
- [商店链接识别](#商店链接识别)
- [安装方式与安装器](#安装方式与安装器)
- [编译与开发](#编译与开发)
  - [环境要求](#环境要求)
  - [常用命令](#常用命令)
- [开源引用](#开源引用)
- [免责声明](#免责声明)

## 特性概览

- **多源聚合与自由定制**：支持独立为「搜索来源」、「更新来源」以及「分区来源」指定不同的商店源。
- **游戏/应用分区浏览**：小米官方细分类、TapTap 榜单（热门/新品/热卖）、华为应用榜与游戏榜、OPPO 服务端动态分类，支持下拉刷新。
- **外观与主题**：深浅色模式、Monet 取色、模糊效果、预测性返回动画。
- **增量更新**：内置多套差分算法还原引擎，可用时下载补丁包并于本地合成为完整 APK。
- **安装器支持**：支持系统标准 PackageInstaller、Shizuku/Dhizuku 静默安装、Root 静默安装以及第三方安装器交接。
- **结果净化**：按来源能力标记并过滤广告推广、快应用与预约项（小米/vivo/OPPO/荣耀/华为）。
- **历史版本回退**：接入豌豆荚历史库，支持按版本追溯并下载历史版本 APK。
- **已安装应用管理**：区分用户应用与系统应用，支持按名称/包名/安装包大小/首次安装/最后更新排序及逆序；应用详情与列表中可点击复制名称/包名/版本。
- **批量更新与下载管理**：更新页底部整行按钮发起全部更新，实时显示进度与完成数，可随时暂停/恢复；下载页展示实时速度与下载大小，支持全部暂停/继续。
- **后台更新检查**：可配置检查间隔，发现新版本时通过通知提醒。
- **应用自更新**：启动时及「关于」页检查 GitHub 最新版，可走 gh-proxy 加速下载。
- **设备指纹与机型模拟**：内置预设及自定义 `MarketProfile`（机型、Android 版本、SDK、分辨率、区域等），解决特定厂商或生态专属应用不可见问题。
- **通知**：支持小米 HyperOS 超级岛、实时动态通知。
- **多语言**：支持简体中文、繁体中文（台湾/香港）、English。

## 支持的应用源

| 应用源                     |     标识     | 搜索/详情 | 更新检查 | 增量更新 | 历史版本 |     分区浏览     | 真实评论 | 过滤净化 |
|:---------------------------|:------------:|:---------:|:--------:|:--------:|:--------:|:----------------:|:--------:|:--------:|
| **小米应用商店** (Xiaomi)  |   `xiaomi`   |    ✅     |    ✅    |    ✅    |    ❌    |   ✅ (细分类)    |    ✅    |    ✅    |
| **OPPO 软件商店** (OPPO)   |    `oppo`    |    ✅     |    ✅    |    ✅    |    ❌    |  ✅ (动态大类)   |    ✅    |    ✅    |
| **vivo 应用商店** (vivo)   |    `vivo`    |    ✅     |    ✅    |    ✅    |    ❌    |        ❌        |    ❌    |    ✅    |
| **华为应用市场** (Huawei)  |   `huawei`   |    ✅     |    ✅    |    ✅    |    ❌    | ✅ (应用/游戏榜) |    ❌    |    ✅    |
| **荣耀应用市场** (Honor)   |   `honor`    |    ✅     |    ✅    |    ✅    |    ❌    |        ❌        |    ❌    |    ✅    |
| **三星应用商店** (Samsung) |  `samsung`   |    ✅     |    ✅    |    ❌    |    ❌    |        ❌        |    ❌    |    —     |
| **应用宝** (Tencent)       |  `tencent`   |    ✅     |    ✅    |    ❌    |    ❌    |        ❌        |    ❌    |    —     |
| **豌豆荚** (Wandoujia)     | `wandoujia`  |    ✅     |    ❌    |    ❌    |    ✅    |        ❌        |    ❌    |    —     |
| **酷安** (CoolApk)         |  `coolapk`   |    ✅     |    ❌    |    ❌    |    ❌    | ✅ (应用/游戏榜) |    ❌    |    —     |
| **F-Droid** (开源镜像源)   |   `fdroid`   |    ✅     |    ❌    |    ❌    |    ❌    |        ❌        |    ❌    |    —     |
| **Google Play** (实验性)   | `googleplay` |    ✅     |    ✅    |    ❌    |    ❌    |        ❌        |    ❌    |    —     |
| **7723 游戏盒** (7723)     |    `7723`    |    ✅     |    ❌    |    ❌    |    ❌    |        ❌        |    ❌    |    —     |
| **TapTap**                 |   `taptap`   |    ✅     |    ✅    |    ✅    |    ❌    |  ✅ (仅游戏榜)   |    ❌    |    —     |

> 注：更新来源只能选声明了「更新检查」的来源；豌豆荚/7723/F-Droid 无原生批量更新元数据协议，不作为更新来源。
> F-Droid 的更新检查在本地比对镜像索引，且仅推荐签名与本机已装版本一致的更新（F-Droid 会给 APK 重新签名）。
> 分区浏览（「游戏」「应用」页）无原生接口的来源会自动回退到小米官方分类。

### Google Play 与 Aurora 镜像 API

Google Play 来源**不登录任何 Google 账号**，而是通过 **Aurora（极光）提供的镜像 API**（[auroraoss.com](https://auroraoss.com)）匿名换取会话令牌，再用该令牌访问 Google Play 的搜索、详情与下载接口：

- 令牌发放服务由 Aurora 运营，本项目与 Aurora、Google 均无关联。
- 该服务不可用或被限制时，Google Play 来源会随之不可用，这是预期行为。
- 匿名会话无法下载付费应用，也不支持评论、历史版本与分区浏览。
- 设备资料默认模拟 Pixel 10 Pro（arm64，Android 16）。
- 该来源为实验性功能，协议部分为独立实现，尚未经过充分的真实环境验证。

### F-Droid 镜像源

为了解决国内网络访问官方 F-Droid 缓慢或受限的问题，AppMarket 的 F-Droid 来源**默认使用国内优质镜像源**下载 APK 与中继数据，并在客户端「我的 - 应用来源」页中提供可视化切换：

- **南京大学开源镜像站 (NJU)**：`https://mirror.nju.edu.cn/fdroid/repo`（默认推荐，CDN 加速支持）
- **清华大学开源软件镜像站 (TUNA)**：`https://mirrors.tuna.tsinghua.edu.cn/fdroid/repo`（权威稳定同步源）
- **F-Droid 官方源**：`https://f-droid.org/repo`（需可直连官网）

下载的 APK 会按索引中的 SHA-256 校验。

## 商店链接识别

AppMarket 能解析各家应用商店的应用详情链接，并在应用内打开对应详情页，有两个入口：

- **系统链接**（Android）：在浏览器、聊天软件中点击商店链接，可选择用 AppMarket 打开。
- **分享**：应用详情页右上角 ⋮ 菜单的「分享」，内容为「应用名 + 统一格式链接」，拉起系统分享面板。

**统一格式**：`appmarket://details?id=<包名>&source=<来源标识>`；TapTap 另带 `appId=<站内 id>`。来源标识见上表。华为应用市场本身使用 `appmarket://details?id=`，因此不带 `source` 时按华为处理，两者相容。

### 可识别的链接

包名取自查询参数（`id`、`packageName`、`pkgName`、`pname`、`package`、`pkg` 等，含 `#` 之后的参数）或路径段（如三星 `/detail/<包名>`、豌豆荚 `/apps/<包名>`）。TapTap 只带站内 id 的链接（`/app/<id>`）也可打开。

| 来源               | scheme                                        | 网页域名                                                                      |
|:-------------------|:----------------------------------------------|:------------------------------------------------------------------------------|
| 统一格式           | `appmarket://`                                | —                                                                             |
| 小米               | `mimarket://`                                 | `app.mi.com`、`app.xiaomi.com`                                                |
| 华为               | `hiapp://`、`hwmarket://`                     | `appgallery.huawei.com`、`appgallery.cloud.huawei.com`、`appstore.huawei.com` |
| vivo               | `vivomarket://`                               | `vivo.com.cn`、`vivo.com`                                                     |
| OPPO               | `oppomarket://`、`heytapmarket://`、`oaps://` | `heytap.com`、`oppomobile.com`、`heytapmobi.com`                              |
| 荣耀               | `honormarket://`、`hnappmarket://`            | `hihonor.com`、`honor.com`                                                    |
| 三星               | `samsungapps://`                              | `galaxystore.samsung.com`、`apps.samsung.com`                                 |
| TapTap             | `taptap://`                                   | `taptap.cn`、`taptap.com`、`taptap.io`                                        |
| 豌豆荚             | `wandoujia://`                                | `wandoujia.com`                                                               |
| 酷安               | `coolmarket://`                               | `coolapk.com`                                                                 |
| 其他（无对应来源） | `market://`                                   | `play.google.com`、`market.android.com`                                       |

华为分享链接常只带 `C` 开头的应用 id（如 `appgallery.huawei.com/app/C100404489`），同样可以识别，打开时按站内 id 直接加载详情。只有域名匹配、但链接里既没有包名也取不到站内 id 的链接不会被识别。

### 打开到哪个来源

- 小米、华为、荣耀、TapTap、酷安：仅凭包名即可加载详情，在链接指明的来源中打开；华为、TapTap 只带站内 id 时也可打开。
- vivo、OPPO、三星、豌豆荚：仅凭包名查不到详情，改由小米打开（TapTap 带站内 id 时除外）。
- Google Play、通用 `market://`：无对应来源，由小米打开。

### 系统打开方式（Android）

`AndroidManifest.xml` 声明的范围是上表的子集：

- **scheme**：`market`、`mimarket`（详情/搜索）；`appmarket`、`hiapp`、`hwmarket`、`vivomarket`、`oppomarket`、`heytapmarket`、`oaps`、`honormarket`、`hnappmarket`、`samsungapps`、`taptap`、`wandoujia`（不限 host）。
- **网页**（按路径前缀限定，不接管整站）：

  | 域名                                                   | 路径前缀              |
  | :----------------------------------------------------- | :-------------------- |
  | `m.app.mi.com`                                         | `/details`            |
  | `app.xiaomi.com`                                       | `/`                   |
  | `appgallery.huawei.com`、`appgallery.cloud.huawei.com` | `/appDetail`          |
  | `h5.appstore.vivo.com.cn`                              | `/`                   |
  | `galaxystore.samsung.com`                              | `/detail`             |
  | `www.wandoujia.com`                                    | `/apps`               |
  | `www.taptap.cn`、`www.taptap.com`                      | `/app`                |
  | `play.google.com`                                      | `/store/apps/details` |
  | `www.coolapk.com`                                      | `/apk`                |

## 安装方式与安装器

1. **标准安装 (Standard)**：
   - 调用系统原生 `PackageInstaller` 确认界面。
   - 兼容性最佳，无需任何特殊权限，开箱即用。
2. **Shizuku 静默安装 (Shizuku)**：
   - 借助 [Shizuku](https://shizuku.rikka.app/) 服务免 Root 静默安装。
   - 无需手动点击系统安装弹窗，后台静默无感完成更新与安装。
3. **Dhizuku 静默安装 (Dhizuku)**：
   - 借助 [Dhizuku](https://github.com/iamr0s/Dhizuku-API) 服务免 Root 静默安装。
   - 需要 Dhizuku 正在运行且已授权给 AppMarket。
4. **Root 静默安装 (Root)**：
   - 适用于已获取 Root 权限（KernelSU/Magisk/APatch）的设备。
   - 直接通过底层特权指令高速完成静默安装。
5. **第三方包安装器 (Third-party)**：
   - 支持自定义交接给系统内其他第三方安装器或分发应用处理。

选择 Shizuku、Dhizuku 或 Root 时，可在安装设置中开启**自动回退**：当特权安装方式不可用（服务未运行/权限被拒/Root 不可用）时，改用系统标准安装或指定第三方安装器完成本次安装，不会改动已保存的主安装方式。可选「关闭/系统标准安装/指定第三方安装器」。

## 编译与开发

### 环境要求

- **JDK 21** 或更高版本
- **Android SDK**
- **Gradle**（推荐使用项目自带的 Gradle Wrapper）

### 常用命令

```bash
# 编译 Kotlin 源码
./gradlew compileDebugKotlin

# 构建 Android Debug APK
./gradlew assembleDebug

# 构建 Android Release APK
./gradlew assembleRelease
```

## 开源引用

- [Jetpack Compose](https://developer.android.com/develop/ui/compose) - Android 声明式 UI 框架
- [Miuix](https://github.com/compose-miuix-ui/miuix) - 遵循 MIUI/HyperOS 设计风格的 Compose UI 库
- [Ktor](https://github.com/ktorio/ktor) - 现代化异步多平台 HTTP 客户端
- [Koin](https://github.com/InsertKoinIO/koin) - 轻量级依赖注入框架
- [Coil](https://github.com/coil-kt/coil) - 异步图片加载库
- [Shizuku](https://github.com/RikkaApps/Shizuku) - Android 系统级 API 免 Root 调用框架
- [Dhizuku-API](https://github.com/iamr0s/Dhizuku-API) - 免 Root 静默安装后端
- [HiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) - Android 非公开 API 限制绕过方案
- [HDiffPatch](https://github.com/sisong/HDiffPatch) - 高性能差分与补丁还原库
- [Aurora Store](https://auroraoss.com) - Google Play 匿名会话令牌由其提供的镜像 API 发放

## 免责声明

1. **用途限制**：本项目仅供技术研究学习及交流使用，严禁用于任何商业用途或非法牟利行为。
2. **商标与版权**：文中提及的 Xiaomi、vivo、OPPO、Honor、Huawei、Samsung、TapTap、豌豆荚、应用宝等商标及产品名称，其商标权与著作权均归其合法所有者所有。

## 开源许可

本项目基于 [Apache License 2.0](LICENSE) 许可证开源。
Copyright © 2026 Neko Beillc (HSSkyBoy) & AppMarket contributors.

