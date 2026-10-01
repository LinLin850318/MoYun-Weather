package com.moyun.weather.dlam.ui.ai

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.ai.AiModel
import com.moyun.weather.dlam.data.ai.LocalAiEngine
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.PageShell
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 本地 AI 对话页：模型从魔搭按需下载，ONNX Runtime 设备端推理，全程离线。
 */
class AiChatActivity : AppCompatActivity() {

    private lateinit var messageContainer: LinearLayout
    private lateinit var inputEdit: EditText
    private lateinit var sendBtn: ImageButton
    private lateinit var modelBtn: MaterialButton
    private lateinit var scrollView: ScrollView
    private val history = ArrayList<Pair<String, String>>()
    private var currentModelId: String = MoyunApp.prefs.aiModelId.ifBlank { "qwen1.5-0.5b" }
    /** 动态模型列表（从 Gitee 加载），null 时使用内置 PRESETS */
    private var remoteModels: List<AiModel>? = null

    /** 获取当前有效的模型列表 */
    private fun allModels(): List<AiModel> = remoteModels ?: AiModel.PRESETS

    /** 按 id 查找模型（优先远程列表） */
    private fun findModel(id: String): AiModel? =
        remoteModels?.firstOrNull { it.id == id } ?: AiModel.byId(id)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.pagePalette()
        ThemeController.applySystemBars(this, p)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(12f), UiKit.dp(28f), UiKit.dp(12f), UiKit.dp(12f))
        }

        // 顶栏
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(UiKit.tv("本地 AI 助手", 20f, p.textColor, bold = true).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        modelBtn = MaterialButton(this).apply {
            text = modelDisplay()
            textSize = 11f
            setOnClickListener { showModelPicker() }
        }
        topBar.addView(modelBtn)
        // 从 Gitee 刷新模型清单
        val refreshBtn = MaterialButton(this).apply {
            text = "刷新"
            textSize = 11f
            setOnClickListener {
                addMessage("system", "正在从 Gitee 拉取最新模型清单…")
                lifecycleScope.launch(Dispatchers.IO) {
                    val loaded = AiModel.loadFromGitee()
                    withContext(Dispatchers.Main) {
                        if (loaded != null && loaded.isNotEmpty()) {
                            remoteModels = loaded
                            modelBtn.text = modelDisplay()
                            addMessage("system", "模型清单已更新，共 ${loaded.size} 个模型。")
                        } else {
                            addMessage("system", "拉取失败，使用内置模型清单。")
                        }
                    }
                }
            }
        }
        topBar.addView(refreshBtn)
        root.addView(topBar)

        root.addView(UiKit.tv("本地模型在设备端推理，云端模型通过 API 调用，模型清单从 Gitee 动态更新", 11f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(4f), 0, UiKit.dp(8f))
        })

        // 消息区
        scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        messageContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scrollView.addView(messageContainer)
        root.addView(scrollView)

        // 输入区
        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiKit.dp(8f), 0, 0)
        }
        inputEdit = EditText(this).apply {
            hint = "输入消息…"
            setTextColor(p.textColor)
            setHintTextColor(p.subTextColor)
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            background = ThemeController.pill(p, 0x22FFFFFF.toInt())
            setPadding(UiKit.dp(14f), UiKit.dp(10f), UiKit.dp(14f), UiKit.dp(10f))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        sendBtn = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_send)
            setColorFilter(p.accentColor)
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setPadding(UiKit.dp(10f), UiKit.dp(10f), UiKit.dp(10f), UiKit.dp(10f))
            setOnClickListener { sendMessage() }
        }
        inputBar.addView(inputEdit)
        inputBar.addView(sendBtn)
        root.addView(inputBar)

        // 与主页面一致：二级页面注入随天气动态背景（PageShell 在动态背景开启时
        // 透出天气天空，关闭时回落主题渐变），内容透明叠于其上。
        setContentView(PageShell.wrap(this, root))

        // 从 Gitee 动态加载模型清单
        lifecycleScope.launch(Dispatchers.IO) {
            val loaded = AiModel.loadFromGitee()
            if (loaded != null && loaded.isNotEmpty()) {
                remoteModels = loaded
                runOnUiThread { modelBtn.text = modelDisplay() }
            }
        }

        // 若模型已下载则自动加载（云端模型无需下载）
        val curModel = findModel(currentModelId)
        if (curModel?.type == AiModel.ModelType.CLOUD) {
            addMessage("system", "已选择云端模型 ${curModel.name}，请确保已配置 API Key。")
        } else if (LocalAiEngine.isModelReady(this, currentModelId)) {
            lifecycleScope.launch(Dispatchers.IO) {
                LocalAiEngine.loadModel(this@AiChatActivity, currentModelId)
            }
            addMessage("system", "已加载模型 ${findModel(currentModelId)?.name ?: currentModelId}，可以开始对话。")
        } else {
            addMessage("system", "尚未下载模型，点击右上角选择并下载模型后即可使用。")
        }
    }

    private fun modelDisplay(): String =
        findModel(currentModelId)?.name?.take(8) ?: "模型"

    private fun showModelPicker() {
        // 按分类分组展示（优先远程列表）
        val models = allModels()
        val grouped = models.groupBy { it.category }
        val items = ArrayList<String>()
        val modelRefs = ArrayList<AiModel>()
        for ((cat, catModels) in grouped) {
            items.add("── $cat ──")
            modelRefs.add(models.first()) // 占位，点击不生效
            for (m in catModels) {
                val typeTag = if (m.type == AiModel.ModelType.CLOUD) "☁云端" else "●本地"
                val ready = if (m.type == AiModel.ModelType.LOCAL) {
                    if (LocalAiEngine.isModelReady(this, m.id)) " ✓" else ""
                } else ""
                val sizeInfo = if (m.type == AiModel.ModelType.LOCAL && m.sizeMb > 0) "（${m.sizeMb}MB）" else ""
                items.add("  $typeTag ${m.name}$ready$sizeInfo")
                modelRefs.add(m)
            }
        }
        AlertDialog.Builder(this)
            .setTitle("选择 AI 模型（本地 ONNX / 云端 API）")
            .setItems(items.toTypedArray()) { _, which ->
                val model = modelRefs[which]
                if (items[which].startsWith("──")) return@setItems
                if (model.id == "custom") {
                    showCustomUrlDialog()
                } else if (model.type == AiModel.ModelType.CLOUD) {
                    showCloudApiDialog(model)
                } else {
                    selectAndDownload(model)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /** 云端模型 API 配置对话框 */
    private fun showCloudApiDialog(model: AiModel) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(16f), UiKit.dp(8f), UiKit.dp(16f), UiKit.dp(8f))
        }
        val baseEdit = EditText(this).apply {
            hint = "API 地址（OpenAI 兼容，如 https://api.openai.com/v1）"
            setText(MoyunApp.prefs.aiCloudApiBase.ifBlank { model.apiBaseUrl })
        }
        val keyEdit = EditText(this).apply {
            hint = "API Key"
            setText(MoyunApp.prefs.aiCloudApiKey)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        container.addView(baseEdit)
        container.addView(keyEdit)
        AlertDialog.Builder(this)
            .setTitle("${model.name} - 云端 API 配置")
            .setView(container)
            .setPositiveButton("启用") { _, _ ->
                MoyunApp.prefs.aiCloudApiBase = baseEdit.text.toString().trim()
                MoyunApp.prefs.aiCloudApiKey = keyEdit.text.toString().trim()
                currentModelId = model.id
                MoyunApp.prefs.aiModelId = model.id
                modelBtn.text = modelDisplay()
                addMessage("system", "已切换到云端模型 ${model.name}，API 地址: ${MoyunApp.prefs.aiCloudApiBase}")
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showCustomUrlDialog() {
        val edit = EditText(this).apply {
            hint = "https://modelscope.cn/models/owner/name/resolve/master"
            setText(MoyunApp.prefs.aiCustomUrl)
        }
        AlertDialog.Builder(this)
            .setTitle("自定义模型地址")
            .setView(edit)
            .setPositiveButton("下载") { _, _ ->
                val url = edit.text.toString().trim()
                if (url.isNotBlank()) {
                    MoyunApp.prefs.aiCustomUrl = url
                    selectAndDownload(allModels().find { it.id == "custom" } ?: AiModel.PRESETS.last(), url)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun selectAndDownload(model: AiModel, customUrl: String? = null) {
        currentModelId = model.id
        MoyunApp.prefs.aiModelId = model.id
        modelBtn.text = modelDisplay()
        if (LocalAiEngine.isModelReady(this, model.id)) {
            lifecycleScope.launch(Dispatchers.IO) { LocalAiEngine.loadModel(this@AiChatActivity, model.id) }
            addMessage("system", "已切换到 ${model.name}")
            return
        }
        val statusTv = addMessage("system", "正在下载 ${model.name}…")
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                LocalAiEngine.downloadModel(this@AiChatActivity, model, customUrl) { phase, pct ->
                    runOnUiThread {
                        statusTv.text = if (pct < 0) phase else "$phase $pct%"
                    }
                }
            }
            if (ok) {
                statusTv.text = "下载完成，正在加载模型…"
                val loaded = withContext(Dispatchers.IO) { LocalAiEngine.loadModel(this@AiChatActivity, model.id) }
                statusTv.text = if (loaded) "${model.name} 已就绪，可以开始对话。" else "模型加载失败，请检查模型文件格式。"
            } else {
                statusTv.text = "下载失败，请检查网络或模型地址。"
            }
        }
    }

    private fun sendMessage() {
        val text = inputEdit.text.toString().trim()
        if (text.isBlank()) return
        inputEdit.setText("")
        addMessage("user", text)
        sendBtn.isEnabled = false

        val model = findModel(currentModelId)
        val assistantTv = addMessage("assistant", "思考中…")

        if (model?.type == AiModel.ModelType.CLOUD) {
            // 云端 API 推理
            val apiBase = MoyunApp.prefs.aiCloudApiBase.ifBlank { model.apiBaseUrl }
            val apiKey = MoyunApp.prefs.aiCloudApiKey
            if (apiKey.isBlank()) {
                assistantTv.text = "请先配置 API Key（点击顶部模型按钮选择该模型并填写）"
                sendBtn.isEnabled = true
                return
            }
            lifecycleScope.launch(Dispatchers.IO) {
                val reply = LocalAiEngine.chatCloud(
                    model = model,
                    apiBaseUrl = apiBase,
                    apiKey = apiKey,
                    userMessage = text,
                    history = history,
                    systemPrompt = "你是墨云天气内置的 AI 助手，用简洁的中文回答。",
                    maxTokens = 512
                )
                withContext(Dispatchers.Main) {
                    assistantTv.text = reply.ifBlank { "（模型未生成内容）" }
                    history.add(text to assistantTv.text.toString())
                    sendBtn.isEnabled = true
                }
            }
        } else {
            // 本地 ONNX 推理
            lifecycleScope.launch(Dispatchers.IO) {
                if (LocalAiEngine.currentModelId() != currentModelId) {
                    LocalAiEngine.loadModel(this@AiChatActivity, currentModelId)
                }
                val reply = LocalAiEngine.chat(
                    systemPrompt = "你是墨云天气内置的本地 AI 助手，用简洁的中文回答。",
                    history = history,
                    userMessage = text,
                    maxTokens = 128,
                    onToken = { token ->
                        runOnUiThread {
                            if (assistantTv.text == "思考中…") assistantTv.text = ""
                            assistantTv.append(token)
                            scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
                        }
                    }
                )
                withContext(Dispatchers.Main) {
                    if (assistantTv.text == "思考中…") assistantTv.text = reply.ifBlank { "（模型未生成内容）" }
                    history.add(text to assistantTv.text.toString())
                    sendBtn.isEnabled = true
                }
            }
        }
    }

    private fun addMessage(role: String, text: String): TextView {
        val p = ThemeController.pagePalette()
        val isUser = role == "user"
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(0, UiKit.dp(4f), 0, UiKit.dp(4f))
        }
        val tv = TextView(this).apply {
            this.text = text
            setTextColor(if (isUser) 0xFFFFFFFF.toInt() else p.textColor)
            textSize = 14f
            setPadding(UiKit.dp(12f), UiKit.dp(8f), UiKit.dp(12f), UiKit.dp(8f))
            background = ThemeController.pill(
                p, if (isUser) p.accentColor else p.cardColor
            )
            maxWidth = (resources.displayMetrics.widthPixels * 0.78f).toInt()
        }
        wrap.addView(tv)
        messageContainer.addView(wrap)
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
        return tv
    }

    override fun onDestroy() {
        super.onDestroy()
        // 不释放模型，保持在内存中加速下次使用；应用退出时由 Application 管理
    }
}
