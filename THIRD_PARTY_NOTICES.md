# 第三方许可声明

本仓库内置了以下第三方开源项目的源码。其著作权归各自作者所有，并按各自许可证使用与再分发。许可证全文见 [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt)。

## 1. SoftGlass

- **上游**：HaoZai000/softglass（`third_party/SoftGlass-main`）
- **许可**：Apache License 2.0
- **用途**：柔光玻璃渲染引擎与 G2 连续圆角，通过 Gradle 复合构建只读引用，源码零改动。

## 1b. NexioUI

- **上游**：HaoZai000/NexioUI（`third_party/NexioUI-main`）
- **许可**：Apache License 2.0
- **用途**：`My/设置` 页面与全部设置组件（SearchBar、Card、ArrowPreference、SwitchPreference、OptionDropdownMenu、CollapsibleTopAppBar 等），通过 Gradle 复合构建只读引用，源码零改动。

## 2. miuix

- **上游**：compose-miuix-ui/miuix
- **许可**：Apache License 2.0
- **用途**：Compose 组件库，源码内置于 `miuix/`
- **改动**：作为 fork 内置，各源文件头部保留了 `Copyright ... compose-miuix-ui contributors` 与 `SPDX-License-Identifier: Apache-2.0` 声明。

## 3. Nexio（界面参考）

- **性质**：第三方应用，非开源项目，权利归原权利人所有
- **范围**：本仓库界面层的配色、圆角、动效参数及部分组件结构参考其 1.7.0 / 2.0.1 版本的界面表现整理；保留 `com.haooz.chedule` 包名以便逐条对照
- **说明**：本仓库不包含 Nexio 的原始代码仓库或安装包，不对其内容主张任何权利。相关权利问题请通过 issue 联系，我们将及时处理。详见 [免责声明](DISCLAIMER.md)。

## 4. 平台图标

`app/src/main/res/drawable-nodpi/ic_*.png` 中各电商平台图标取自对应平台公开可见的标识资源，仅用于标识跳转目标，权利归各自权利人所有。

## 5. 构建依赖

Gradle、Android Gradle Plugin、Kotlin、Jetpack Compose 等仅在构建期使用，按各自许可证分发；其源码不包含在本仓库中。

---

如需完整许可证原文，请查阅 [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt)。
