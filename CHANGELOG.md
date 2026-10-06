# 更新日志 / Changelog

本项目所有重要变更均会记录在此文件中。

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
并遵循 [语义化版本](https://semver.org/lang/zh-CN/) 规范。

---

## [1.9.33] - 2026-10-06

### 修复
- **修复点击「折线 / 列表」切换后整页显示错乱（严重）**：`WeatherFragment.render()` 作为全量重绘入口，
  此前**未清空 `content` 容器**就逐个 `addView` 追加整棵视图树；而唯一的 `content.removeAllViews()`
  只存在于 `viewModel().state` 状态收集器中。分段开关的点击回调直接调用 `render(data)`、绕过状态流，
  导致每切换一次视图树就完整叠加一遍——城市行、AI 卡片、7 天预报、空气质量、生活指数等全部重复累积，
  视图数量翻倍并持续增长，滚动错乱、内存暴涨。现已让 `render()` 自行清空，成为幂等重绘入口。
- **修复小组件显示与实际天气不对等**：统一各组件的数据来源与刷新时机，
  修正快照字段写入/读取错配（温度、天气文字、AQI、温度区间等），消除「同一城市同一时刻
  实况天气显示 8°晴、另一组件显示 11°阴」这类不一致。
- **修复小组件半透明效果不明显**：背景透明度调整到可明显透出壁纸的程度（对齐参考样式），
  并通过背景明暗梯度 + 文字投影/描边保证白色文字在浅色壁纸上依然清晰可读。
- 移除实况天气组件上的「切换城市」按钮（保留「切换样式」「刷新」），并清理其代码绑定，
  避免空绑定与无效 PendingIntent。

### 优化
- **小组件对齐 OPPO 天气样式**：圆角、层次、字号比例与图标风格参照 OPPO 天气桌面组件调整。

### 说明
- versionCode=125

---

## [1.9.32] - 2026-10-06

### 新增
- **小组件交互按钮升级为「切换城市 + 切换样式 + 刷新」**：此前小组件仅有一个刷新按钮（且用户反馈"没有切换按钮"）。现在全部含按钮位的组件右上角提供三个可点击图标：
  - **切换城市**：循环 `CityManager` 的 [跟随定位] + 已保存城市，点击后立即切换选中城市（城市名即时反馈），并在后台拉取该城市最新天气写回快照后二次刷新；
  - **切换样式**：循环组件卡片样式（经典渐变 / 夜幕深色 / 极简透明），所有组件同步换肤；
  - **刷新**：保留原有一键全量刷新。
- 覆盖组件：实况天气、OPPO 灵动天气卡、实时天气·中/大/小、多日天气、日出日落·中/小、紫外线、气象预警、台风路径、双城对比。

### 优化
- **设置页新增「小组件样式」**（设置 → 个性化设置），与小组件「切换样式」按钮双向同步。
- 新增三套组件底色：`widget_bg_dark_*`（夜幕深色 #E6）与 `widget_bg_min_*`（极简透明 #4D），随天气类型自动匹配。

### 说明
- 1x1「实时天气·胶囊」因尺寸过小不放置按钮；组件预览布局 `widget_compare_preview` 不放置按钮。

---

## [1.9.31] - 2026-10-06

### 修复（v1.9.26 回归，本次彻底修复）
- **大量功能在 release 包中缺失/不可用（直链解析、列表识图切换等「还有更多」）**：根因为 v1.9.26 开启的 AGP 资源收缩（isShrinkResources），把 OPPO 移植 UI 通过 `Resources.getIdentifier` / 按名加载的 layout、menu、values、anim、color、xml 等资源判定为「未被引用」并删除。已**关闭资源收缩**，所有资源随包保留（仅多几 MB，仍远小于 100MB 附件上限），功能完整恢复。
- **更新直链 404**：`UpdateChecker.giteeDirectUrl()` 生成的直链文件名（`MoYunWeather-v{版本}-release.apk`）与实际发行版附件名（`MoYun-Weather-v{版本}-signedRelease.apk`）不符，导致跳转下载 404。已统一为正确命名，本地兜底直链与服务器下发的下载链接一致。

### 变更
- **分发方式调整**：安装包改为 Gitee 发行版「附件」分发，更新仓库不再入库 APK（避免源码压缩包撑爆附件配额）。

---

## [1.9.30] - 2026-10-06

### 修复
- **小组件显示异常（真根因）**：随天气动画帧 `w_*_frame*.xml` 的整卡渐变底图层被误删，仅剩云/雨/雪装饰椭圆；这些小图元在 `fitXY` 下被拉伸铺满整卡，叠成近不透明的巨型白块遮住内容（如图「墨尔本 17° 多云」卡片）。现已从 v1.9.18 恢复每帧的整卡渐变底 + 圆角，装饰回到原尺寸，动画帧重新成为完整卡片。
- **小组件半透明效果恢复**：整卡渐变底与静态兜底底图统一改为半透明（`#CC` / OPPO 卡 `#E6`），桌面壁纸可透出，恢复玻璃通透观感。
- **动画层缩放回归**：`widget_anim` / `oppo_anim` 曾被误改为 `fitEnd`（装饰缩到右下角），已全部还原为 `fitXY` 铺满卡片。
- **关闭动态背景后的白天问题**：总开关关闭时不再塌成固定深色平涂，改为保留一张「随时间/天气变化」的静态天空（Canvas 静态模式，不跑粒子动画），白天呈现白天天空、夜晚呈现夜空。
- **全息风格路由**：新增「全息天气动效」背景在 Canvas 渲染器实现，强制走 Canvas（忽略 GL 引擎开关），避免被 GL 视图遮盖不显示。

### 新增
- **全息天气动效（新背景风格）**：OPPO 风格全息覆盖层——缓慢漂移的青/紫/品红极光光斑 + 竖向扫描线 + 虹彩斜带，叠加于风格化高饱和天空；在「关于 → 背景风格」中新增「全息天气动效（新，OPPO 极光扫描）」选项。
- **果冻液态底栏（液态玻璃样式）**：选中胶囊指示器以 OvershootInterpolator 弹性位移，落位带过冲回弹（液态Q弹），并有一道高光沿指示器表面循环扫过（滑动时光效）。

### 构建
- 版本号 1.9.29 → **1.9.30**（versionCode 121 → 122）；MoYun 证书 V2+V3 签名，R8 压缩。

---

## [1.9.29] - 2026-10-05

### 修复
- **打开即闪退（真根因）**：`DailyCurveView` 的 `setShadowLayer(..., 0x88FFFFFF)` 字面量 2281701375 超出 Int 上限，Kotlin 推断为 `Long`，命中 API 29+ 的 `@ColorLong` 重载，被解析出非法色彩空间 ID 63 → `IllegalArgumentException: Invalid ID: 63`，首帧渲染崩溃。三处阴影颜色改用 `Color.argb(a, r, g, b)` 返回确定 `Int`。
- **渲染兜底**：`WeatherFragment` 曲线视图构建改为 `runCatching`，异常时只跳过曲线，不影响整页渲染与进程存活。

---

## [1.9.28] - 2026-10-05

### 修复
- **v1.9.27 打开即闪退**：云层 GLSL 着色器 `vec4[varInt]` 动态索引在部分 Mali/Adreno 驱动触发原生 GPU fault（SIGSEGV），ACRA 只收集 Java 异常导致无日志秒退；改为常量索引 + flat float。
- **GL 崩溃自愈兜底**：新增 `glCrashedLastTime` / `weatherGlBroken` 持久化标记、GL 生命周期 try/catch、Application 启动自愈检查、全局渲染线程崩溃看门狗；下次启动自动降级 Canvas，首帧成功后自动恢复。
- **天气组件卡片显示错误**：晴天 OPPO 风格卡片错误叠加多云白云层动画，已单独映射到 `widget_sunny_anim`。

### 构建
- 版本号 1.9.27 → **1.9.28**（versionCode 119 → 120）；MoYun 证书 V2+V3 签名，R8 压缩。

## [1.9.25] - 2026-10-05

### 修复
- **实时活动通知有通道但无上岛卡片**：补齐 `WeatherLiveUpdateService` 与 `LiveUpdateEngine` 推送通知缺失的厂商上岛元数据（`oplus_fluidcloud_*` / `miui_superisland_*` / `vivo_atomnotification_*` / `honor_capsule_*` / `huawei_dynamicisland_*` / `samsung_island_*` 等），此前只写通用回退键导致厂商服务判为字段不全而丢弃，现统一复用 `IslandNotificationHelper` 全量厂商上岛键，高优先级实时通知可被 ColorOS / 小米 / vivo / 荣耀等渲染为灵动岛 / 流体云卡片。

### 变更
- **设备统计上报接入墨云统计服务**：上报端点指向 MoYun-UpdateService/stats（修正此前未命中白名单的 `app` 标识为 `moyun-weather`）；改为每次启动强制上报一次匿名设备信息（设备标识符 / 型号 / 厂商 / 系统版本 / 安卓版本 / APP 版本），不再提供关闭开关，采集项已在隐私政策与首启告知中披露。
- **首启新增隐私告知与隐私政策查看入口**。

### 构建
- 版本号 1.9.18 → **1.9.25**（versionCode 110 → 117）；MoYun 证书 V2+V3 签名，R8 压缩。

---

## [1.9.18] - 2026-10-03

### 新增
- **自然天气背景**：严格对照 OPPO ColorOS 天气参考视频逐帧还原，新增 `NaturalWeatherBackground`：
  天空按天气 + 时段（日出/白昼/黄昏/夜间）平滑渐变；体积感蓬松云朵缓慢漂移；太阳径向光晕与
  镜头光斑、月亮光晕与月海；夜间闪烁繁星、滚动时弧形星轨；雨/雪/雷/雾/霾真实粒子；
  与经典/OPPO/小米风格并列，在「关于 - 背景风格」可切换，现有效果全部保留。
- 多日天气列表/曲线双排版、天气分享、生活指数水平轮播、约 150 个国际城市搜索。

### 修复
- 二级页面动态背景与主页面统一；左右滑动切换城市、已添加城市删除、更新弹窗 Gitee 直链；
  小组件背景随天气变化并统一刷新。

### 构建
- 签名为 **V1 + V2 + V3**；versionCode=110；R8 压缩。

---

## [1.9.11] - 2026-10-02

### 新增
- **多日天气列表/曲线双排版**：多日板块右上角新增「折线 / 列表」分段切换，
  新增 `DailyCurveView`（Catmull-Rom 转三次贝塞尔，最高/最低温双平滑曲线 + 区间填充 +
  天气图标与日期标注），选择持久化保存。
- **天气分享功能**：新增「分享天气」页，按天气+时段生成竖版分享卡片（曲线/列表两种样式，
  页面内滑动切换、圆点指示），支持保存至相册与系统分享（FileProvider）。
- **生活指数水平轮播**：生活指数与生活服务合并为整页滑动卡片轮播（仿 OPPO 天气，
  含圆点指示器），新增 8 个生活矢量图标。
- **国际城市搜索**：内置约 150 个世界城市（六大洲，中/英文名+国家+坐标），
  补齐国外城市列表，选中后按坐标拉取天气。

### 修复
- **二级页面 UI 统一**：`BaseActivity` 重写 `setContentView`，动态背景开启时自动为所有
  继承它的页面注入与主界面同源的动态天气背景（业务内容根置透明），消除各二级页 UI 错乱；
  ComposeView 自动跳过避免重复包裹。
- **城市管理**：删除按钮加大热区并仅在添加模式显示；修复左右滑动切换城市、已添加城市删除。
- **更新检测弹窗链接**：统一发行版标签（`v{版本号}`）与安装包命名
  （`MoYunWeather-v{版本号}-release.apk`），确保 Gitee 直链随版本可访问。
- **小组件**：背景随天气变化（静态天空底图 + 动画层），统一 `WidgetRefresher` 刷新并由
  AlarmManager 每 20 分钟兜底。

### 构建
- 签名改为 **V1 + V2 + V3** 同时启用；versionCode=103；R8 压缩。

---

## [1.9.10] - 2026-10-01

### 修复
- **城市选择与添加城市是同一页面**：`CityManageActivity` 现分两种入口模式——
  「选择城市」（默认，只列出已收藏城市 + 跟随定位，点按即切换，无搜索框）与
  「添加城市」（搜索框 + 结果列表 + 我的城市可删除）；城市切换 BottomSheet 与「功能」页各自指向正确入口。
- **城市页面 UI**：选择页去掉与「添加」重复的搜索框、明确标题/副标题；两页均改为动态背景 + 卡片式布局，
  统一顶栏与内容间距，避免顶栏遮挡。
- **双城对比小组件不实时更新 / 不显示信息**：不再只依赖一次异步拉取（进程被杀即永久停在「加载中」）——
  改为「先写缓存快照立即可显示 → 再异步拉最新覆盖」，新增跨进程 MMKV 缓存；支持自定义刷新 action；
  布局新增动画层，缺数据时也能显示缓存内容。
- **大部分小组件不实时更新**：统一刷新入口 `WidgetRefresher` 同时刷新全部 13 个 Provider + 全厂商卡片广播；
  新增 `AlarmManager` 每 20 分钟兜底刷新（绕开系统 `updatePeriodMillis` 最小 30 分钟与厂商裁剪）。
- **天气图标加载失败导致空白**：`WeatherAnimManager` 原用 `setAnimation(path)` 加载 dotLottie/zip 资产会静默失败，
  却无条件隐藏静态图标 → 空白。改为 `LottieCompositionFactory` 异步组合加载，仅真正加载成功才隐藏静态图标。

### 新增
- **二级页随天气动态背景**：城市选择 / 添加城市 / 双城对比等二级页新增随天气动态天空背景（与主界面同源效果，
  跟随动态背景开关与渲染引擎偏好），页面切换时自动暂停/恢复，避免后台耗电。
- **小组件随天气动画全覆盖**：实况（胶囊/小/中/大）、多日、日出日落、紫外线、预警、台风等组件均接入动画层，
  与主界面一致的天空粒子动画；全部具备「动画不可用自动回退静态底图」的安全降级。

### 构建
- 版本号 1.9.9 → 1.9.10（versionCode 101 → 102）。

---

## [1.9.9] - 2026-10-01

### 新增
- **小组件随天气动画**：实况天气 / 灵动天气卡组件新增「随天气动态」层，雨/雷/雪/霜/雾霾/流星各自播放粒子动画；
  可靠性三重保证——资源硬编码映射（不做字符串拼装）+ 全链路 try/catch 自动回退静态渐变背景 + 无动画降级也是合法态，
  从机制上杜绝「载入失败 / 无法添加」；新增雾/霜/流星三类动画资源与夜间背景。
- **实况通知外部调用 SDK（新能力）**：第三方应用可调用墨云上岛能力，投递到流体云/超级岛/灵动胶囊/原子通知。
  双通道——广播（`ACTION_PUSH`，零权限）与 `ContentProvider.call()`（同步拿返回）；
  稳定 ABI（`ACTION_*`/`EXTRA_*` 只增不改）+ 协议版本号 + 能力探测 + 回执广播 + 按调用方包名隔离通知 ID + 每应用并发上限 8；
  集成文档随包内置 `assets/live_update_sdk.md`。

### 修复
- **保活与实况通知互相覆盖**：两服务原共用通知 ID 5001，导致「开保活就上不了岛 / 上了岛保活通知消失」；保活服务改用独立 ID 5101。
- **部分厂商通知不上岛**：上岛元数据原按品牌 `when` 二选一，BRAND 不规范机型直接丢失；改为全厂商全量写入，
  并补齐厂商流体云真正需要的图标 / 跳转意图 / 大标题字段（此前只有 title/content，被厂商服务判为字段不全而丢弃）。
- **顶栏模糊遮挡页眉按钮**：Material3 `TopAppBar` 内部 Surface 作为命中目标拦截触摸，导致下方语音/城市切换按钮点击不灵敏；
  顶栏标题改为纯绘制、无任何交互节点，触摸自然穿透。

### 构建
- 启用 R8 代码混淆 + 资源裁剪，MoYun 证书 V2+V3 签名；SDK 公开类与常量通过 ProGuard 规则固定，R8 后仍保持原名（已验证 mapping）。

### 说明（未实现的诉求，如实标注）
- 「集成 Godot / Unity / libGDX / PAG / Rive / Spine 等全部动画引擎」：与本项目渲染栈（Compose + OpenGL ES 粒子 + Canvas）重复且体积代价极高，未接入；
  现有动画全部由自研 GL 粒子系统 + Canvas + animation-list 实现。
- 「在两个 APP 日志系统内置 LogFox」：LogFox 为 GPL-3.0 多模块**应用**（非 Maven 库），不适合作库内嵌；且 MyLog 本身即 LogFox 的深度定制分支，已具备同等能力。
- 「接入 Shizuku NEXT 保活」：Shizuku 提供的是**特权 API 调用代理**，并非保活 SDK，无法用于保活；保活仍采用前台服务 + 闹钟 + 无障碍服务的合规组合。

## [1.0.8] - 2026-09-19

### 变更（逆向对齐 ColorOS 天气预警通知真实实现）

- **真正逆向移植 ColorOS 天气（com.coloros.weather2）预警通知**：反编译 `PushChannelManager` / `WarnReminder` / `NotificationUtils`，逐条对齐真实配置：
  - 渠道 importance=4（IMPORTANCE_HIGH）、`setLockscreenVisibility(1)`=PUBLIC、`enableVibration(true)`；
  - 通知 `setCategory("msg")`、标题="城市 预警标题"、`setAutoCancel(true)`、`setTimeoutAfter(86400000)`（24h）、`BigTextStyle`；
  - `PendingIntent` flag=201326592（IMMUTABLE|UPDATE_CURRENT）；
  - 我们额外叠加按预警等级着色（蓝/黄/橙/红）与锁屏 `setFullScreenIntent`。
- **诚实标注不可移植部分**：ColorOS 的「流体云/胶囊」由系统在高优先级 heads-up 通知到达时自动呈现；其额外发给系统的 `com.coloros.remoteguardservice` 私有广播（action `rgs.intent.aciton.WEATHER_WARNING_NOTIFY`，extras `city_code`/`city_name`/`warning_msg`）需系统签名，第三方应用无法发送，故不移植，代码注释已写明。

### 变更

- 版本号升至 **1.0.8**（versionCode = 9）

---

## [1.0.7] - 2026-09-19

### 新增

- **紧急天气预警**：新增预警列表页 + 详情页（关于页「紧急预警」入口），展示等级 / 标题 / 类型 / 区域 / 发布与失效时间 / 详情
- **上岛 / 高重要性通知**：新增专属高重要性渠道 `moyun_alert_island`，预警通知走 Heads-up 横幅、锁屏可见、`setFullScreenIntent` 全屏唤起详情，`PendingIntent` 不可变
- **厂商通知适配**：`Build.MANUFACTURER` 识别小米 / OPPO(ColorOS) / vivo / 华为荣耀 / 三星，引导跳转对应系统通知高级设置页；无公开胶囊 API 的厂商用官方高优先级通知兜底，文案诚实说明需手动开启
- **预警数据源扩展**：国家 / 省市气象局预警信号已接入；四川高新减灾所（ICL 地震预警）、中国地震台网（正式 / 速报）已完成数据模型与列表 / 详情 / 上岛通道预留，无公开免鉴权接口处先占位并诚实标注
- **ColorOS 天气视觉借鉴**：参考 OPPO 系统天气的预警等级配色（蓝 / 黄 / 橙 / 红渐变卡片）与列表入场动画（淡入 + 上移 + 缩放）

### 修复

- 修复「组件实验室」无效：`MaterialTheme` 未指定 `colorScheme` 导致 Compose 顶层主题走默认值、内容不渲染；改为用 MaterialKolor 种子色显式生成 M3 配色后再渲染演示页（依赖 API 经核对均匹配）

### 变更

- 版本号升至 **1.0.7**（versionCode = 8）
- 新增「上岛」持久化开关（MMKV），可一键开关紧急预警横幅 / 全屏推送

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
