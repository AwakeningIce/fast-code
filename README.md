# 取件快码 · FastCode

把淘宝、拼多多、京东、抖音、快手、得物、闲鱼、菜鸟驿站的「取件码 / 待收货」页面收进一个一键入口的 Android 小工具。

- **纯本地运行**：不联网、不申请任何权限、不收集或上传任何数据。
- **跳转方式**：通过系统标准 Deep Link 交给对应平台客户端打开，本应用不读取平台内内容。
- **当前版本**：`release-1.09`（versionCode 10900）
- **包名**：`com.sunff.fastcode`　**最低系统**：Android 8.0（API 26）

> 使用前请阅读 [免责声明](DISCLAIMER.md)。本应用与淘宝、拼多多、京东、抖音、快手、得物、闲鱼、菜鸟驿站等平台，以及文中提到的 Nexio，均不存在隶属、合作或授权关系。

---

## 功能

### 11 个快捷入口

| 分组 | 入口 |
|---|---|
| 身份码 | 淘宝、拼多多、京东 |
| 待取待收 | 淘宝、拼多多、京东、抖音、快手、得物、**闲鱼**、菜鸟驿站 |

每个入口统一采用「应用内深链 → 备用深链 → 网页」三级兜底：装了对应客户端就唤起客户端，否则退到网页。入口顺序可以在设置里调整。

> 闲鱼没有对外公开「直接跳到待收货列表」的深链，因此该入口打开的是闲鱼客户端，到达后需在「我的 · 我买到的」查看。

### 入口排序

设置 →「入口排序」里，身份码组和待取待收组各自支持拖拽排序，按入口名称持久化到本机。读取时会自动过滤未知项并补齐新增入口。

### 个性化

- 主题模式、Monet 动态取色
- 应用背景：更改 / 清除壁纸、壁纸亮度与模糊调节
- 界面材质：柔光玻璃 / 清透磨砂 / 无材质
- 触感反馈、深色模式

顶栏随页面滚动从大标题收成小标题并渐进模糊；底部是悬浮胶囊导航栏，进入二级页时下滑收起。

### 页面切换

打开设置、入口排序等二级页时，新页面自右滑入，原页面向左让出约四分之一屏宽并压暗、边缘带圆角；返回时反向退回。

---

## 它不是什么

- 不是任何电商平台的官方应用，也不提供交易、支付、物流查询等平台服务。
- 不是抓包、破解或自动化工具，不接管、不修改其他应用的数据。
- 不保证某个入口永远有效——平台改动跳转规则或界面后，入口可能失效。

---

## 构建

需要 JDK 21、Android SDK（compileSdk 37 / build-tools 37.0.0）。仓库自带 Gradle 9.9.0 wrapper。

```bash
# 设置 SDK 路径（二选一）
export ANDROID_HOME=/path/to/android/sdk
# 或新建 local.properties：sdk.dir=/path/to/android/sdk

./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk

./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

**签名**：release 使用正式密钥签名。密钥文件 `signing/fastcode-release.jks` 与密码文件 `signing/signing.properties` 已被 `.gitignore` 排除，不在仓库中。https://github.com/AwakeningIce/fast-code 上下载的 APK 由该密钥签署；自行构建时请在项目根目录的 `signing/` 下放置同名文件即可（需向作者索取）。签名证书 SHA-256：`24:EB:2F:96:F7:79:90:32:A5:4E:C1:FA:F8:71:0D:7C:33:9C:F1:CE:CA:76:EF:E4:B3:B9:7C:B5:EC:4F:1D:A1`。

**构建参数**：`gradle.properties` 里的 `android.builtInKotlin=false`、`android.newDsl=false`、`-Xmx4g` 是必需的，删掉会导致插件冲突或 R8 阶段 OOM。

---

## 项目结构

仓库由三个模块组成：

```
app/          应用本体：入口表、跳转、首页 / 个性化 / 设置 / 入口排序、主题与资源
softglass/    柔光玻璃渲染引擎（源码内置，Apache-2.0）
miuix/        组件库 fork（源码内置，Apache-2.0）
```

应用代码主要位于 `app/src/main/java/com/sunff/fastcode/`（业务入口）与 `app/src/main/java/com/haooz/chedule/`（界面组件层，保留原包名以便与参考实现逐条对照）。

---

## 版本号

单一来源，只改 `app/build.gradle.kts` 顶部的 `appVersionName` 一行：

```
versionName = release-<major>.<minor>
versionCode = major × 10000 + minor × 100
```

例如 `release-1.09` → `10900`，`release-1.10` → `11000`。设置页的「关于 · 版本」直接读取系统 versionName，自动跟随。

---

## 来源与许可

| 内容 | 来源 | 许可 |
|---|---|---|
| `softglass/` | HaoZai000/softglass | Apache-2.0 |
| `miuix/` | compose-miuix-ui/miuix | Apache-2.0 |
| 界面层的配色、圆角、动效参数与部分组件结构 | 参考 Nexio 1.7.0 / 2.0.1 的界面表现整理 | 见 [免责声明](DISCLAIMER.md) |

第三方许可详情见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。本仓库不包含 Nexio 的原始代码仓库或安装包。

---

## 文档

- [DISCLAIMER.md](DISCLAIMER.md) — 免责声明
- [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) — 第三方许可

## 许可证

本仓库自有代码采用 [Apache License 2.0](LICENSE)。内置第三方源码的许可见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

---

## 已知边界

1. 闲鱼无公开订单深链，入口落点是闲鱼客户端首页而非待收货列表。
2. 一级页签切换时顶栏标题直接切换，不跟随页面横移。
3. 玻璃效果依赖 RenderEffect / AGSL，较旧系统会自动降级为无材质。

如有问题，欢迎提 issue。
