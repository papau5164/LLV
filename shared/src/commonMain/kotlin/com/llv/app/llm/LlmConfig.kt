package com.llv.app.llm

import io.ktor.http.URLProtocol
import io.ktor.http.Url
import kotlinx.serialization.Serializable

/** LLM 供應商：位址＋金鑰。金鑰本身加密存在 SecretStore，這裡只有顯示用的末幾碼。 */
@Serializable
data class LlmProvider(
    val id: Long,
    val name: String,
    /** 正規化後的 OpenAI 相容位址，例如 https://api.openai.com/v1。 */
    val baseUrl: String,
    /** 金鑰末幾碼；空字串＝沒有金鑰。 */
    val keyHint: String = "",
    val enabled: Boolean = true
) {
    val hasKey: Boolean get() = keyHint.isNotEmpty()
}

@Serializable
data class LlmModel(val id: Long, val providerId: Long, val name: String, val enabled: Boolean = true)

/** 模型的用途；可以選同一個模型。 */
enum class LlmPurpose { CHAT, GRADE }

/** llm.json 內容（不含金鑰，也不會進入單字備份檔）。 */
@Serializable
data class LlmConfig(
    val providers: List<LlmProvider> = emptyList(),
    val models: List<LlmModel> = emptyList(),
    val chatModel: Long? = null,
    val gradeModel: Long? = null
) {
    fun provider(id: Long): LlmProvider? = providers.firstOrNull { it.id == id }
    fun modelsOf(providerId: Long): List<LlmModel> = models.filter { it.providerId == providerId }

    /** 模型與供應商都啟用才能使用。 */
    val usableModels: List<LlmModel> get() = models.filter { it.enabled && provider(it.providerId)?.enabled == true }

    fun selectedId(p: LlmPurpose): Long? = if (p == LlmPurpose.CHAT) chatModel else gradeModel

    /** 這個用途目前可用的模型；沒設定或已停用時為 null（不會自動換成別的模型）。 */
    fun modelFor(p: LlmPurpose): LlmModel? = usableModels.firstOrNull { it.id == selectedId(p) }

    fun select(p: LlmPurpose, modelId: Long): LlmConfig =
        if (p == LlmPurpose.CHAT) copy(chatModel = modelId) else copy(gradeModel = modelId)

    fun upsertProvider(p: LlmProvider): LlmConfig =
        copy(providers = if (provider(p.id) == null) providers + p else providers.map { if (it.id == p.id) p else it })

    fun removeProvider(id: Long): LlmConfig =
        copy(providers = providers.filter { it.id != id }, models = models.filter { it.providerId != id }).dropMissingSelections()

    /** 加入模型；已存在時不變。第一個模型同時作為兩種用途。 */
    fun addModel(providerId: Long, name: String): LlmConfig {
        val n = name.trim()
        if (n.isEmpty() || models.any { it.providerId == providerId && it.name == n }) return this
        val m = LlmModel(nextId(), providerId, n)
        return copy(models = models + m, chatModel = chatModel ?: m.id, gradeModel = gradeModel ?: m.id)
    }

    fun updateModel(m: LlmModel): LlmConfig = copy(models = models.map { if (it.id == m.id) m else it })
    fun removeModel(id: Long): LlmConfig = copy(models = models.filter { it.id != id }).dropMissingSelections()

    fun nextId(): Long = maxOf(providers.maxOfOrNull { it.id } ?: 0L, models.maxOfOrNull { it.id } ?: 0L) + 1L

    private fun dropMissingSelections(): LlmConfig {
        val ids = models.mapTo(HashSet()) { it.id }
        return copy(chatModel = chatModel?.takeIf { it in ids }, gradeModel = gradeModel?.takeIf { it in ids })
    }
}

/** 供應商編輯表單；[newKey] 空白＝沿用已儲存的金鑰。 */
data class ProviderDraft(
    val id: Long?,
    val name: String,
    val url: String,
    val newKey: String = "",
    val removeKey: Boolean = false
)

