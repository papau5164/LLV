package com.llv.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.platform.LocalContext
import com.llv.app.data.Lang
import com.llv.app.data.SeedTags
import com.llv.app.data.SeedWords
import com.llv.app.data.Tag
import com.llv.app.data.TagRepository
import com.llv.app.data.Word
import com.llv.app.data.WordRepository
import com.llv.app.data.WordStats
import com.llv.app.data.StatsRepository

/** Holds the vocabulary list in memory; every mutation is persisted to JSON. */
class AppState(context: Context) {
    private val repo = WordRepository(context)
    private val tagRepo = TagRepository(context)
    private val statsRepo = StatsRepository(context)

    init {
        // v4 一次性全重置：清空舊單字/標籤/統計（含用戶自建內容），種入新種子資料（323 筆、5 標籤）
        if (repo.needsSeedReset()) {
            repo.save(SeedWords.list())
            tagRepo.save(SeedTags.builtIn())
            statsRepo.save(emptyMap())
        }
    }

    val words = repo.load().toMutableStateList()

    // ---- 標籤（題組）----
    val tags = tagRepo.load().toMutableStateList()

    // ---- 答題統計（正確/錯誤次數＋最後學習時間）----
    private val _stats = mutableStateOf(statsRepo.load())
    val stats: Map<Long, WordStats> get() = _stats.value

    /** 某單字的統計（沒讀過回傳全 0）。 */
    fun statsOf(wordId: Long): WordStats = _stats.value[wordId] ?: WordStats()

    /** 作答紀錄：立即累計並存檔。曾答錯後又答對→lateCorrect+1。 */
    fun recordAnswer(wordId: Long, correct: Boolean) {
        val cur = statsOf(wordId)
        val now = System.currentTimeMillis()
        val updated = if (correct) {
            cur.copy(
                correct = cur.correct + 1,
                lateCorrect = if (cur.wrong > 0) cur.lateCorrect + 1 else cur.lateCorrect,
                lastStudied = now
            )
        } else {
            cur.copy(wrong = cur.wrong + 1, lastStudied = now)
        }
        _stats.value = _stats.value + (wordId to updated)
        statsRepo.save(_stats.value)
    }

    /** 清除單一單字的答題統計（測驗紀錄歸零）。 */
    fun clearStats(wordId: Long) {
        if (_stats.value.containsKey(wordId)) {
            _stats.value = _stats.value - wordId
            statsRepo.save(_stats.value)
        }
    }

    /** 題組選擇（多選；空集合＝0 個單字，需至少選一個標籤）。僅記憶體狀態，不持久化。 */
    var studyTags: Set<Long> by mutableStateOf(emptySet())

    /** 必定加入從未測驗過的單字（不受常錯字/熟悉字過濾影響）。預設勾選。 */
    var includeNeverTested by mutableStateOf(true)

    // ---- 背單字設定（「背單字」設定頁使用）----
    /** 常錯字篩選開關。 */
    var frequentWrongOnly by mutableStateOf(false)

    /** 錯 ○ 次以上。 */
    var wrongMin by mutableStateOf(2)

    /** 常錯字：是否包含總正確次數修正（勾選時改比對 wrong − correct）。 */
    var wrongUseCorrectAdj by mutableStateOf(false)

    /** 熟悉字過濾開關（剔除）：對 ○ 次以上的熟悉字不出現。 */
    var correctOverOnly by mutableStateOf(false)

    /** 熟悉字門檻：對 ○ 次以上（≥）。 */
    var correctMin by mutableStateOf(5)

    /** 熟悉字：是否包含總錯誤次數修正（勾選時改比對 correct − wrong）。 */
    var correctUseWrongAdj by mutableStateOf(false)

    /** 隨機測驗數量（-1＝全部）。 */
    var quizCount by mutableStateOf(-1)

    /** 目前題庫：題組（多選聯集；空＝全部）∩ 題目/答案語言完整 ∩ 常錯字/正確篩選。 */
    fun studyPool(prompt: Lang, target: Lang): List<Word> {
        // 未選標籤＝0 個單字（需至少選一個標籤才能開始測驗）
        val base = words.filter { w -> w.tags.any { it in studyTags } }
        val complete = base.filter { it.isCompleteFor(prompt, target) }
        if (!frequentWrongOnly && !correctOverOnly) return complete
        return complete.filter { w ->
            val s = statsOf(w.id)
            // 勾選「必定加入從未測驗過的單字」：無答題紀錄者直接納入
            if (includeNeverTested && s.total == 0) return@filter true
            // 常錯字：錯 N 次以上；勾選「包含總正確次數修正」時改比對 wrong − correct
            val wrongOk = !frequentWrongOnly ||
                (if (wrongUseCorrectAdj) s.wrong - s.correct else s.wrong) >= wrongMin
            // 熟悉字（剔除）：對 N 次以上的熟悉字不出現；與常錯字（選出）方向相反、可並存
            val familiarOut = correctOverOnly &&
                (if (correctUseWrongAdj) s.correct - s.wrong else s.correct) >= correctMin
            wrongOk && !familiarOut
        }
    }

    /** 最終牌堆：題庫洗牌後隨機取 quizCount 個（-1 或超過數量＝全部）。 */
    fun pickDeck(prompt: Lang, target: Lang): List<Word> {
        val shuffled = studyPool(prompt, target).shuffled()
        return if (quizCount in 1 until shuffled.size) shuffled.take(quizCount) else shuffled
    }

