# 墨云天气 · 鸿蒙版（HarmonyOS NEXT）

Android 版（`com.moyun.weather.dlam`）的 1:1 复刻迁移，源码级同源，不使用厂商场景包。

## 目录

```
harmony/
├── AppScope/                       应用级配置
├── entry/src/main/
│   ├── ets/
│   │   ├── entryability/           入口 Ability（沉浸式全屏）
│   │   ├── pages/                  Index / CityManage / Settings / About
│   │   ├── render/SkyAtmosphere.ets 六主题大气渲染器（Canvas 2D）
│   │   ├── service/                天气服务 / 偏好 / 每日播报
│   │   ├── widget/WeatherCard.ets  桌面卡片
│   │   └── formability/            卡片刷新 Ability
│   └── resources/                  字符串、颜色、页面与卡片配置
└── build-profile.json5
```

## 与 Android 版对应关系

| Android | HarmonyOS |
|---|---|
| `SkyAtmosphereRenderer` / `SkyAtmosphereView` | `render/SkyAtmosphere.ets`（Canvas 2D，同一套配色与分层） |
| `MainActivity` + `WeatherFragment` | `pages/Index.ets`（背景 Canvas + 逐时/多日/空气/AI/观景卡片） |
| `CityManageActivity` | `pages/CityManage.ets` |
| `SettingsActivity` | `pages/Settings.ets`（六主题、动态背景、玻璃底栏） |
| `AboutActivity` | `pages/About.ets`（无品牌词） |
| 和风天气服务 + 缓存 | `service/WeatherService.ets`（令牌混淆内置，失败读缓存） |
| `DailyBriefing` / `SolarCalculator` / `OutfitPainter` | `service/DailyBriefing.ets`（抬头、行动建议、穿搭、霞光窗口） |
| `WidgetSceneEngine` / 桌面卡片 | `widget/WeatherCard.ets` + `formability/WeatherFormAbility.ets` |
| 每日 7:00 推送 | 卡片定时刷新 07:00，后续接入后台代理提醒 |

## 主题

六主题固定为：墨韵、星云、流光、晨曦、暮霭、朝霞。
每个主题有独立配色与形态，暮霭严格保持灰调厚云、不画日月。

## 构建

用 DevEco Studio 打开 `harmony/`，选择 `entry` 模块直接 Build HAP。
本仓库按用户要求只提交源码，不做签名、不附带构建产物。
