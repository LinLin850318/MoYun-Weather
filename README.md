<div align="center">

# 墨云天气 MoYun Weather

**墨染天际，云知冷暖**

一款纯净、可扩展的多源天气客户端（Android）

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![MinSdk](https://img.shields.io/badge/minSdk-24-6DB33F)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202025.12-4285F4?logo=jetpackcompose&logoColor=white)
![Version](https://img.shields.io/badge/version-1.9.70-blue)
![License](https://img.shields.io/badge/License-Apache--2.0-green)

</div>

---

## 简介

**墨云天气（MoYun Weather）** 是一款面向 Android 平台的多天气数据源客户端，参考主流天气应用的交互并扩展更多天气能力。应用本身不内置任何天气数据，所有天气数据均来自用户自行选择并配置的服务提供商（彩云天气、和风天气、墨迹天气、中国气象局或其它国内外主流天气服务）。

应用提供三套风格迥异的界面主题、可自由调节透明度的悬浮底拦、完整的运行日志与崩溃收集，以及离线缓存能力。

## 功能特性

- 多天气数据源，一键切换：
  - 彩云天气
  - 和风天气
  - 墨迹天气
  - 中国气象局
  - 自定义服务（用户自行填写 API Key / BaseUrl）
- 完整天气信息：
  - 实况天气（温度、体感、风向风力、湿度、气压、能见度、云量等）
  - 逐小时预报
  - 多日预报（最高/最低温、昼夜天气、风力）
  - 空气质量（AQI、污染物浓度、等级）
  - 生活指数（穿衣、紫外线、运动、洗车等）
  - 分钟级降水
  - 气象预警通知
  - 日出日落与月相
- 三套 UI 主题（关于页面个性化设置中随时切换）：
  - **清爽蓝白**：蓝白渐变、清爽通透
  - **实况通知**：深色通知卡风格
  - **BiliPai 原生**：Material 设计、粉色点缀
- 悬浮底拦（天气 / 详情 / 功能 / 关于），透明度自由调节
- 首次启动引导：权限申请 + 数据源选择与 API 配置
- 通知栏天气提醒与气象预警推送
- **紧急天气预警**：预警列表页 + 详情页，展示等级 / 发布与失效时间 / 详情
- **上岛通知**：高重要性专属渠道，Heads-up 横幅 + 锁屏 + 全屏意图跳详情；识别主流厂商系统并引导开启系统悬浮通知，无公开胶囊 API 处用高优先级通知兜底
- 预警数据源：国家 / 省市气象局预警信号；ICL 地震预警、中国地震台网已预留数据模型与推送通道
- 完整运行日志（生命周期、网络、权限、错误），支持导出
- 崩溃报告本地化收集
- 无网络自动恢复最近一次天气缓存（离线可看）
- Android 13+ 单色主题图标（Themed Icon）支持

## 系统要求

- Android 7.0（API 24）及以上
- 需要定位权限（获取当地天气）
- 需要通知权限（天气提醒与预警）
- 需要网络权限（拉取天气数据）

## 技术架构

- **语言**：Kotlin + 协程
- **UI**：View 体系 + Jetpack Compose 混合
- **架构**：MVVM（ViewModel + Repository）
- **数据解析**：Gson
- **本地存储**：MMKV（偏好）+ LitePal（数据库 / 离线缓存）

## 开源依赖

本项目的诞生离不开以下优秀开源项目（按 Apache-2.0 / MIT / BSD 许可使用）：

| 开源库 | 说明 | 仓库 |
| --- | --- | --- |
| ACRA | Android 崩溃报告 | [ACRA/acra](https://github.com/ACRA/acra) |
| XXPermissions | Android 权限请求框架 | [getActivity/XXPermissions](https://github.com/getActivity/XXPermissions) |
| AndroidUtilCode | Android 工具集合 | [Blankj/AndroidUtilCode](https://github.com/Blankj/AndroidUtilCode) |
| LitePal | Android 数据库 ORM | [guolindev/LitePal](https://github.com/guolindev/LitePal) |
| MMKV | 高性能键值存储 | [Tencent/MMKV](https://github.com/Tencent/MMKV) |
| AndroidX | Jetpack 组件库 | [androidx/androidx](https://github.com/androidx/androidx) |
| Net | 协程网络框架 | [liangjingkanji/Net](https://github.com/liangjingkanji/Net) |
| OkHttp | HTTP 客户端 | [square/okhttp](https://square/okhttp) |
| Shapes | iOS 连续曲率形状 | [Kyant0/Shapes](https://github.com/Kyant0/Shapes) |
| AndroidLiquidGlass | 液态玻璃效果 | [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) |
| MaterialKolor | 动态 Material 取色 | [jordond/MaterialKolor](https://github.com/jordond/MaterialKolor) |
| Material Components | Material Design 组件 | [material-components/material-components-android](https://github.com/material-components/material-components-android) |

> UI 风格参考：[jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai) 等开源项目。

## 下载安装

- **Release 页面**：[Gitee Releases](https://gitee.com/Xie-2010/MoYun-Weather/releases)
- APK 使用项目签名证书签名，请认准官方发布渠道。

## 自行构建

```bash
# 克隆项目
git clone https://gitee.com/Xie-2010/MoYun-Weather.git
cd moyun-weather

# 使用 Gradle 构建 Release（需 JDK 17、Android SDK，compileSdk 35）
./gradlew assembleRelease
```

签名信息已在 `app/build.gradle.kts` 中配置（`MOYUN.jks` 位于项目根目录），构建产物位于：

```
app/build/outputs/apk/release/app-release.apk
```

## 数据源配置

首次启动应用时，引导页会依次完成：

1. 申请定位、通知权限；
2. 选择天气服务提供商；
3. 填写对应 API Key（部分服务还需填写 BaseUrl）。

之后也可以随时在 **关于 → 数据与服务 → 数据源管理** 中修改或切换。
各服务的 API Key 请前往对应服务商开放平台自行申请，数据版权归原服务商所有。

## 更新日志

完整更新日志请查看：[CHANGELOG.md](./CHANGELOG.md)

最新版本 **v1.9.70（2026-10-24）**：接入实况通知上岛能力，天气实况（当前天气/温度/预警）启动时推送到系统通知岛；雨滴击打卡片粒子覆盖层、天气仿真振动、程序化天气音效保留。完整更新日志见 [CHANGELOG.md](./CHANGELOG.md)。

## 许可证

本项目采用 **Apache License 2.0** 授权，完整许可证文本见 [LICENSE](./LICENSE)。

```
Copyright 2026 snowy

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

许可范围与例外说明见 [NOTICE](./NOTICE)：

- 厂商适配层代码、原生库与厂商界面素材版权归各自权利人所有，不在本许可授权范围内；
- 第三方开源库遵循各自许可（Apache-2.0 / MIT / BSD），清单见上文「开源依赖」；
- 名称「墨云」「MoYun」及项目标识不随代码许可一并授权。

## 免责声明

- 本应用为免费开源软件，不提供任何天气数据本身；
- 所有天气数据均由用户自行配置的第三方服务提供商返回，其准确性、及时性及数据版权归原服务商所有；
- 因使用本应用或其数据产生的任何直接或间接损失，作者不承担责任。

---

<div align="center">

**墨云天气 MoYun Weather · By snowy 2026**

如果本项目对你有帮助，欢迎 Star ⭐

</div>
