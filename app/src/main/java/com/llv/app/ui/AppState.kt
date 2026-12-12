package com.llv.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.llv.app.data.Backup
import com.llv.app.data.JsonCodec
import com.llv.app.data.Lang
import com.llv.app.data.LocalStore
import com.llv.app.data.QuizSession
import com.llv.app.data.SeedMerger
import com.llv.app.data.StatsDoc
import com.llv.app.data.StatsKey
import com.llv.app.data.StoreState
import com.llv.app.data.StudyFilter
import com.llv.app.data.StudyLogic
import com.llv.app.data.Tag
import com.llv.app.data.TagsDoc
import com.llv.app.data.Word
import com.llv.app.data.WordStats
import com.llv.app.data.WordsDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * App 狀態（ViewModel）：旋轉螢幕、切換深色模式時保留；
 * 篩選條件與進行中的測驗另存於 [SavedStateHandle]，App 在背景被系統回收後也能還原。
 * 資料檔在背景讀寫（見 [LocalStore]），啟動讀檔完成前 [ready]＝false。
 */
class AppState(app: Application, private val handle: SavedStateHandle) : AndroidViewModel(app) {
    private val store = LocalStore(app)
    val speaker = Speaker(app)

    /** 資料是否已載入。 */
    var ready by mutableStateOf(false)
        private set

    val words = mutableStateListOf<Word>()
    val tags = mutableStateListOf<Tag>()
    private var seedVersion = 0
    private var editedWords: Set<Long> = emptySet()
    private var deletedWords: Set<Long> = emptySet()
    private var editedTags: Set<Long> = emptySet()
    private var deletedTags: Set<Long> = emptySet()

    // ---- 答題統計（依單字＋方向）----
    private var _stats by mutableStateOf<Map<StatsKey, WordStats>>(emptyMap())

    /** 各單字跨所有方向的合計（列表頁用）。 */
    private val totals by derivedStateOf {
        val m = HashMap<Long, WordStats>()
        _stats.forEach { (k, s) -> m[k.wordId] = m[k.wordId]?.plus(s) ?: s }
        m
    }

    /** 單字 id → 單字。 */
    private val wordMap by derivedStateOf { words.associateBy { it.id } }

    /** 標籤 id → 標籤（避免每次線性搜尋）。 */
    private val tagById by derivedStateOf { tags.associateBy { it.id } }

    // ---- 使用者設定（SharedPreferences）----
    private val prefs = app.getSharedPreferences("llv_settings", Context.MODE_PRIVATE)

    private fun loadLang(key: String, default: Lang): Lang =
        runCatching { Lang.valueOf(prefs.getString(key, default.name)!!) }.getOrDefault(default)

    /** 首次預設：答案語言跟隨系統語言；答案為英文時題目預設日文，否則英文。 */
    private val defaultTarget = UiText.systemLang()
    private val defaultPrompt = if (defaultTarget == Lang.EN) Lang.JA else Lang.EN

    private var _promptLang by mutableStateOf(loadLang("prompt_lang", defaultPrompt))
    var promptLang: Lang
        get() = _promptLang
        set(value) {
            _promptLang = value
            prefs.edit().putString("prompt_lang", value.name).apply()
        }

    private var _targetLang by mutableStateOf(loadLang("target_lang", defaultTarget))
    var targetLang: Lang
        get() = _targetLang
        set(value) {
            _targetLang = value
            prefs.edit().putString("target_lang", value.name).apply()
            UiText.setFrom(value) // App 語系跟隨答案語言
        }

    private var _soundEnabled by mutableStateOf(prefs.getBoolean("sound_enabled", false))
    var soundEnabled: Boolean
        get() = _soundEnabled
        set(value) {
            _soundEnabled = value
            prefs.edit().putBoolean("sound_enabled", value).apply()
            if (value) speaker.warmUp() else speaker.stop()
        }

    private var _showReading by mutableStateOf(prefs.getBoolean("show_reading", true))
    var showReading: Boolean
        get() = _showReading
        set(value) {
            _showReading = value
            prefs.edit().putBoolean("show_reading", value).apply()
        }

