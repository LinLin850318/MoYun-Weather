# 更新日志 / Changelog

本项目所有重要变更均会记录在此文件中。

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
并遵循 [语义化版本](https://semver.org/lang/zh-CN/) 规范。

---

## [1.0.5] - 2026-09-19

### 新增

- 接入统一更新检测服务 [MoYun-UpdateService](https://gitee.com/Xie-2010/MoYun-UpdateService)，关于页可一键检查新版本
- 公告系统：重要通知可在关于页查看
- 网盘下载链接统一管理（蓝葵云 / 夸克 / 迅雷），点击自动复制提取码
- 关于页新增「下载渠道」卡片
- AppShare 自动发版脚本（`appshare-publish.sh`）

### 优化

- 桌面图标与实际图标完全一致（自适应图标 + legacy 补齐 + monochrome）
- 更新日志完整记录，AppShore 等第三方应用可识别获取
- 更新检测支持公告展示与多渠道下载引导

### 修复

- 修复桌面图标在某些启动器上显示旧图标的问题

## [1.0.4] - 2026-09-19

### 新增

- 集成 [XXPermissions](https://github.com/getActivity/XXPermissions) 权限申请框架，引导页授权流程更稳定
- 集成 [MMKV](https://github.com/Tencent/MMKV) 高性能键值存储，自动迁移旧版偏好数据
- 集成 [LitePal](https://github.com/guolindev/LitePal) 数据库 ORM，天气数据支持离线缓存，无网络时自动恢复
- 集成 [ACRA](https://github.com/ACRA/acra) 崩溃收集，崩溃报告以 JSON 本地化存储（`files/acra`）
- 集成 [AndroidUtilCode](https://github.com/Blankj/AndroidUtilCode) 工具集（网络状态判断、应用信息等）
- 集成 [Net](https://github.com/liangjingkanji/Net) 协程网络框架，统一 OkHttp 客户端配置
- 集成 [Shapes](https://github.com/Kyant0/Shapes)：iOS 风格连续曲率形状
- 集成 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)：液态玻璃（Backdrop）效果
- 集成 [MaterialKolor](https://github.com/jordond/MaterialKolor)：基于种子色的动态 Material 3 取色
- 新增 Jetpack Compose 支持与「组件实验室」页面

### 修复

- 修复桌面显示应用图标与实际图标不一致的问题

### 优化

- [Material Components](https://github.com/material-components/material-components-android) 升级至 1.13.0，AndroidX 依赖全面更新
- 新增 Android 13+ 单色主题图标（Themed Icon）支持
- 关于页新增完整更新日志，并支持第三方应用（如 AppShore）通过 Manifest meta-data / 资源读取

## [1.0.3] - 2026-09-18

### 新增

- 移植 xinLiu Notebook 日志系统：生命周期、网络、权限、错误全记录
- 新增运行日志查看器，支持日志导出

### 优化

- 关于页改版为 LLPower 卡片风格（蓝色渐变头部 + 图标徽章）

### 修复

- 修复关于页面布局重叠问题
- 修复功能页面开关点击闪退问题

## [1.0.2] - 2026-09-16

### 新增

- 替换为全新应用图标

### 修复

- 修复授予权限后点击下一步直接闪退的问题
- 修复关于页面显示异常问题
- 修复功能页面闪退问题

## [1.0.1] - 2026-09-14

### 修复

- 修复首次申请权限并授权后无法继续下一步的问题
- 优化权限拒绝后的交互提示

## [1.0.0] - 2026-09-12

### 发布

- 首个正式版本
- 多天气数据源：彩云、和风、墨迹、中国气象局及自定义服务
- 用户可自行配置各服务商 API 凭据
- 实况天气、逐小时、多日预报、空气质量、生活指数
- 气象预警、分钟级降水、日出日落与月相
- 三套 UI 主题：OPPO 天气 / 实况通知 / BiliPai 原生
- 悬浮底拦，透明度自由调节
- 首次启动引导：权限申请与数据源配置
- 通知栏天气提醒与气象预警

[1.0.4]: https://gitee.com/Xie-2010/MoYun-Weather/releases/tag/v1.0.4
[1.0.3]: https://gitee.com/Xie-2010/MoYun-Weather/releases/tag/v1.0.3
[1.0.2]: https://gitee.com/Xie-2010/MoYun-Weather/releases/tag/v1.0.2
[1.0.1]: https://gitee.com/Xie-2010/MoYun-Weather/releases/tag/v1.0.1
[1.0.0]: https://gitee.com/Xie-2010/MoYun-Weather/releases/tag/v1.0.0
