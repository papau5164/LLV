package com.llv.app.llm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.llv.app.platform.SecretStore
import kotlinx.coroutines.flow.Flow

/** 表單檢查結果。 */
enum class DraftError {
    NAME, URL, KEY,

    /** 位址變更但沒有重新輸入金鑰：不能把既有金鑰送到新位址。 */
    KEY_REQUIRED_FOR_NEW_URL,

    /** 系統的加密儲存無法使用。 */
    KEY_STORE_FAILED
}

/**
 * LLM 設定的狀態與規則。金鑰只在送出請求的當下從 [secrets] 取出，不放進畫面狀態。
 * 金鑰的識別碼用供應商 id；供應商刪除時一併刪除。
 */
class LlmSettings(
    private val secrets: SecretStore,
    private val client: LlmClient,
    private val save: (LlmConfig) -> Unit
) {
    var config by mutableStateOf(LlmConfig())
        private set

    fun load(c: LlmConfig) {
        // 修正舊版存下的多行名稱
        config = c.copy(providers = c.providers.map { it.copy(name = LlmRules.cleanName(it.name).ifEmpty { it.baseUrl }) })
    }

    fun update(f: (LlmConfig) -> LlmConfig) {
        config = f(config)
        save(config)
    }

    /** 檢查表單，並決定要用哪一把金鑰；測試與儲存共用同一套規則。 */
    fun check(d: ProviderDraft, requireName: Boolean = true): DraftError? {
        if (requireName && LlmRules.cleanName(d.name).isEmpty()) return DraftError.NAME
        val url = LlmRules.normalizeUrl(d.url) ?: return DraftError.URL
        val newKey = d.newKey.trim()
        if (newKey.isNotEmpty()) return if (LlmRules.isValidKey(newKey)) null else DraftError.KEY
        val old = d.id?.let(config::provider)
        if (old != null && old.hasKey && !d.removeKey && url != old.baseUrl) return DraftError.KEY_REQUIRED_FOR_NEW_URL
        return null
    }

    /** 以表單內容測試連線，不儲存。呼叫前需先通過 [check]。 */
    suspend fun testConnection(d: ProviderDraft): ConnectionInfo {
        require(check(d, requireName = false) == null)
        val old = d.id?.let(config::provider)
        val key = d.newKey.trim().ifEmpty { null } ?: if (d.removeKey || old?.hasKey != true) null else storedKey(old)
        return client.connect(LlmEndpoint(LlmRules.normalizeUrl(d.url)!!, key))
    }

    /** 儲存供應商；成功時回傳 id。 */
    fun saveProvider(d: ProviderDraft): Result<Long> {
        check(d)?.let { return Result.failure(DraftException(it)) }
        val old = d.id?.let(config::provider)
        val id = old?.id ?: config.nextId()
        val newKey = d.newKey.trim()
        val hint = when {
            newKey.isNotEmpty() -> {
                if (!secrets.put(keyName(id), newKey)) return Result.failure(DraftException(DraftError.KEY_STORE_FAILED))
                LlmRules.keyHint(newKey)
            }
            // 新的供應商若重複使用舊 id，也不能沿用殘留的金鑰
            old == null || d.removeKey -> { secrets.remove(keyName(id)); "" }
            else -> old.keyHint
        }
        update {
            it.upsertProvider(LlmProvider(id, LlmRules.cleanName(d.name), LlmRules.normalizeUrl(d.url)!!, hint, old?.enabled ?: true))
        }
        return Result.success(id)
    }

    fun deleteProvider(id: Long) {
        secrets.remove(keyName(id))
        update { it.removeProvider(id) }
    }

    suspend fun listModels(p: LlmProvider): List<String> = client.listModels(endpoint(p))

    /** 送一句極短的對話，確認真的能回答；回傳模型的回答。 */
    suspend fun testModel(m: LlmModel): String {
        val p = requireNotNull(config.provider(m.providerId))
        return client.chat(endpoint(p), m.name, listOf(ChatMessage("user", "Reply with only the word: OK")))
    }

    /** 用指定用途的模型對話；沒有可用模型時回傳 null。 */
    fun chat(purpose: LlmPurpose, messages: List<ChatMessage>): Flow<String>? {
        val m = config.modelFor(purpose) ?: return null
        val p = config.provider(m.providerId) ?: return null
        return client.chatStream(endpoint(p), m.name, messages)
    }

    private fun endpoint(p: LlmProvider) = LlmEndpoint(p.baseUrl, if (p.hasKey) storedKey(p) else null)

    /** 換手機還原備份後，加密的金鑰無法解開 → 當作金鑰錯誤，請使用者重新輸入。 */
    private fun storedKey(p: LlmProvider): String =
        secrets.get(keyName(p.id)) ?: throw LlmException(LlmErrorKind.AUTH, "stored key unavailable")

    private fun keyName(id: Long) = "llm-key-$id"
}

class DraftException(val error: DraftError) : Exception(error.name)