    /** 標籤顯示名（隨 App 語系）。 */
    fun tagName(tagId: Long): String =
        tags.find { it.id == tagId }?.name(UiText.current).orEmpty()

    /** 單字所屬標籤的顯示名列表。 */
    fun tagNamesOf(word: Word): List<String> =
        word.tags.mapNotNull { id ->
            tags.find { it.id == id }?.name(UiText.current)?.takeIf { it.isNotBlank() }
        }

    fun upsertTag(tag: Tag) {
        val idx = tags.indexOfFirst { it.id == tag.id }
        if (idx >= 0) tags[idx] = tag else tags.add(tag)
        tagRepo.save(tags)
    }

    /** 刪除標籤：從所有單字解除關聯（單字本身保留），並從題組選擇移除。 */
    fun deleteTag(id: Long) {
        tags.removeAll { it.id == id }
        tagRepo.save(tags)
        var wordsChanged = false
        for (i in words.indices) {
            if (words[i].tags.contains(id)) {
                words[i] = words[i].copy(tags = words[i].tags - id)
                wordsChanged = true
            }
        }
        if (wordsChanged) repo.save(words)
        studyTags = studyTags - id
    }

    /** 新用戶標籤 id：避開內建（1），從 100 起。 */
    fun nextTagId(): Long = maxOf(tags.maxOfOrNull { it.id } ?: 0L, 99L) + 1L

    // ---- 使用者設定（SharedPreferences 持久化）----
    private val prefs = context.getSharedPreferences("llv_settings", Context.MODE_PRIVATE)

    private fun loadLang(key: String, default: Lang): Lang =
        runCatching { Lang.valueOf(prefs.getString(key, default.name)!!) }.getOrDefault(default)

    /** 首次預設：答案語言跟隨系統語言；若預設答案為英文，題目語言預設日文（避免題目未選狀態）。 */
    private val defaultTarget = UiText.systemLang()
    private val defaultPrompt = if (defaultTarget == Lang.EN) Lang.JA else Lang.EN

    /** 題目語言（預設：答案為英文時用日文，否則用英文）。 */
    private val _promptLang = mutableStateOf(loadLang("prompt_lang", defaultPrompt))
    var promptLang: Lang
        get() = _promptLang.value
        set(value) {
            _promptLang.value = value
            prefs.edit().putString("prompt_lang", value.name).apply()
        }

    /** 答案語言（首次預設跟隨系統語言，非英/日/中則英文）。 */
    private val _targetLang = mutableStateOf(loadLang("target_lang", defaultTarget))
    var targetLang: Lang
        get() = _targetLang.value
        set(value) {
            _targetLang.value = value
            prefs.edit().putString("target_lang", value.name).apply()
            // App 語系跟隨「答案語言」動態切換
            UiText.setFrom(value)
        }

    /** 語音朗讀開關（預設關閉）。 */
    private val _soundEnabled = mutableStateOf(prefs.getBoolean("sound_enabled", false))
    var soundEnabled: Boolean
        get() = _soundEnabled.value
        set(value) {
            _soundEnabled.value = value
            prefs.edit().putBoolean("sound_enabled", value).apply()
        }

    /** 是否顯示發音（KK音標/假名），預設顯示。 */
    private val _showReading = mutableStateOf(prefs.getBoolean("show_reading", true))
    var showReading: Boolean
        get() = _showReading.value
        set(value) {
            _showReading.value = value
            prefs.edit().putBoolean("show_reading", value).apply()
        }

    /** 語言圖示模式：true＝國旗圖示、false＝語系英文簡稱（避免部分地區國旗敏感問題）。 */
    private val _showFlags = mutableStateOf(prefs.getBoolean("show_flags", true))
    var showFlags: Boolean
        get() = _showFlags.value
        set(value) {
            _showFlags.value = value
            prefs.edit().putBoolean("show_flags", value).apply()
        }

    /** 系統語言為簡中（如中國/新加坡用戶）：強制使用簡稱、隱藏切換按鈕（避免國旗政治敏感爭議）。 */
    val forceCodeMode: Boolean = UiText.systemLang() == Lang.ZH_HANS

    /** 實際圖示顯示：forceCodeMode 時永遠用簡稱。 */
    val effectiveShowFlags: Boolean
        get() = _showFlags.value && !forceCodeMode

    init {
        // 啟動時讓 App 語系與已儲存的答案語言同步
        UiText.setFrom(targetLang)
    }

    fun upsert(word: Word) {
        val idx = words.indexOfFirst { it.id == word.id }
        if (idx >= 0) words[idx] = word else words.add(word)
        repo.save(words)
    }

    fun delete(id: Long) {
        words.removeAll { it.id == id }
        repo.save(words)
        // 同步清除該單字的答題統計
        if (_stats.value.containsKey(id)) {
            _stats.value = _stats.value - id
            statsRepo.save(_stats.value)
        }
    }

    /** 新單字 id：避開種子區（2~324）與舊種子區，從 10001 起。 */
    fun nextId(): Long = maxOf(words.maxOfOrNull { it.id } ?: 0L, 10_000L) + 1L
}

@Composable
fun rememberAppState(): AppState {
    val context = LocalContext.current
    return remember { AppState(context) }
}
