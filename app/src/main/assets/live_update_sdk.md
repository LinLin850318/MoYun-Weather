# 墨云实况通知 · 外部调用 SDK（v1）

> 允许第三方应用调用墨云天气的「实况通知 / 流体云 / 超级岛 / 灵动胶囊」能力，
> 把任意业务投递到系统实时活动区。**无需 AAR、无需 AIDL、无需权限。**

- 协议版本：**1**（稳定 ABI，只增不改）
- 最低兼容：Android 8.0（API 26）
- 墨云包名：`com.moyun.weather.dlam`

---

## 1. 三种调用方式

| 方式 | 是否需要权限 | 是否有返回值 | 适用场景 |
|---|---|---|---|
| **广播 Broadcast** | 否 | 否（可选订阅回执） | 最简集成、单向投递 |
| **ContentProvider.call()** | 否 | **是** | 需要立即判断成败 |
| 直接 startService | 否 | 否 | 兼容旧集成 |

---

## 2. 广播方式（推荐）

### 2.1 投递 / 更新

```kotlin
val intent = Intent("com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_PUSH").apply {
    setPackage("com.moyun.weather.dlam")          // 建议显式指定，避免被其他应用截获
    putExtra("com.moyun.weather.dlam.sdk.extra.TITLE", "外卖配送中")
    putExtra("com.moyun.weather.dlam.sdk.extra.TEXT", "骑手已取餐，预计 12 分钟送达")
    putExtra("com.moyun.weather.dlam.sdk.extra.KEY", "com.demo.app:delivery:9527") // 同 key 原地更新
    putExtra("com.moyun.weather.dlam.sdk.extra.PROGRESS", 42)                      // 0..100，-1 不显示
    putExtra("com.moyun.weather.dlam.sdk.extra.CONTENT_INTENT", "com.demo.app/.OrderDetailActivity")
    putExtra("com.moyun.weather.dlam.sdk.extra.ALLOW_ISLAND", true)                // 允许上岛/流体云
}
context.sendBroadcast(intent)
```

### 2.2 取消

```kotlin
context.sendBroadcast(Intent("com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_CANCEL").apply {
    setPackage("com.moyun.weather.dlam")
    putExtra("com.moyun.weather.dlam.sdk.extra.KEY", "com.demo.app:delivery:9527")
    // 不传 KEY 表示取消本应用全部实况通知
})
```

### 2.3 订阅回执（可选）

```kotlin
registerReceiver(object : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val ok = i.getBooleanExtra("com.moyun.weather.dlam.sdk.extra.RESULT_OK", false)
        val err = i.getStringExtra("com.moyun.weather.dlam.sdk.extra.RESULT_ERROR")
        val id = i.getIntExtra("com.moyun.weather.dlam.sdk.extra.RESULT_ID", 0)
        Log.d("MoYunSDK", "ok=$ok err=$err id=$id")
    }
}, IntentFilter("com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_RESULT"))
```

---

## 3. ContentProvider 方式（同步）

```kotlin
val uri = Uri.parse("content://com.moyun.weather.dlam.liveupdate.sdk/push")
val args = Bundle().apply {
    putString("title", "导航中")
    putString("text", "前方 300 米右转")
    putString("key", "com.demo.app:nav")
    putInt("progress", 60)
    putString("contentIntent", "com.demo.app/.NavActivity")
}
val ret = contentResolver.call(uri, "push", null, args)
val ok = ret?.getBoolean("ok") == true
```

支持的方法（`call(method, arg, extras)`）：

| method | extras | 返回 |
|---|---|---|
| `push` | title/text/subtitle/key/progress/icon/ongoing/allowIsland/contentIntent/timestamp/timestampCountdown | `{ok, error, id}` |
| `cancel` | key（可空=全部） | `{ok, error, id}` |
| `capabilities` | — | 能力清单 |
| `meta` | — | `{protocolVersion, packageName, sdk}` |

---

## 4. Extras / Action 常量对照表（稳定 ABI）

### Action

| 常量 | 值 |
|---|---|
| `ACTION_PUSH` | `com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_PUSH` |
| `ACTION_CANCEL` | `com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_CANCEL` |
| `ACTION_CAPABILITIES` | `com.moyun.weather.dlam.sdk.action.CAPABILITIES` |
| `ACTION_RESULT` | `com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_RESULT` |

### Extra（前缀统一为 `com.moyun.weather.dlam.sdk.extra.`）

`TITLE` / `TEXT` / `SUBTITLE` / `KEY` / `PROGRESS` / `ICON` / `ONGOING` / `ALLOW_ISLAND` /
`CONTENT_INTENT` / `TIMESTAMP` / `TIMESTAMP_COUNTDOWN` / `RESULT_OK` / `RESULT_ERROR` / `RESULT_ID`

- `KEY`：建议 `"<pkg>:<业务>"`。相同 `KEY` 的后续推送**原地更新**同一条通知。
- `ICON`：drawable 资源名（如 `"w_cloudy"`），缺省用墨云默认图标。
- `PROGRESS`：`-1`（默认）不显示进度条；`0..100` 显示。
- `CONTENT_INTENT`：点击通知拉起的组件，格式 `"pkg/.Activity"`。

---

## 5. 能力探测

```kotlin
val cap = contentResolver.call(
    Uri.parse("content://com.moyun.weather.dlam.liveupdate.sdk/capabilities"),
    "capabilities", null, null
)
// cap.getInt("protocolVersion", 0)
// cap.getBoolean("progressStyle", false)   // Android 16 原生进度条
// cap.getStringArray("islandChannels")     // 已启用的厂商上岛通道
```

---

## 6. 行为与限制

- **并发上限**：每应用最多 8 条实况通知（`capabilities.maxPerApp`）。
- **隔离**：通知 id 按调用方包名 + KEY 哈希隔离，不同应用互不覆盖。
- **原生实时活动**：Android 16（API 36）走系统 `ProgressStyle`；其余版本由厂商通道（流体云/超级岛/原子通知等）承载。是否真正显示取决于**系统与机型支持**及用户是否开启对应开关。
- **通知权限**：若墨云天气未获得通知权限，投递将失败（回执 `ok=false`）。
- **兼容性承诺**：`ACTION_*` / `EXTRA_*` 字符串一经发布不再变更，只允许新增；破坏性变更将递增 `PROTOCOL_VERSION`。

---

## 7. 集成示例（完整可运行）

```kotlin
object MoYunLiveUpdate {
    private const val PKG = "com.moyun.weather.dlam"

    fun push(ctx: Context, key: String, title: String, text: String, progress: Int = -1) {
        ctx.sendBroadcast(Intent("$PKG.sdk.action.LIVE_UPDATE_PUSH").apply {
            setPackage(PKG)
            putExtra("$PKG.sdk.extra.TITLE", title)
            putExtra("$PKG.sdk.extra.TEXT", text)
            putExtra("$PKG.sdk.extra.KEY", "${ctx.packageName}:$key")
            putExtra("$PKG.sdk.extra.PROGRESS", progress)
        })
    }

    fun cancel(ctx: Context, key: String) {
        ctx.sendBroadcast(Intent("$PKG.sdk.action.LIVE_UPDATE_CANCEL").apply {
            setPackage(PKG)
            putExtra("$PKG.sdk.extra.KEY", "${ctx.packageName}:$key")
        })
    }
}
```
