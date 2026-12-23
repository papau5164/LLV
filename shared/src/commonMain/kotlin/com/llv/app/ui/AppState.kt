package com.llv.app.ui

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.llv.app.chat.ChatTrainer
import com.llv.app.data.Backup
import com.llv.app.data.JsonCodec
import com.llv.app.data.Lang
import com.llv.app.data.LocalStore
import com.llv.app.data.PhonicsGroup
import com.llv.app.data.PhonicsKey
import com.llv.app.data.PhonicsQuiz
import com.llv.app.data.PhonicsSession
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
import com.llv.app.data.WordForm
import com.llv.app.data.WordStats
import com.llv.app.data.WordsDoc
import com.llv.app.llm.LlmClient
import com.llv.app.llm.LlmSettings
import com.llv.app.platform.Platform
import com.llv.app.platform.Speaker
import com.llv.app.platform.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * App 狀態（ViewModel）：旋轉螢幕、切換深色模式時保留；
 * 篩選條件與進行中的測驗另存於 [SavedStateHandle]（JSON 字串），App 在背景被系統回收後也能還原。
 * 平台相關功能（檔案、設定、朗讀）透過 [Platform] 注入，Android / iOS 共用同一份邏輯。
 * 資料檔在背景讀寫（見 [LocalStore]），啟動讀檔完成前 [ready]＝false。
 */
class AppState(platform: Platform, private val handle: SavedStateHandle) : ViewModel() {
    private val store = LocalStore(platform.files)
    val speaker: Speaker = platform.createSpeaker()

    private val http = platform.createHttpClient()

    /** LLM 供應商與模型（對話訓練用）。 */
    val llm = LlmSettings(platform.secrets, LlmClient(http), store::saveLlm)

    /** 對話訓練。 */
    val chat = ChatTrainer(viewModelScope, llm::chat, store::saveChats)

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

    // ---- 使用者設定（Android：SharedPreferences；iOS：NSUserDefaults）----
    private val prefs = platform.settings

    private fun loadLang(key: String, default: Lang): Lang =
        runCatching { Lang.valueOf(prefs.getString(key) ?: default.name) }.getOrDefault(default)

    /** 首次預設：答案語言跟隨系統語言；答案為英文時題目預設日文，否則英文。 */
    private val defaultTarget = UiText.systemLang()
    private val defaultPrompt = if (defaultTarget == Lang.EN) Lang.JA else Lang.EN

    private var _promptLang by mutableStateOf(loadLang("prompt_lang", defaultPrompt))
    var promptLang: Lang
        get() = _promptLang
        set(value) {
            _promptLang = value
            prefs.putString("prompt_lang", value.name)
        }

    private var _targetLang by mutableStateOf(loadLang("target_lang", defaultTarget))
    var targetLang: Lang
        get() = _targetLang
        set(value) {
            _targetLang = value
            prefs.putString("target_lang", value.name)
            UiText.setFrom(value) // App 語系跟隨答案語言
        }

    private var _soundEnabled by mutableStateOf(prefs.getBoolean("sound_enabled", false))
    var soundEnabled: Boolean
        get() = _soundEnabled
        set(value) {
            _soundEnabled = value
            prefs.putBoolean("sound_enabled", value)
            if (value) speaker.warmUp() else speaker.stop()
        }

    private var _showReading by mutableStateOf(prefs.getBoolean("show_reading", true))
    var showReading: Boolean
        get() = _showReading
        set(value) {
            _showReading = value
            prefs.putBoolean("show_reading", value)
        }

    private var _showFlags by mutableStateOf(prefs.getBoolean("show_flags", true))
    var showFlags: Boolean
        get() = _showFlags
        set(value) {
            _showFlags = value
            prefs.putBoolean("show_flags", value)
        }

    /** 系統語言為簡中：強制使用簡稱、隱藏切換按鈕（避免國旗爭議）。 */
    val forceCodeMode: Boolean = UiText.systemLang() == Lang.ZH_HANS
    val effectiveShowFlags: Boolean get() = _showFlags && !forceCodeMode

    // ---- 基礎音 ----
    /** 答題紀錄（與單字分開，存在 phonics.json）。 */
    var phonicsStats by mutableStateOf<Map<PhonicsKey, WordStats>>(emptyMap())
        private set