    private var _showFlags by mutableStateOf(prefs.getBoolean("show_flags", true))
    var showFlags: Boolean
        get() = _showFlags
        set(value) {
            _showFlags = value
            prefs.edit().putBoolean("show_flags", value).apply()
        }

    /** 系統語言為簡中：強制使用簡稱、隱藏切換按鈕（避免國旗爭議）。 */
    val forceCodeMode: Boolean = UiText.systemLang() == Lang.ZH_HANS
    val effectiveShowFlags: Boolean get() = _showFlags && !forceCodeMode

    // ---- 篩選條件（記憶體＋SavedStateHandle）----
    var filter: StudyFilter by mutableStateOf(handle.get<Bundle>(KEY_FILTER)?.toFilter() ?: StudyFilter())
        private set

    fun updateFilter(f: StudyFilter) {
        filter = f
        handle[KEY_FILTER] = f.toBundle()
    }

    var studyTags: Set<Long>
        get() = filter.tags
        set(v) = updateFilter(filter.copy(tags = v))
    var includeNeverTested: Boolean
        get() = filter.includeNeverTested
        set(v) = updateFilter(filter.copy(includeNeverTested = v))
    var dueOnly: Boolean
        get() = filter.dueOnly
        set(v) = updateFilter(filter.copy(dueOnly = v))
    var frequentWrongOnly: Boolean
        get() = filter.frequentWrongOnly
        set(v) = updateFilter(filter.copy(frequentWrongOnly = v))
    var wrongMin: Int
        get() = filter.wrongMin
        set(v) = updateFilter(filter.copy(wrongMin = v))
    var wrongUseCorrectAdj: Boolean
        get() = filter.wrongUseCorrectAdj
        set(v) = updateFilter(filter.copy(wrongUseCorrectAdj = v))
    var correctOverOnly: Boolean
        get() = filter.correctOverOnly
        set(v) = updateFilter(filter.copy(correctOverOnly = v))
    var correctMin: Int
        get() = filter.correctMin
        set(v) = updateFilter(filter.copy(correctMin = v))
    var correctUseWrongAdj: Boolean
        get() = filter.correctUseWrongAdj
        set(v) = updateFilter(filter.copy(correctUseWrongAdj = v))
    var quizCount: Int
        get() = filter.quizCount
        set(v) = updateFilter(filter.copy(quizCount = v))

    // ---- 進行中的測驗（SavedStateHandle）----
    var session: QuizSession? by mutableStateOf(handle.get<Bundle>(KEY_SESSION)?.toSession())
        private set

    fun updateSession(s: QuizSession?) {
        session = s
        handle[KEY_SESSION] = s?.toBundle()
    }

