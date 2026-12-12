package com.llv.app.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

/**
 * 內部儲存的 JSON 檔案（words / tags / stats）。
 *
 * - 寫入用 [AtomicFile]：先寫暫存檔再替換，寫到一半當機也不會毀損原檔。
 * - 寫入在背景單一執行緒依序進行（不卡主執行緒、不會亂序）；
 *   使用獨立 scope，不隨畫面/ViewModel 結束而取消，避免離開頁面時遺失最後一筆。
 * - 讀取失敗（檔案毀損）時先把原檔備份為 *.corrupt-時間戳，再回報為「無資料」。
 */
class LocalStore(context: Context) {
    private val appContext = context.applicationContext
    private val dir = appContext.filesDir
    private val wordsFile = AtomicFile(File(dir, "words.json"))
    private val tagsFile = AtomicFile(File(dir, "tags.json"))
    private val statsFile = AtomicFile(File(dir, "stats.json"))

    // ---------- 讀取（請在背景執行緒呼叫） ----------

    fun loadSeed(): Seed =
        appContext.assets.open(SEED_ASSET).use { input ->
            JsonCodec.decodeSeed(JSONObject(input.readBytes().toString(Charsets.UTF_8)))
        }

    fun loadWords(): WordsDoc? = read(wordsFile) { JsonCodec.decodeWords(it) }
    fun loadTags(): TagsDoc? = read(tagsFile) { JsonCodec.decodeTags(it) }
    fun loadStats(): StatsDoc? = read(statsFile) { JsonCodec.decodeStats(it) }

    private fun <T> read(f: AtomicFile, decode: (JSONObject) -> T): T? {
        if (!f.baseFile.exists()) return null
        return try {
            decode(JSONObject(f.readFully().toString(Charsets.UTF_8)))
        } catch (e: Exception) {
            Log.e(TAG, "corrupt ${f.baseFile.name}; backing up", e)
            try {
                f.baseFile.copyTo(File(dir, "${f.baseFile.name}.corrupt-${System.currentTimeMillis()}"))
            } catch (copyError: Exception) {
                Log.e(TAG, "backup of corrupt ${f.baseFile.name} failed", copyError)
            }
            null
        }
    }

    // ---------- 寫入（呼叫端先在主執行緒做好快照，這裡只負責序列化＋寫檔） ----------

    fun saveWords(d: WordsDoc) = write(wordsFile) { JsonCodec.encodeWords(d) }
    fun saveTags(d: TagsDoc) = write(tagsFile) { JsonCodec.encodeTags(d) }
    fun saveStats(s: Map<StatsKey, WordStats>) = write(statsFile) { JsonCodec.encodeStats(s) }

    /** 同步寫入（已在背景執行緒時使用，例如啟動整合後回寫）。 */
    fun saveAllNow(s: StoreState) {
        if (s.wordsChanged) writeNow(wordsFile, JsonCodec.encodeWords(s.words))
        if (s.tagsChanged) writeNow(tagsFile, JsonCodec.encodeTags(s.tags))
        if (s.statsChanged) writeNow(statsFile, JsonCodec.encodeStats(s.stats))
    }

    private fun write(f: AtomicFile, encode: () -> JSONObject) {
        writer.launch { writeNow(f, encode()) }
    }

    private fun writeNow(f: AtomicFile, json: JSONObject) {
        val out = f.startWrite()
        try {
            out.write(json.toString().toByteArray(Charsets.UTF_8))
            f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out)
            Log.e(TAG, "write ${f.baseFile.name} failed", e)
        }
    }

    companion object {
        private const val TAG = "LLV/LocalStore"
        const val SEED_ASSET = "seed.json"

        /** 全 App 共用的單一寫入執行緒（依序寫檔）。 */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    }
}
