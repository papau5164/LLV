package com.llv.app.data

import org.json.JSONArray
import org.json.JSONObject

/** words.json 內容：單字＋種子版本＋使用者動過的內建單字（升級合併時保留使用者意圖）。 */
data class WordsDoc(
    val words: List<Word>,
    /** 這份資料最後合併的種子版本。 */
    val seedVersion: Int,
    /** 使用者編輯過的內建單字 id（升級時不被新種子覆蓋）。 */
    val editedBuiltIns: Set<Long> = emptySet(),
    /** 使用者刪除的內建單字 id（升級時不復活）。 */
    val deletedBuiltIns: Set<Long> = emptySet(),
    /** 檔案格式版本（讀取時的原始值；寫出一律為 [JsonCodec.WORDS_FORMAT]）。 */
    val formatVersion: Int = JsonCodec.WORDS_FORMAT
)

/** tags.json 內容。 */
data class TagsDoc(
    val tags: List<Tag>,
    val editedBuiltIns: Set<Long> = emptySet(),
    val deletedBuiltIns: Set<Long> = emptySet()
)

/** stats.json 內容：v2 依「單字＋方向」；legacy＝v1 只依單字 id 的舊統計（待遷移）。 */
data class StatsDoc(
    val stats: Map<StatsKey, WordStats>,
    val legacy: Map<Long, WordStats> = emptyMap()
)

/** 內建種子（assets/seed.json，由 tools/gen_seed.py 產生）。 */
data class Seed(val version: Int, val words: List<Word>, val tags: List<Tag>) {
    val wordIds: Set<Long> by lazy { words.mapTo(HashSet()) { it.id } }
    val tagIds: Set<Long> by lazy { tags.mapTo(HashSet()) { it.id } }
}

/** 匯出/匯入的完整備份。 */
data class Backup(val words: WordsDoc, val tags: TagsDoc, val stats: Map<StatsKey, WordStats>)

/** 所有 JSON 檔的序列化/反序列化（純函式，無 Android 依賴，可單元測試）。 */
object JsonCodec {
    const val WORDS_FORMAT = 6
    const val TAGS_FORMAT = 2
    const val STATS_FORMAT = 2
    const val BACKUP_TYPE = "llv-backup"
    const val BACKUP_FORMAT = 1

    // ---------- 共用 ----------

    private fun longSet(a: JSONArray?): Set<Long> =
        if (a == null) emptySet() else (0 until a.length()).mapTo(LinkedHashSet()) { a.getLong(it) }

    private fun longArr(s: Collection<Long>) = JSONArray().apply { s.sorted().forEach { put(it) } }

    private fun wordFrom(o: JSONObject): Word {
        val formsObj = o.optJSONObject("forms") ?: JSONObject()
        val forms = LinkedHashMap<Lang, WordForm>()
        Lang.entries.forEach { lang ->
            val f = formsObj.optJSONObject(lang.code) ?: return@forEach
            forms[lang] = WordForm(f.optString("text", ""), f.optString("reading", ""))
        }
        return Word(o.getLong("id"), forms, longSet(o.optJSONArray("tags")))
    }

    private fun wordTo(w: Word): JSONObject {
        val formsObj = JSONObject()
        w.forms.forEach { (lang, f) ->
            formsObj.put(lang.code, JSONObject().put("text", f.text).put("reading", f.reading))
        }
        return JSONObject().put("id", w.id).put("forms", formsObj).put("tags", longArr(w.tags))
    }

    private fun tagFrom(o: JSONObject): Tag {
        val namesObj = o.optJSONObject("names") ?: JSONObject()
        val names = LinkedHashMap<Lang, String>()
        Lang.entries.forEach { lang ->
            val v = namesObj.optString(lang.code, "")
            if (v.isNotBlank()) names[lang] = v
        }
        return Tag(o.getLong("id"), names, o.optBoolean("builtIn", false))
    }

    private fun tagTo(t: Tag): JSONObject {
        val namesObj = JSONObject()
        t.names.forEach { (lang, name) -> namesObj.put(lang.code, name) }
        return JSONObject().put("id", t.id).put("names", namesObj).put("builtIn", t.builtIn)
    }

    private fun statsFrom(o: JSONObject) = WordStats(
        correct = o.optInt("correct", 0),
        wrong = o.optInt("wrong", 0),
        lateCorrect = o.optInt("late", 0),
        lastStudied = o.optLong("last", 0L),
        streak = o.optInt("streak", 0),
        due = o.optLong("due", 0L)
    )