    init {
        UiText.setFrom(targetLang)
        if (soundEnabled) speaker.warmUp()
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val s = SeedMerger.reconcile(
                    seed = store.loadSeed(),
                    storedWords = store.loadWords(),
                    storedTags = store.loadTags(),
                    storedStats = store.loadStats(),
                    legacyDirection = promptLang to targetLang
                )
                store.saveAllNow(s)
                s
            }
            apply(loaded)
            ready = true
        }
    }

    private fun apply(s: StoreState) {
        words.clear(); words.addAll(s.words.words)
        tags.clear(); tags.addAll(s.tags.tags)
        seedVersion = s.words.seedVersion
        editedWords = s.words.editedBuiltIns
        deletedWords = s.words.deletedBuiltIns
        editedTags = s.tags.editedBuiltIns
        deletedTags = s.tags.deletedBuiltIns
        _stats = s.stats
        // 測驗中的單字若已不存在（例如匯入後）→ 結束測驗
        val wordIds = s.words.words.mapTo(HashSet()) { it.id }
        session?.let { q -> if (q.deck.any { it !in wordIds }) updateSession(null) }
        val tagIds = s.tags.tags.mapTo(HashSet()) { it.id }
        if (filter.tags.any { it !in tagIds }) updateFilter(filter.copy(tags = filter.tags.filterTo(LinkedHashSet()) { it in tagIds }))
    }

    override fun onCleared() {
        speaker.shutdown()
    }

    // ---- 持久化（主執行緒快照 → 背景寫檔）----
    private fun wordsDoc() = WordsDoc(words.toList(), seedVersion, editedWords, deletedWords)
    private fun tagsDoc() = TagsDoc(tags.toList(), editedTags, deletedTags)
    private fun saveWords() = store.saveWords(wordsDoc())
    private fun saveTags() = store.saveTags(tagsDoc())
    private fun saveStats() = store.saveStats(_stats)

    // ---- 統計 ----
    fun statsOf(wordId: Long, prompt: Lang, target: Lang): WordStats =
        _stats[StatsKey(wordId, prompt, target)] ?: WordStats()

    /** 某單字所有方向的合計。 */
    fun totalStatsOf(wordId: Long): WordStats = totals[wordId] ?: WordStats()

    fun recordAnswer(wordId: Long, prompt: Lang, target: Lang, correct: Boolean) {
        val key = StatsKey(wordId, prompt, target)
        val updated = (_stats[key] ?: WordStats()).answered(correct, System.currentTimeMillis())
        _stats = _stats + (key to updated)
        saveStats()
    }

    /** 清除某單字在此方向的答題紀錄。 */
    fun clearStats(wordId: Long, prompt: Lang, target: Lang) {
        val key = StatsKey(wordId, prompt, target)
        if (key in _stats) {
            _stats = _stats - key
            saveStats()
        }
    }

    // ---- 出題 ----
    fun studyPool(prompt: Lang, target: Lang): List<Word> =
        StudyLogic.pool(words, filter, prompt, target, { statsOf(it, prompt, target) }, System.currentTimeMillis())

    fun baseWords(prompt: Lang, target: Lang): List<Word> =
        StudyLogic.baseWords(words, filter.tags, prompt, target)

    /** 依目前篩選條件開一輪新測驗。 */
    fun startQuiz(prompt: Lang, target: Lang) {
        updateSession(QuizSession(prompt, target, StudyLogic.pickDeck(studyPool(prompt, target), filter.quizCount)))
    }

    fun wordById(id: Long): Word? = wordMap[id]

    // ---- 標籤 ----
    fun tagName(tagId: Long): String = tagById[tagId]?.name(UiText.current).orEmpty()

    fun tagNamesOf(word: Word): List<String> =
        word.tags.mapNotNull { id -> tagById[id]?.name(UiText.current)?.takeIf { it.isNotBlank() } }

    fun tag(id: Long): Tag? = tagById[id]

    fun upsertTag(tag: Tag) {
        val idx = tags.indexOfFirst { it.id == tag.id }
        if (idx >= 0) tags[idx] = tag else tags.add(tag)
        if (tag.builtIn) editedTags = editedTags + tag.id
        saveTags()
    }

    /** 刪除標籤：從所有單字解除關聯（單字保留），並從題組選擇移除。 */
    fun deleteTag(id: Long) {
        val removed = tags.firstOrNull { it.id == id } ?: return
        tags.removeAll { it.id == id }
        if (removed.builtIn) {
            deletedTags = deletedTags + id
            editedTags = editedTags - id
        }
        saveTags()
        var changed = false
        for (i in words.indices) {
            if (id in words[i].tags) {
                words[i] = words[i].copy(tags = words[i].tags - id)
                changed = true
            }
        }
        if (changed) saveWords()
        studyTags = studyTags - id
    }

    fun nextTagId(): Long =
        maxOf(tags.maxOfOrNull { it.id } ?: 0L, SeedMerger.USER_TAG_ID_START - 1) + 1L

    // ---- 單字 ----
    fun upsert(word: Word) {
        val idx = words.indexOfFirst { it.id == word.id }
        if (idx >= 0) words[idx] = word else words.add(word)
        if (SeedMerger.isBuiltInWord(word.id)) editedWords = editedWords + word.id
        saveWords()
    }

    fun delete(id: Long) {
        words.removeAll { it.id == id }
        if (SeedMerger.isBuiltInWord(id)) {
            deletedWords = deletedWords + id
            editedWords = editedWords - id
        }
        saveWords()
        if (_stats.keys.any { it.wordId == id }) {
            _stats = _stats.filterKeys { it.wordId != id }
            saveStats()
        }
    }

    fun nextId(): Long = maxOf(words.maxOfOrNull { it.id } ?: 0L, SeedMerger.USER_WORD_ID_START - 1) + 1L

    // ---- 備份匯出/匯入 ----

    /** 匯出全部資料到使用者選的檔案。 */
    suspend fun exportBackup(uri: Uri): Boolean {
        val backup = Backup(wordsDoc(), tagsDoc(), _stats)
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = JsonCodec.encodeBackup(backup).toString(2).toByteArray(Charsets.UTF_8)
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
            }.isSuccess
        }
    }

    /** 讀取並驗證備份檔（尚未套用）；失敗回傳 null。 */
    suspend fun readBackup(uri: Uri): StoreState? = withContext(Dispatchers.IO) {
        runCatching {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)!!
                .use { it.readBytes().toString(Charsets.UTF_8) }
            val b = JsonCodec.decodeBackup(JSONObject(text))
            // 備份可能來自較舊的種子版本 → 同樣走整合流程
            SeedMerger.reconcile(store.loadSeed(), b.words, b.tags, StatsDoc(b.stats), promptLang to targetLang)
        }.getOrNull()
    }

    /** 以備份內容取代目前全部資料。 */
    fun applyBackup(s: StoreState) {
        apply(s)
        saveWords(); saveTags(); saveStats()
    }

    private companion object {
        const val KEY_FILTER = "filter"
        const val KEY_SESSION = "session"
    }
}

