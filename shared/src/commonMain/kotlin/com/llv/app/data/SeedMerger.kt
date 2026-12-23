package com.llv.app.data

/** 啟動時整合後的完整資料，以及哪些檔案需要回寫。 */
data class StoreState(
    val words: WordsDoc,
    val tags: TagsDoc,
    val stats: Map<StatsKey, WordStats>,
    val wordsChanged: Boolean = false,
    val tagsChanged: Boolean = false,
    val statsChanged: Boolean = false,
    /** 匯入備份時的基礎音紀錄（null＝備份裡沒有，保留現有的）。 */
    val phonics: Map<PhonicsKey, WordStats>? = null
)

/**
 * 內建種子與使用者資料的整合（純函式）。
 *
 * 原則：使用者資料絕不整批清除。
 * - 使用者自建單字（id ≥ [USER_WORD_ID_START]）、自建標籤（非 builtIn）一律保留。
 * - 種子版本升級時：沒被使用者動過的內建單字/標籤換成新種子內容；
 *   使用者編輯過的保留原樣；使用者刪除的不復活。
 * - 答題統計保留（只清掉已不存在單字的孤兒統計）。
 */
object SeedMerger {
    /** 使用者自建單字 id 起點；以下皆為內建單字（含歷代種子）。 */
    const val USER_WORD_ID_START = 10_001L

    /**
     * 從這一版種子起，既有語言的內容沒有改過（之後只新增語言）。
     * 舊格式的資料沒有「編輯/刪除」紀錄，內容相同才能跟新種子比對推算；修改既有內容時要調成新版號。
     */
    const val SAME_CONTENT_SINCE = 5

    /** 使用者自建標籤 id 起點。 */
    const val USER_TAG_ID_START = 100L

    fun isBuiltInWord(id: Long) = id < USER_WORD_ID_START

    /**
     * @param legacyDirection v1 統計（不分方向）遷移時歸入的方向（取使用者目前設定的題目→答案語言）。
     */
    fun reconcile(
        seed: Seed,
        storedWords: WordsDoc?,
        storedTags: TagsDoc?,
        storedStats: StatsDoc?,
        legacyDirection: Pair<Lang, Lang>
    ): StoreState {
        // ---- 統計：v1（只依單字 id）→ v2（依方向）----
        var statsChanged = false
        val stats = LinkedHashMap(storedStats?.stats.orEmpty())
        storedStats?.legacy?.forEach { (id, s) ->
            stats.getOrPut(StatsKey(id, legacyDirection.first, legacyDirection.second)) { s }
            statsChanged = true
        }

        var words: WordsDoc
        var tags: TagsDoc
        var wordsChanged = false
        var tagsChanged = false

        when {
            // 首次安裝
            storedWords == null -> {
                words = WordsDoc(seed.words, seed.version)
                tags = if (storedTags == null) TagsDoc(seed.tags) else mergeTags(storedTags, seed)
                wordsChanged = true
                tagsChanged = true
            }
            // v4 以前：當時內建單字 id 與現行種子不對應 → 內建部分換新、使用者自建保留；
            // 內建單字的舊統計因 id 意義不同而捨棄。
            storedWords.formatVersion < 5 -> {
                val userWords = storedWords.words.filter { !isBuiltInWord(it.id) }
                words = WordsDoc(seed.words + userWords, seed.version)
                val userTags = storedTags?.tags.orEmpty().filter { !it.builtIn && it.id !in seed.tagIds }
                tags = TagsDoc(seed.tags + userTags)
                stats.keys.removeAll { isBuiltInWord(it.wordId) }
                wordsChanged = true
                tagsChanged = true
                statsChanged = true
            }
            else -> {
                words = storedWords
                tags = storedTags ?: TagsDoc(seed.tags).also { tagsChanged = true }
                // v5 舊格式沒有「編輯/刪除」紀錄：與同版種子比對推算出來
                if (storedWords.formatVersion < JsonCodec.WORDS_FORMAT && storedWords.seedVersion >= SAME_CONTENT_SINCE) {
                    words = inferWordMeta(words, seed)
                    wordsChanged = true
                }
                if (storedTags != null && storedTags.editedBuiltIns.isEmpty() &&
                    storedTags.deletedBuiltIns.isEmpty() && storedWords.seedVersion >= SAME_CONTENT_SINCE
                ) {
                    val inferred = inferTagMeta(storedTags, seed)
                    if (inferred != storedTags) {
                        tags = inferred
                        tagsChanged = true
                    }
                }
                // 種子升級：合併
                if (words.seedVersion < seed.version) {
                    words = mergeWords(words, seed)
                    tags = mergeTags(tags, seed)
                    wordsChanged = true
                    tagsChanged = true
                }
            }
        }

        // 單字指向已不存在的標籤 → 解除關聯
        val tagIds = tags.tags.mapTo(HashSet()) { it.id }
        if (words.words.any { w -> w.tags.any { it !in tagIds } }) {
            words = words.copy(words = words.words.map { w ->
                if (w.tags.all { it in tagIds }) w else w.copy(tags = w.tags.filterTo(LinkedHashSet()) { it in tagIds })
            })
            wordsChanged = true
        }
        // 孤兒統計（單字已不存在）
        val wordIds = words.words.mapTo(HashSet()) { it.id }
        if (stats.keys.removeAll { it.wordId !in wordIds }) statsChanged = true

        return StoreState(words, tags, stats, wordsChanged, tagsChanged, statsChanged)
    }

