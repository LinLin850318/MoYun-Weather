# 更新日志 / Changelog

本项目所有重要变更均会记录在此文件中。

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
并遵循 [语义化版本](https://semver.org/lang/zh-CN/) 规范。

---

## [1.9.12] - 2026-10-03

### 新增
- **接入真实天空渲染引擎**（参考 ColorOS/OPPO 天气 GLSL 方案，等效重实现）：
  应用内动态天气背景从「两色渐变 + 圆形软盘云」升级为**照片级真实天空**，由三大要素构成：
  1. **多档大气渐变天空**：4 段色停靠按高度插值 + dither 噪声去色带，消除 8bit 色阶断层；
  2. **体积云**：点精灵云片采样程序化云纹（`cloud_puff`/`cloud_layer`），用 FBM 噪声位移 UV
     （对照参考引擎 `cloudy.frag` 的 `newCoord = rotate(coord) + noise*0.14`）+ 多层叠加 + 景深雾化；
  3. **纹理化粒子**：雨条/雪花/冰晶使用程序生成纹理 + 每粒子旋转 + 近大远小 + 景深模糊
     （对照参考引擎 `rain.vert`/`rain.frag`），中到大雨为真实斜雨条而非色块。
- 新增 `SkyRenderer.kt`（OpenGL ES 3.0）承载引擎；新增 `tools/gen_sky_textures.py`
  **程序化生成全部天空纹理**（体积云/噪声/雨条/雪花/冰晶/dither/柔光/星点），
  输出至 `assets/sky/`，**无第三方版权美术资源**。
- 小组件「真实天空背景」：新增 `tools/gen_widget_sky.py` 按 9 类天气/时段**预渲染照片级天空位图**
  `widget_sky_{sunny,clear,cloudy,overcast,rain,thunder,snow,fog,night}.png`。

### 修复
- **小组件「彻底报废/空白」**：根因是旧实现把 `animation-list`（透明粒子层）当作主视觉——
  桌面宿主通常**只渲染第 1 帧**，而 v1.9.11 的帧是纯半透明粒子（无底），第 1 帧≈空。
  现改为「**静态真实天空位图为基线 + 动画为增强**」：第 1 帧即完整照片级天空，
  任何桌面都必然可见；动画层仅在支持的桌面播放雨雪雷动效，不支持/失败时自动隐藏而底图完整。
  全部 13 个组件布局与全部组件运行时映射同步切换。
- **夜间天空/月亮/星星不生效**：此前未向 GL 渲染器传递时段，`timeOfDay` 恒为 NOON。
  现新增 `setTimeOfDay`/`deriveTimeOfDay`，主界面与二级页按本机时钟驱动两条渲染路径。
- **Canvas 兜底背景**：新增地平线大气霾带（越靠底部越朦胧）。

### 优化
- 小组件预览图 `widget_preview_*.png` 全部按新真实天空重绘，选择器预览与实机一致。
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
  静态预览图 `widget_preview_*.png`，与实机观感统一。
- **紫外线卡文字换行错乱**：`widget_uv` 及全站 13 个组件布局的文本补齐 `maxLines="1"`
  与 `ellipsize="end"`，避免窄卡片下文本折行、错位、溢出。

### 优化
- **天空渐变真实感**：升级 `widget_bg_*` 为三档多停靠渐变（顶部更深、底部更亮），
  并给夜间底图增加星点层，更贴近真实天空观感。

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

## [1.2.3] - 2026-09-23

### 修复

- 修复更新日志弹窗在ColorOS主题下白字白底不可见问题：弹窗窗口背景设为主题卡片色

### 变更

- 版本号升至 **1.2.3**（versionCode = 25）

---

## [1.2.2] - 2026-09-23

### 新增

- 集成8个新本地小模型（ONNX），本地模型共10个：Llama2.c Stories 15M/42M/110M、DistilGPT-2、Llama-68M、TamilLlama Tiny 30M、CodeGen-350M-Mono、LaMini-GPT-124M
- 全部模型ONNX文件存放于Gitee MoYun-AI-Models仓库（5MB分卷），应用按需下载

### 修复

- 修复本地模型任何输入都回复"模型未生成内容"问题：EOS token按模型自动检测，至少生成3个token后才响应EOS，过早EOS自动跳过

### 变更

- 版本号升至 **1.2.2**（versionCode = 24）

---

## [1.2.1] - 2026-09-23

### 修复

- 修复 AndroidLiquidGlass 液态玻璃无法应用全局问题：液态玻璃设置（模糊强度/高光透明度）现在全局生效，应用于所有卡片、导航栏和标签按钮——模糊度>0 时自动降低背景不透明度、增大圆角、叠加白色高光边框

### 变更

- 版本号升至 **1.2.1**（versionCode = 23）

---

## [1.2.0] - 2026-09-23

### 变更

- AI 模型清单完全迁移至 Gitee 仓库 MoYun-AI-Models/models.json（56个模型），APK 内置仅保留 GPT-2/Qwen 本地模型 + 自定义作为离线兜底
- 应用启动时自动从 Gitee 拉取最新模型清单，失败回退内置列表；AI 对话页新增「刷新」按钮可手动拉取
- 后续新增/修改模型只需更新 Gitee models.json，无需更新 APK

### 变更

- 版本号升至 **1.2.0**（versionCode = 22）

---

## [1.1.9] - 2026-09-22

### 修复

- 修复运行日志页面在部分主题下文字和按钮看不清问题：日志条目颜色全部改为主题感知（时间戳/DEBUG用subTextColor，INFO用textColor，WARN/ERROR用高对比度亮橙/亮红），日志条目添加主题卡片背景和间距

### 变更

- 版本号升至 **1.1.9**（versionCode = 21）

---

## [1.1.8] - 2026-09-22

### 修复

- 修复 AI 模型从 Gitee 下载 403 问题：模型分卷从 50MB 重切为 5MB，适配 Gitee 匿名 raw 下载限制
- 修复 GPT-2 英文模型 Protobuf parsing failed：添加 ONNX 文件头校验，无效文件（如 HTML 错误页）自动删除重新下载
- 修复 Qwen 模型无法下载：分卷数从 10 更新为 92（5MB 分卷）
- TTS 语音播报：枚举系统所有 TTS 引擎逐个尝试，无引擎时优雅降级提示

### 新增

- AI 模型列表大幅扩展：新增 50+ 云端大模型选项，覆盖 openPangu 2.0、ERNIE 4.5、Hunyuan-A13B、Ling 系列 MoE、Kimi K2/K2.Code、MiniMax M3/M2.7、Baichuan2/3、Yi 全系、InternLM/InternVL、ChatGLM/GLM-4/5 全系、DeepSeek 全系、Qwen2.5/Qwen3 全系等
- 云端模型支持 OpenAI 兼容 API 调用：用户可自行配置 API 地址和 Key
- 模型选择器按分类分组展示，标注本地/云端类型

### 变更

- 版本号保持 **1.1.8**（versionCode = 19）

---

## [1.0.8] - 2026-09-19

### 变更（逆向对齐 ColorOS 天气预警通知真实实现）

- 真正逆向移植 ColorOS 天气（com.coloros.weather2）预警通知：反编译 PushChannelManager / WarnReminder / NotificationUtils 后对齐——渠道 importance=4(IMPORTANCE_HIGH)、锁屏 PUBLIC、振动；setCategory("msg")、标题="城市 预警标题"、24h 自动移除、BigTextStyle；PendingIntent flag=201326592；另叠加按预警等级着色与全屏意图
- 诚实标注：ColorOS 流体云由系统在高优先级 heads-up 时自动呈现；其发给 com.coloros.remoteguardservice 的私有广播（action rgs.intent.aciton.WEATHER_WARNING_NOTIFY，extras city_code/city_name/warning_msg）需系统签名，第三方无法发送，不移植

### 变更

- 版本号升至 **1.0.8**（versionCode = 9）

---

## [1.0.7] - 2026-09-19

### 新增

- 紧急天气预警：预警列表页 + 详情页（关于页「紧急预警」入口），展示等级 / 标题 / 类型 / 区域 / 发布与失效时间 / 详情
- 上岛高重要性通知：专属渠道 `moyun_alert_island`，Heads-up 横幅 + 锁屏可见 + `setFullScreenIntent` 全屏唤起详情，`PendingIntent` 不可变
- 厂商通知适配：`Build.MANUFACTURER` 识别小米 / OPPO(ColorOS) / vivo / 华为荣耀 / 三星，引导跳转系统通知高级设置；无公开胶囊 API 处用官方高优先级通知兜底
- 预警数据源扩展：国家 / 省市气象局预警信号已接入；ICL 地震预警、中国地震台网完成数据模型与推送通道预留
- 借鉴 ColorOS 天气：预警等级蓝 / 黄 / 橙 / 红渐变卡片 + 列表入场动画

### 修复

- 修复「组件实验室」无效：`MaterialTheme` 未指定 `colorScheme`，改用 MaterialKolor 种子色显式生成 M3 配色后渲染

### 变更

- 版本升至 1.0.7（versionCode = 8），新增可持久化「上岛」开关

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