// ---- SavedStateHandle 序列化 ----

private fun StudyFilter.toBundle(): Bundle = Bundle().apply {
    putLongArray("tags", tags.toLongArray())
    putBoolean("never", includeNeverTested)
    putBoolean("due", dueOnly)
    putBoolean("wrongOn", frequentWrongOnly)
    putInt("wrongMin", wrongMin)
    putBoolean("wrongAdj", wrongUseCorrectAdj)
    putBoolean("corrOn", correctOverOnly)
    putInt("corrMin", correctMin)
    putBoolean("corrAdj", correctUseWrongAdj)
    putInt("count", quizCount)
}

private fun Bundle.toFilter() = StudyFilter(
    tags = getLongArray("tags")?.toSet().orEmpty(),
    includeNeverTested = getBoolean("never", true),
    dueOnly = getBoolean("due"),
    frequentWrongOnly = getBoolean("wrongOn"),
    wrongMin = getInt("wrongMin", 2),
    wrongUseCorrectAdj = getBoolean("wrongAdj"),
    correctOverOnly = getBoolean("corrOn"),
    correctMin = getInt("corrMin", 5),
    correctUseWrongAdj = getBoolean("corrAdj"),
    quizCount = getInt("count", -1)
)

private fun QuizSession.toBundle(): Bundle = Bundle().apply {
    putString("prompt", prompt.name)
    putString("target", target.name)
    putLongArray("deck", deck.toLongArray())
    putInt("index", index)
    putIntArray("answered", answered.toIntArray())
    putLongArray("resIds", results.map { it.first }.toLongArray())
    putBooleanArray("resOk", results.map { it.second }.toBooleanArray())
    putBoolean("revealed", revealed)
    putString("override", answerOverride?.name)
}

private fun Bundle.toSession(): QuizSession? = runCatching {
    val ids = getLongArray("resIds")!!
    val oks = getBooleanArray("resOk")!!
    QuizSession(
        prompt = Lang.valueOf(getString("prompt")!!),
        target = Lang.valueOf(getString("target")!!),
        deck = getLongArray("deck")!!.toList(),
        index = getInt("index"),
        answered = getIntArray("answered")!!.toSet(),
        results = ids.indices.map { ids[it] to oks[it] },
        revealed = getBoolean("revealed"),
        answerOverride = getString("override")?.let { Lang.valueOf(it) }
    )
}.getOrNull()