    /** 資料裡完全沒出現過的語言＝這次升級才加入的（跟「使用者自己清空某個欄位」區分）。 */
    private fun newLangs(present: Iterable<Lang>): Set<Lang> = Lang.entries.toSet() - present.toSet()

    private fun langsIn(words: List<Word>) = words.filter { isBuiltInWord(it.id) }.flatMap { w -> w.forms.keys.filter(w::hasText) }
    private fun langsIn(tags: Collection<Tag>) = tags.filter { it.builtIn }.flatMap { t -> t.names.filterValues { it.isNotBlank() }.keys }

    /**
     * 種子升級：未動過的內建單字換新；編輯過的保留；刪除的不復活；自建單字保留。
     * 編輯過的單字只補上新加入的語言，而且至少有一種語言還跟種子相同才補——整個改成別的字時，補上的翻譯會是錯的。
     */
    fun mergeWords(stored: WordsDoc, seed: Seed): WordsDoc {
        val byId = stored.words.associateBy { it.id }
        val added = newLangs(langsIn(stored.words))
        val result = ArrayList<Word>(seed.words.size + stored.words.size)
        for (sw in seed.words) {
            if (sw.id in stored.deletedBuiltIns) continue
            val cur = byId[sw.id]
            result += if (cur != null && sw.id in stored.editedBuiltIns) {
                val sameWord = Lang.entries.any { cur.hasText(it) && cur.text(it) == sw.text(it) }
                if (sameWord) cur.copy(forms = sw.forms.filterKeys { it in added } + cur.forms) else cur
            } else sw
        }
        for (w in stored.words) {
            if (w.id in seed.wordIds) continue
            // 新種子已移除的內建單字：使用者編輯過才保留
            if (!isBuiltInWord(w.id) || w.id in stored.editedBuiltIns) result += w
        }
        val resultIds = result.mapTo(HashSet()) { it.id }
        return WordsDoc(
            words = result,
            seedVersion = seed.version,
            editedBuiltIns = stored.editedBuiltIns.filterTo(LinkedHashSet()) { it in resultIds },
            deletedBuiltIns = stored.deletedBuiltIns
        )
    }

    fun mergeTags(stored: TagsDoc, seed: Seed): TagsDoc {
        val byId = stored.tags.associateBy { it.id }
        val added = newLangs(langsIn(stored.tags))
        val result = ArrayList<Tag>()
        for (st in seed.tags) {
            if (st.id in stored.deletedBuiltIns) continue
            val cur = byId[st.id]
            result += if (cur != null && st.id in stored.editedBuiltIns) {
                val sameTag = cur.names.any { (l, name) -> name.isNotBlank() && name == st.names[l] }
                val names = if (sameTag) st.names.filterKeys { it in added } + cur.names else cur.names
                cur.copy(names = names, builtIn = true)
            } else st
        }
        for (t in stored.tags) {
            if (t.id in seed.tagIds) continue
            if (!t.builtIn || t.id in stored.editedBuiltIns) result += t
        }
        return stored.copy(tags = result)
    }

    /** 與內容相同的種子比對（只比資料裡已有的語言）：內容不同＝編輯過；種子有、資料沒有＝刪除過。 */
    fun inferWordMeta(d: WordsDoc, seed: Seed): WordsDoc {
        val seedById = seed.words.associateBy { it.id }
        val present = d.words.mapTo(HashSet()) { it.id }
        val langs = langsIn(d.words).toSet()
        val edited = d.words.filter { w ->
            val s = seedById[w.id]
            s != null && !sameContent(w, s, langs)
        }.mapTo(LinkedHashSet()) { it.id }
        val deleted = seed.wordIds.filterTo(LinkedHashSet()) { it !in present }
        return d.copy(
            editedBuiltIns = d.editedBuiltIns + edited,
            deletedBuiltIns = d.deletedBuiltIns + deleted,
            formatVersion = JsonCodec.WORDS_FORMAT
        )
    }

    fun inferTagMeta(d: TagsDoc, seed: Seed): TagsDoc {
        val seedById = seed.tags.associateBy { it.id }
        val present = d.tags.mapTo(HashSet()) { it.id }
        val langs = langsIn(d.tags).toSet()
        val edited = d.tags.filter { t ->
            val s = seedById[t.id]
            s != null && s.names.filterKeys { it in langs } != t.names.filterKeys { it in langs }
        }.mapTo(LinkedHashSet()) { it.id }
        val deleted = seed.tagIds.filterTo(LinkedHashSet()) { it !in present }
        return d.copy(editedBuiltIns = d.editedBuiltIns + edited, deletedBuiltIns = d.deletedBuiltIns + deleted)
    }

    /** 內容比對（忽略前後空白、忽略空白語言欄位）。 */
    private fun sameContent(a: Word, b: Word, langs: Set<Lang>): Boolean =
        a.tags == b.tags && langs.all { a.text(it) == b.text(it) && a.reading(it) == b.reading(it) }
}