/** 位址、金鑰的檢查規則（純函式）。 */
object LlmRules {
    /** 正規化位址；不合法時回傳 null。沒寫協定時：區域網路用 http，其餘用 https；只填主機時補上 /v1。 */
    fun normalizeUrl(text: String): String? {
        var t = text.trim()
        if (t.isEmpty() || t.any { it.isWhitespace() || it == '?' || it == '#' || it == '\\' }) return null
        if ("://" !in t) {
            val host = t.substringBefore('/').substringBefore(':')
            t = (if (isPrivateHost(host)) "http://" else "https://") + t
        }
        val scheme = t.substringBefore("://").lowercase()
        if (scheme != "http" && scheme != "https") return null
        // 不接受 user:password@host，避免帳密混在位址裡，也避免偽裝主機
        val authority = t.substringAfter("://").substringBefore('/')
        if (authority.isEmpty() || '@' in authority) return null
        val url = runCatching { Url(t) }.getOrNull() ?: return null
        if (url.host.isEmpty() || (url.protocol != URLProtocol.HTTP && url.protocol != URLProtocol.HTTPS)) return null
        var path = t.substringAfter("://").removePrefix(authority).trimEnd('/')
        // 直接貼上完整端點時去掉尾端
        for (suffix in listOf("/chat/completions", "/models")) path = path.removeSuffix(suffix)
        return "$scheme://${authority.lowercase()}${path.ifEmpty { "/v1" }}"
    }

    /** 名稱只取第一行有字的內容；貼上的文字可能夾帶換行與分隔線。 */
    fun cleanName(text: String): String =
        text.lines().map { it.trim() }.firstOrNull { l -> l.any(Char::isLetterOrDigit) }.orEmpty().take(60)

    fun hostOf(baseUrl: String): String = runCatching { Url(baseUrl).host }.getOrDefault("")

    /** 本機、區域網路、Tailscale（100.64.0.0/10、*.ts.net）與沒有網域的短名稱。 */
    fun isPrivateHost(host: String): Boolean {
        val h = host.lowercase().trim('[', ']')
        val ip = h.split('.').map { it.toIntOrNull() ?: -1 }
        if (ip.size == 4 && ip.all { it in 0..255 }) {
            val (a, b) = ip
            return a == 10 || a == 127 || (a == 172 && b in 16..31) || (a == 192 && b == 168) ||
                (a == 169 && b == 254) || (a == 100 && b in 64..127)
        }
        if (':' in h) return h == "::1" || h.startsWith("fe80") || h.startsWith("fc") || h.startsWith("fd")
        return '.' !in h || listOf(".local", ".lan", ".home.arpa", ".internal", ".ts.net").any { h.endsWith(it) }
    }

    /** 用 http 連到公開主機：金鑰與對話會以明文經過網際網路。 */
    fun isInsecure(baseUrl: String): Boolean = baseUrl.startsWith("http://") && !isPrivateHost(hostOf(baseUrl))

    fun isValidKey(key: String): Boolean = key.isNotEmpty() && key.all { it in '!'..'~' }

    /** 太短的金鑰不顯示任何一碼。 */
    fun keyHint(key: String): String = if (key.length >= 12) key.takeLast(4) else "****"
}

/** 常見服務的位址（與 Agent_Framework 的 llmCatalog.ts 相同）；地端只提供預設連接埠供參考。 */
object LlmCatalog {
    data class Entry(val name: String, val url: String)

    val entries = listOf(
        Entry("OpenAI", "https://api.openai.com/v1"),
        Entry("Anthropic (Claude)", "https://api.anthropic.com/v1"),
        Entry("Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai"),
        Entry("OpenRouter", "https://openrouter.ai/api/v1"),
        Entry("DeepSeek", "https://api.deepseek.com/v1"),
        Entry("xAI (Grok)", "https://api.x.ai/v1"),
        Entry("Mistral AI", "https://api.mistral.ai/v1"),
        Entry("Groq", "https://api.groq.com/openai/v1"),
        Entry("Cerebras", "https://api.cerebras.ai/v1"),
        Entry("Together AI", "https://api.together.xyz/v1"),
        Entry("Fireworks AI", "https://api.fireworks.ai/inference/v1"),
        Entry("Hugging Face", "https://router.huggingface.co/v1"),
        Entry("NVIDIA NIM", "https://integrate.api.nvidia.com/v1"),
        Entry("Alibaba Qwen", "https://dashscope-intl.aliyuncs.com/compatible-mode/v1"),
        Entry("Moonshot AI (Kimi)", "https://api.moonshot.ai/v1"),
        Entry("Z.ai (GLM)", "https://api.z.ai/api/paas/v4"),
        Entry("MiniMax", "https://api.minimax.io/v1"),
        Entry("SiliconFlow", "https://api.siliconflow.com/v1")
    )
}
