# 更新日志 / Changelog

本项目所有重要变更均会记录在此文件中。

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
并遵循 [语义化版本](https://semver.org/lang/zh-CN/) 规范。

## [1.9.16] - 2026-10-03

### 新增
- **天气组件卡 + 随天气/时间变化的组件背景**：新增天气信息小组件卡（大号温度 + 天气文案 + 高低温 + AQI 小徽章），并重绘 18 种天气 × 4 时段 = 72 张动态天空背景图（程序化生成），组件背景随天气与时段实时切换；修复小组件不实时更新问题——`AlarmManager.setExactAndAllowWhileIdle` 自循环 + 主 App 刷新成功主动触发，并监听时间/时区/解锁广播。
- **动态天空背景按参考视频重做**：以超高帧率完整观摩上一轮 5 段参考视频的动画效果，重做随天气动态背景渲染器——4 档天空渐变（晴夜 / 晴晨昏紫粉 / 晴昼蔚蓝 / 多云夜 / 阴夜灰蓝等）、体积云（积云近/远视差层 + 卷云丝状 + 阴云幕）、绕天极缓慢旋转星轨 + 呼吸包络、月亮柔光晕 + 晴夜流星、太阳白金核 + 彩虹日晕、bokeh 柔光漂移。

### 修复
- **切换城市 / 添加城市仍为同一 UI 页面**：将「切换城市」独立为纯切换页（点按切换 / 删除），与「添加城市」纯搜索页彻底拆分（前者跳转 `CityManageActivity` 选择模式）。
- **城市无法左右滑动切换**：新增 `CitySwitchScrollView`，在 `onInterceptTouchEvent` / `onTouchEvent` 直接识别水平位移并拦截，修复旧 `GestureDetector` 被子 View 消费导致切城失效的问题。
- **已添加城市无法删除**：扩大删除按钮触摸热区（内边距 + 可点击），点击后 `CityManager.removeAt` 并提示「已删除」Toast。
- **二级页面 UI 与一级页面不一致**：`DisasterAlert` / `Nmc` / `NmcDashboard` 等二级页面迁移至 `PageShell` + `pagePalette`（动态背景开启时强制白色系文字），与一级页面统一。
- **生活建议轮播卡无法手动滑动切换**：新增触摸监听，水平滑动超阈值即切换卡片，并 `requestDisallowInterceptTouchEvent` 防止父级 `CitySwitchScrollView` 误判为切城。

### 其他
- **MoYunLog 同步**：拉取 MoYunLog 最新代码（v1.0.6）并成功构建签名 APK。

## [1.9.15] - 2026-10-03

### 新增
- **二级页面全面统一为主页面 UI 效果（修复 UI 错乱）**：关于 / 功能 / 详情 / 设置 / AI 对话 / 预警详情 / 地震详情 / 双城对比 / 城市管理等全部二级页面注入与主页面一致的「随天气动态背景」（PageShell 注入或全局同步），文字调色板与主页面 `render()` 同款（动态背景开启时强制白色系文字 + 半透明白色卡片）。修复浅色主题（BiliPai）+ 夜间/阴雨天空组合下，二级页出现深色文字、浅色卡片与天空割裂的错乱。
- **主页面生活建议自动轮播卡**：参考 ColorOS，新增自动轮播卡片（约 6 秒/条，淡入淡出 + 圆点指示器 + 右侧 emoji 插画），覆盖穿衣 / 降雨提醒 / 洗车 / 紫外线 / 运动，数据来自实况、生活指数与 AI 建议。
- **空气质量等级圆徽章**：信息行首位新增「空气{等级}」标签 + 等级色实心圆数值徽章（优绿 / 良黄 / 轻度橙 / 中度红 / 重度紫 / 严重灰）。
- **多日天气预报：折线 / 列表双视图切换**：卡片右上角「折线 / 列表」双 pill；折线为每天一列 + 温度双折线曲线（高温暖色 / 低温冷色，圆点 + 数值标注），列表为传统行式。主页面与详情页复用同一组件。
- **GL 天体层增强**：夜间星轨（绕天极缓慢旋转 + 呼吸式淡入淡出，仅晴/少云夜间显示，阴雨雪雾自动隐藏）、晴天彩虹日晕、月亮柔光晕（参考 ColorOS 实拍效果）。

## [1.9.14] - 2026-10-03

### 修复

- **更新弹窗「立即更新」链接无法下载**：弹窗此前按版本号动态拼接 Gitee 直链，但拼接出的文件名（MoYunWeather-v{版本}-release.apk）与实际附件名（MoYun-Weather-v{版本}-signedRelease.apk）不符，打开即 404。现与「关于-检查更新」一致：优先使用服务端配置的真实下载链接（含提取码自动复制），并修正本地兜底直链的文件名。
- **「切换城市」与「添加城市」指向同一 UI 页面**：两页此前都渲染「我的城市」列表且点按行为相同（点按即切换城市），用户感知为同一个页面。现拆分职责——**选择城市页=纯切换列表**（点按切换/删除，底部「添加城市」入口）；**添加城市页=纯搜索页**（搜索框自动聚焦+结果列表+完成，已收藏结果显示「✓ 已添加」，不再重复渲染切换列表）。
- **添加城市页 UI 背景与主页面不一致**：二级页动态背景此前只在进入页面时取一次天气/时段快照，主页面刷新后不跟随；且未应用主页面同款「动态背景 → 白色系文字」调色板（浅色主题+夜间天空组合下出现深色文字/浅色卡片割裂）。现二级页背景注册进全局同步——天气/时段/降水分级实时跟随主页面，文字调色板与主页面 render() 同款；双城对比页同步修复。
- 二级页背景视图生命周期：页面销毁时从全局同步注册表反注册，避免内存泄漏。

## [1.9.13] - 2026-10-03

### 修复
- **小组件「首帧之后异常」**：实机反馈部分桌面宿主对 `animation-list`（帧为 layer-list 定位形状）
  的逐帧缩放/取帧不一致——第 1 帧正常，播放后续帧时小尺寸 layer-list 被拉伸成整卡白色椭圆，
  盖住文字与底图。由于 v1.9.12 起静态天空位图本身已烘焙对应天气视觉，动画覆盖层冗余且不稳定，
  本次**停用组件动画覆盖层**（`widget_anim`/`oppo_anim` 固定 GONE），静态真实天空即完整天气。
  随天气动效仍保留在 APP 内 GL/Canvas 动态背景（真实 View，不受 RemoteViews 限制）。
- **小组件字体看不清**：白色文字（城市/温度/天气词）在白云亮部上对比度不足。双保险修复：
  1. 全部 `widget_sky_*.png` 烘焙「顶部暗化带 + 中心柔光暗化 + 底部轻暗化」文字 scrim；
  2. 13 个组件布局共 83 个 `TextView` 注入 `shadowColor/shadowRadius` 文本阴影。
- **日志反馈 `NetworkOnMainThreadException`**：`NearbyPoiProvider.fetch`（附近地标/道路）在
  主线程协程内做阻塞 HTTP，被 StrictMode 拦截导致附近 POI 永远加载失败；
  现包入 `withContext(Dispatchers.IO)`。
- **「霜」天气映射缺失**：`parseWeatherType` 未处理「霜」，落到晴天渲染；现按冷白雪天处理。

### 新增
- **小组件真实天空扩展至 18 种天气**：在原 9 种基础上新增
  `rain_light`(小雨) `rain_heavy`(大雨/暴雨) `thunderstorm`(雷阵雨+闪电辉光) `hail`(冰雹)
  `frost`(霜+冰晶) `sandstorm`(沙尘暴) `haze`(雾霾棕灰) `sunset`(夕阳金橙) `meteor`(流星雨拖尾)；
  `skyBitmapRes` 按气象文本精确分级映射（雷阵雨/暴雨/小雨/冰雹/霜/沙/霾/夕阳互不误判）。
- **APP 内降水分级（GL）**：`GLWeatherView.setWeatherIntensity` 依据天气文本
  （小雨 0.5 → 暴雨 1.35）驱动雨粒子数量/尺寸/速度，实现「下雨的各种状态」。
- **GL 夕阳天空**：`getSkyStops` 区分黄昏（DUSK）与深夜（NIGHT）——晴朗黄昏渲染
  金橙→紫的落日渐变 + 落日染金云层，与 Canvas 兜底路径一致。

### 构建
- 版本号：1.9.12 → **1.9.13**（versionCode 104 → 105）

---

---

## [1.9.12] - 2026-10-03

### 新增
- **接入真实天空渲染引擎**（参考 ColorOS/OPPO 天气 GLSL 方案，等效重实现）：
  应用内动态天气背景从「两色渐变 + 圆形软盘云」升级为**照片级真实天空**，由三大要素构成：
  1. **多档大气渐变天空**：4 段色停靠按高度插值 + dither 噪声去色带，消除 8bit 色阶断层；
  2. **体积云**：点精灵云片采样程序化云纹（`cloud_puff`/`cloud_layer`），用 FBM 噪声位移 UV
     （对照参考引擎 `cloudy.frag` 的 `newCoord = rotate(coord) + noise*0.14`）+ 多层叠加 + 景深雾化，
     呈现蓬松有体积的积云与厚重压顶层云；
  3. **纹理化粒子**：雨条/雪花/冰晶使用程序生成纹理 + 每粒子旋转 + 近大远小 + 景深模糊
     （对照参考引擎 `rain.vert`/`rain.frag`），中到大雨为真实斜雨条而非色块。
- 新增 `SkyRenderer.kt`（OpenGL ES 3.0）承载上述引擎；新增 `tools/gen_sky_textures.py`
  **程序化生成全部天空纹理**（体积云/噪声/雨条/雪花/冰晶/dither/柔光/星点），
  输出至 `assets/sky/`，**无第三方版权美术资源**。
- 小组件「真实天空背景」：新增 `tools/gen_widget_sky.py` 按 9 类天气/时段**预渲染照片级天空位图**
  `widget_sky_{sunny,clear,cloudy,overcast,rain,thunder,snow,fog,night}.png`。

### 修复
- **小组件「彻底报废/空白」**：根因是旧实现把 `animation-list`（透明粒子层）当作主视觉——
  桌面宿主通常**只渲染第 1 帧**，而 v1.9.11 的帧是纯半透明粒子（无底），第 1 帧≈空，
  用户即看到「背景失效 / 像空白报废」。本次改为「**静态真实天空位图为基线 + 动画为增强**」：
  小组件第 1 帧即完整照片级天空，任何桌面都必然可见；动画层仅在支持的桌面播放雨雪雷动效，
  不支持/失败时自动隐藏而底图完整。全部 13 个组件布局与全部组件运行时映射同步切换为真实天空位图。
- **夜间天空/月亮/星星不生效**：此前 `WeatherBackgroundHolder` 未向 GL 渲染器传递时段，
  `GLWeatherRenderer.timeOfDay` 恒为 NOON。现新增 `setTimeOfDay`/`deriveTimeOfDay`，
  主界面与二级页均按本机时钟驱动 GL 与 Canvas 两条渲染路径，夜间配色与天体正确显示。
- **Canvas 兜底背景**：新增地平线大气霾带（越靠底部越朦胧），提升无 GL 设备的真实感。

### 优化
- 小组件预览图 `widget_preview_*.png` 全部按新真实天空重绘（体积云 + 大气渐变 + 中文版式），
  组件选择器预览与实机渲染一致。
- 清理死资源：删除从未被引用的 `res/raw/{sky_vertex,sky_fragment,particle_vertex,particle_fragment}.glsl`。

### 构建
- 版本号 1.9.11 → 1.9.12（versionCode 103 → 104）

---

## [1.9.11] - 2026-10-02

### 修复
- **小组件在「动态背景」下背景无效**：根因是 8 类天气动画的每一帧 `w_*_frame*.xml` 首层都是**不透明整块渐变**
  （含圆角），动画层铺满卡片后把底图天空与壁纸全部盖住，呈现为一块块「灰色/蓝色色块」。
  本次将全部 24 个帧文件重写为**纯粒子图层**（云斑/雨滴/雪花/雾带/流星/霜花/光晕），
  仅保留半透明元素、移除首层不透明底与圆角；圆角与天空渐变统一交由 `widget_bg` 承担。
  现在动画层是「天空渐变 + 天气粒子铺满卡片」的真实效果，底图与壁纸均可正常透出。
- **小组件 UI 不统一**：预警组件原用 `widget_bg_thunder`、台风组件原用 `widget_bg_rain`，
  呈现出与其它组件格格不入的蓝紫色整块卡片。现二者与全部组件统一为**同款天空材质**
  （由 `WidgetWeatherAnim.applyToWidget` 在运行时按当前天气设置动态背景 + 动画），
  并同步把两布局的静态兜底底图改为与全站一致的天空渐变，保证预览与实机一致。
- **卡片预览样式与实际样式不符**：为「经典天气」与「OPPO 卡片」补齐 `previewLayout`，
  使 Android 12+ 的组件选择器直接渲染真实布局（而非静态图）；同时按新天空材质重绘全部 12 张
  静态预览图 `widget_preview_*.png`（深蔚蓝→浅蓝天空、多云灰蓝加云斑），与实机观感统一。
- **紫外线卡文字换行错乱**：`widget_uv` 的城市/温度/天气/紫外线/提示等文本补齐 `maxLines="1"`
  与 `ellipsize="end"`；并统一为全站 13 个组件布局补齐同类约束，避免窄卡片下文本折行、错位、溢出。

### 优化
- **天空渐变真实感**：升级 `widget_bg_clear/sunny/cloudy/overcast/rain/thunder/snow/night` 为
  三档多停靠渐变（顶部更深、底部更亮），并给夜间底图增加星点层，更贴近真实天空观感。

### 构建
- 版本号 1.9.10 → 1.9.11（versionCode 102 → 103）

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