    /** 基礎音頁目前的語言；預設為學習中的語言。 */
    private var _phonicsLang by mutableStateOf(loadLang("phonics_lang", _promptLang))
    var phonicsLang: Lang
        get() = _phonicsLang
        set(value) {
            _phonicsLang = value
            prefs.putString("phonics_lang", value.name)
        }

    /** 顯示另一種寫法（片假名／小寫）。 */
    private var _phonicsAlt by mutableStateOf(prefs.getBoolean("phonics_alt", false))
    var phonicsAlt: Boolean
        get() = _phonicsAlt
        set(value) {
            _phonicsAlt = value
            prefs.putBoolean("phonics_alt", value)
        }

    /** 聽音練習顯示字幕（讀音）。 */
    private var _phonicsSubtitle by mutableStateOf(prefs.getBoolean("phonics_subtitle", true))
    var phonicsSubtitle: Boolean
        get() = _phonicsSubtitle
        set(value) {
            _phonicsSubtitle = value
            prefs.putBoolean("phonics_subtitle", value)
        }

    /** 上次選的練習範圍；第一次使用時預設第一個分類。 */
    fun phonicsRanges(lang: Lang): Set<String> =
        prefs.getString("phonics_ranges_${lang.name}")?.split(',')?.filterTo(LinkedHashSet()) { it.isNotEmpty() }
            ?: PhonicsGroup.entries.firstOrNull { it.lang == lang }?.let(PhonicsQuiz::rangesOf).orEmpty()

    fun savePhonicsRanges(lang: Lang, ranges: Set<String>) =
        prefs.putString("phonics_ranges_${lang.name}", ranges.joinToString(","))

    var phonicsSession: PhonicsSession? by mutableStateOf(
        restore(KEY_PHONICS, PhonicsSession.serializer())
            // App 改版後符號可能已不存在
            ?.takeIf { s -> s.questions.all { q -> (q.options + q.itemId).all { it in PhonicsQuiz.byId } } }
    )
        private set

    fun updatePhonicsSession(s: PhonicsSession?) {
        phonicsSession = s
        handle[KEY_PHONICS] = s?.let { Json.encodeToString(PhonicsSession.serializer(), it) }
    }

    /** 作答：記錄統計並更新這輪練習；已作答過則不動作。 */
    fun answerPhonics(option: String) {
        val s = phonicsSession ?: return
        val q = s.current ?: return
        val answered = s.answer(option)
        if (answered == s) return
        val key = PhonicsKey(q.itemId, s.mode, q.alt)
        phonicsStats = phonicsStats + (key to (phonicsStats[key] ?: WordStats()).answered(option == q.itemId, nowMillis()))
        store.savePhonics(phonicsStats)
        updatePhonicsSession(answered)
    }

    // ---- 對話訓練 ----
    /** 自動朗讀 AI 的句子（與單字測驗的靜音設定分開）。 */
    private var _chatSpeak by mutableStateOf(prefs.getBoolean("chat_speak", true))
    var chatSpeak: Boolean
        get() = _chatSpeak
        set(value) {
            _chatSpeak = value
            prefs.putBoolean("chat_speak", value)
        }

    /** 顯示 AI 句子的文字（關閉＝練聽力）。 */
    private var _chatSubtitle by mutableStateOf(prefs.getBoolean("chat_subtitle", true))
    var chatSubtitle: Boolean
        get() = _chatSubtitle
        set(value) {
            _chatSubtitle = value
            prefs.putBoolean("chat_subtitle", value)
        }

    /**
     * 「對話收藏」標籤：先用記住的 id（使用者可能改過名稱），再用名稱找（例如從備份還原）。
     * 建成一般標籤而不是內建標籤：種子升級會移除不在種子裡的內建標籤。
     */
    private fun favoriteTag(): Tag? =
        prefs.getString(KEY_FAVORITE_TAG)?.toLongOrNull()?.let { tagById[it] }
            ?: tags.firstOrNull { t -> t.names.any { (l, name) -> name == favoriteNames[l] } }

    private val favoriteNames by lazy { UiText.allLanguages(ChatText.FAVORITE_TAG) }

    fun isPhraseSaved(lang: Lang, text: String): Boolean {
        val tag = favoriteTag() ?: return false
        return words.any { tag.id in it.tags && it.text(lang) == text.trim() }
    }

