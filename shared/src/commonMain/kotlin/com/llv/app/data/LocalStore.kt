package com.llv.app.data

import com.llv.app.chat.ChatDoc
import com.llv.app.llm.LlmConfig
import com.llv.app.platform.FileStorage
import com.llv.app.platform.logError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * App 私有目錄的 JSON 檔案（words / tags / stats / phonics）。
 *
 * - 寫入透過 [FileStorage.write]（原子寫入：寫到一半當機也不會毀損原檔）。
 * - 寫入在背景單一執行緒依序進行（不卡主執行緒、不會亂序）；
 *   使用獨立 scope，不隨畫面/ViewModel 結束而取消，避免離開頁面時遺失最後一筆。
 * - 讀取失敗（檔案毀損）時先把原檔備份為 *.corrupt-時間戳，再回報為「無資料」。
 */
class LocalStore(private val files: FileStorage) {

    // ---------- 讀取（請在背景執行緒呼叫） ----------

    fun loadSeed(): Seed = JsonCodec.decodeSeed(JsonCodec.parse(files.readSeed()))

    fun loadWords(): WordsDoc? = read(WORDS) { JsonCodec.decodeWords(it) }
    fun loadTags(): TagsDoc? = read(TAGS) { JsonCodec.decodeTags(it) }
    fun loadStats(): StatsDoc? = read(STATS) { JsonCodec.decodeStats(it) }

    fun loadPhonics(): Map<PhonicsKey, WordStats>? = read(PHONICS) { JsonCodec.decodePhonics(it) }

    fun loadChats(): ChatDoc? = read(CHATS) { json.decodeFromJsonElement(ChatDoc.serializer(), it) }
    fun loadLlm(): LlmConfig? = read(LLM) { json.decodeFromJsonElement(LlmConfig.serializer(), it) }

    private fun <T> read(name: String, decode: (JsonObject) -> T): T? {
        val text = try {
            files.read(name) ?: return null
        } catch (e: Exception) {
            logError(TAG, "read $name failed", e)
            return null
        }
        return try {
            decode(JsonCodec.parse(text))
        } catch (e: Exception) {
            logError(TAG, "corrupt $name; backing up", e)
            try {
                files.backupCorrupt(name)
            } catch (copyError: Exception) {
                logError(TAG, "backup of corrupt $name failed", copyError)
            }
            null
        }
    }

    // ---------- 寫入（呼叫端先在主執行緒做好快照，這裡只負責序列化＋寫檔） ----------

    fun saveWords(d: WordsDoc) = write(WORDS) { JsonCodec.encodeWords(d) }
    fun saveTags(d: TagsDoc) = write(TAGS) { JsonCodec.encodeTags(d) }
    fun saveStats(s: Map<StatsKey, WordStats>) = write(STATS) { JsonCodec.encodeStats(s) }

    fun savePhonics(s: Map<PhonicsKey, WordStats>) = write(PHONICS) { JsonCodec.encodePhonics(s) }

    fun saveChats(d: ChatDoc) = write(CHATS) { json.encodeToJsonElement(ChatDoc.serializer(), d).jsonObject }
    fun saveLlm(c: LlmConfig) = write(LLM) { json.encodeToJsonElement(LlmConfig.serializer(), c).jsonObject }

    /** 同步寫入（已在背景執行緒時使用，例如啟動整合後回寫）。 */
    fun saveAllNow(s: StoreState) {
        if (s.wordsChanged) writeNow(WORDS, JsonCodec.encodeWords(s.words))
        if (s.tagsChanged) writeNow(TAGS, JsonCodec.encodeTags(s.tags))
        if (s.statsChanged) writeNow(STATS, JsonCodec.encodeStats(s.stats))
    }

    private fun write(name: String, encode: () -> JsonObject) {
        writer.launch { writeNow(name, encode()) }
    }

    private fun writeNow(name: String, content: JsonObject) {
        try {
            files.write(name, content.toString())
        } catch (e: Exception) {
            logError(TAG, "write $name failed", e)
        }
    }

    companion object {
        private const val TAG = "LLV/LocalStore"
        const val WORDS = "words.json"
        const val TAGS = "tags.json"
        const val STATS = "stats.json"
        const val PHONICS = "phonics.json"
        const val LLM = "llm.json"
        const val CHATS = "chats.json"

        private val json = Json { ignoreUnknownKeys = true }

        /** 全 App 共用的單一寫入執行緒（依序寫檔）。 */
        private val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    }
}