    private fun statsTo(s: WordStats) = JSONObject()
        .put("correct", s.correct)
        .put("wrong", s.wrong)
        .put("late", s.lateCorrect)
        .put("last", s.lastStudied)
        .put("streak", s.streak)
        .put("due", s.due)

    private fun <T> list(a: JSONArray, f: (JSONObject) -> T): List<T> =
        List(a.length()) { f(a.getJSONObject(it)) }

    // ---------- words.json ----------

    /** 解析 words.json；v5 以前沒有 seedVersion，視同 v5 種子（v5 起內容即 base_vocabulary_v2）。 */
    fun decodeWords(root: JSONObject): WordsDoc {
        val format = root.optInt("version", 1)
        return WordsDoc(
            words = list(root.getJSONArray("words"), ::wordFrom),
            seedVersion = root.optInt("seedVersion", if (format >= 5) 5 else 0),
            editedBuiltIns = longSet(root.optJSONArray("editedBuiltIns")),
            deletedBuiltIns = longSet(root.optJSONArray("deletedBuiltIns")),
            formatVersion = format
        )
    }

    fun encodeWords(d: WordsDoc): JSONObject = JSONObject()
        .put("version", WORDS_FORMAT)
        .put("seedVersion", d.seedVersion)
        .put("editedBuiltIns", longArr(d.editedBuiltIns))
        .put("deletedBuiltIns", longArr(d.deletedBuiltIns))
        .put("words", JSONArray().apply { d.words.forEach { put(wordTo(it)) } })

    // ---------- tags.json ----------

    fun decodeTags(root: JSONObject) = TagsDoc(
        tags = list(root.getJSONArray("tags"), ::tagFrom),
        editedBuiltIns = longSet(root.optJSONArray("editedBuiltIns")),
        deletedBuiltIns = longSet(root.optJSONArray("deletedBuiltIns"))
    )

    fun encodeTags(d: TagsDoc): JSONObject = JSONObject()
        .put("version", TAGS_FORMAT)
        .put("editedBuiltIns", longArr(d.editedBuiltIns))
        .put("deletedBuiltIns", longArr(d.deletedBuiltIns))
        .put("tags", JSONArray().apply { d.tags.forEach { put(tagTo(it)) } })

    // ---------- stats.json ----------

    /** v1：鍵＝單字 id（放入 legacy 待遷移）；v2：鍵＝"id:PROMPT>TARGET"。 */
    fun decodeStats(root: JSONObject): StatsDoc {
        val obj = root.optJSONObject("stats") ?: JSONObject()
        val stats = LinkedHashMap<StatsKey, WordStats>()
        val legacy = LinkedHashMap<Long, WordStats>()
        obj.keys().forEach { key ->
            val o = obj.optJSONObject(key) ?: return@forEach
            val sk = StatsKey.decode(key)
            if (sk != null) stats[sk] = statsFrom(o)
            else key.toLongOrNull()?.let { legacy[it] = statsFrom(o) }
        }
        return StatsDoc(stats, legacy)
    }

    fun encodeStats(stats: Map<StatsKey, WordStats>): JSONObject {
        val obj = JSONObject()
        stats.forEach { (k, s) -> obj.put(k.encode(), statsTo(s)) }
        return JSONObject().put("version", STATS_FORMAT).put("stats", obj)
    }

    // ---------- seed.json ----------

    fun decodeSeed(root: JSONObject) = Seed(
        version = root.getInt("seedVersion"),
        words = list(root.getJSONArray("words"), ::wordFrom),
        tags = list(root.getJSONArray("tags"), ::tagFrom).map { it.copy(builtIn = true) }
    )

    // ---------- 備份 ----------

    fun encodeBackup(b: Backup): JSONObject = JSONObject()
        .put("type", BACKUP_TYPE)
        .put("version", BACKUP_FORMAT)
        .put("exportedAt", System.currentTimeMillis())
        .put("words", encodeWords(b.words))
        .put("tags", encodeTags(b.tags))
        .put("stats", encodeStats(b.stats))

    /** 解析備份；格式不符時丟出 IllegalArgumentException。 */
    fun decodeBackup(root: JSONObject): Backup {
        require(root.optString("type") == BACKUP_TYPE) { "not an LLV backup" }
        val words = decodeWords(root.getJSONObject("words"))
        val tags = decodeTags(root.getJSONObject("tags"))
        val stats = decodeStats(root.optJSONObject("stats") ?: JSONObject())
        return Backup(words, tags, stats.stats)
    }
}