    /** 把對話中的句子存進單字庫，跟單字一起複習；標籤第一次使用時建立。 */
    fun savePhrase(lang: Lang, text: String, reading: String, explain: Lang, translation: String) {
        if (isPhraseSaved(lang, text)) return
        val tag = favoriteTag() ?: Tag(nextTagId(), favoriteNames).also { upsertTag(it) }
        prefs.putString(KEY_FAVORITE_TAG, tag.id.toString())
        val forms = mapOf(lang to WordForm(text.trim(), reading.trim()), explain to WordForm(translation.trim()))
        upsert(Word(nextId(), forms, setOf(tag.id)))
    }

    // ---- 篩選條件（記憶體＋SavedStateHandle）----
    var filter: StudyFilter by mutableStateOf(restore(KEY_FILTER, StudyFilter.serializer()) ?: StudyFilter())
        private set

    fun updateFilter(f: StudyFilter) {
        filter = f
        handle[KEY_FILTER] = Json.encodeToString(StudyFilter.serializer(), f)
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
    var session: QuizSession? by mutableStateOf(restore(KEY_SESSION, QuizSession.serializer()))
        private set

    fun updateSession(s: QuizSession?) {
        session = s
        handle[KEY_SESSION] = s?.let { Json.encodeToString(QuizSession.serializer(), it) }
    }

    /** 從 SavedStateHandle 還原；格式不符（例如 App 改版）時當作沒有。 */
    private fun <T> restore(key: String, serializer: kotlinx.serialization.KSerializer<T>): T? =
        handle.get<String>(key)?.let { runCatching { Json.decodeFromString(serializer, it) }.getOrNull() }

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
                Triple(s.copy(phonics = store.loadPhonics()), store.loadLlm(), store.loadChats())
            }
            apply(loaded.first)
            loaded.second?.let(llm::load)
            loaded.third?.let(chat::load)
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
        s.phonics?.let { phonicsStats = it }
        // 測驗中的單字若已不存在（例如匯入後）→ 結束測驗
        val wordIds = s.words.words.mapTo(HashSet()) { it.id }
        session?.let { q -> if (q.deck.any { it !in wordIds }) updateSession(null) }
        val tagIds = s.tags.tags.mapTo(HashSet()) { it.id }
        if (filter.tags.any { it !in tagIds }) updateFilter(filter.copy(tags = filter.tags.filterTo(LinkedHashSet()) { it in tagIds }))
    }

    override fun onCleared() {
        speaker.shutdown()
        http.close()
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
        val updated = (_stats[key] ?: WordStats()).answered(correct, nowMillis())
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
        StudyLogic.pool(words, filter, prompt, target, { statsOf(it, prompt, target) }, nowMillis())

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

    // ---- 備份匯出/匯入（檔案選擇由畫面透過 BackupFiles 處理） ----

    /** 全部資料的備份 JSON（縮排，方便人工檢視）。 */
    fun backupJson(): String = JsonCodec.pretty(JsonCodec.encodeBackup(Backup(wordsDoc(), tagsDoc(), _stats, phonicsStats)))

    /** 解析並驗證備份檔（尚未套用）；失敗回傳 null。 */
    suspend fun parseBackup(text: String): StoreState? = withContext(Dispatchers.Default) {
        runCatching {
            val b = JsonCodec.decodeBackup(JsonCodec.parse(text))
            // 備份可能來自較舊的種子版本 → 同樣走整合流程
            SeedMerger.reconcile(
                withContext(Dispatchers.IO) { store.loadSeed() },
                b.words, b.tags, StatsDoc(b.stats), promptLang to targetLang
            ).copy(phonics = b.phonics)
        }.getOrNull()
    }

    /** 以備份內容取代目前全部資料。 */
    fun applyBackup(s: StoreState) {
        // 備份裡同樣的 id 可能是別的標籤，改用名稱重新找
        prefs.putString(KEY_FAVORITE_TAG, "")
        apply(s)
        saveWords(); saveTags(); saveStats()
        store.savePhonics(phonicsStats)
    }

    private companion object {
        const val KEY_FILTER = "filter"
        const val KEY_FAVORITE_TAG = "favorite_tag"
        const val KEY_PHONICS = "phonics_session"
        const val KEY_SESSION = "session"
    }
}
