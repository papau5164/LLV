package com.llv.app.data

import com.llv.app.platform.nowMillis
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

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
data class Backup(
    val words: WordsDoc,
    val tags: TagsDoc,
    val stats: Map<StatsKey, WordStats>,
    /** 基礎音答題紀錄；null＝舊版備份，沒有這個欄位。 */
    val phonics: Map<PhonicsKey, WordStats>? = null
)

/**
 * 所有 JSON 檔的序列化/反序列化（純函式，跨平台，可單元測試）。
 * 檔案格式與舊版（org.json）完全相同：Android / iOS 的資料檔與備份檔互通。
 */
object JsonCodec {
    const val WORDS_FORMAT = 6
    const val TAGS_FORMAT = 2
    const val STATS_FORMAT = 2
    const val PHONICS_FORMAT = 1
    const val BACKUP_TYPE = "llv-backup"
    const val BACKUP_FORMAT = 1

    private val prettyJson = Json { prettyPrint = true }

    /** 解析 JSON 文字；根節點不是物件時丟出 IllegalArgumentException。 */
    fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    /** 縮排輸出（備份檔用，方便人工檢視）。 */
    fun pretty(o: JsonObject): String = prettyJson.encodeToString(JsonObject.serializer(), o)

    // ---------- 共用（讀取規則比照 org.json 的 opt*：缺少或型別不符時用預設值） ----------

    private fun JsonObject.obj(k: String) = this[k] as? JsonObject
    private fun JsonObject.arr(k: String) = this[k] as? JsonArray
    private fun JsonObject.prim(k: String): JsonPrimitive? = (this[k] as? JsonPrimitive)?.takeUnless { it is JsonNull }

    private fun JsonPrimitive.asLong(): Long? = longOrNull ?: content.toDoubleOrNull()?.toLong()

    private fun JsonObject.optLong(k: String, d: Long = 0L) = prim(k)?.asLong() ?: d
    private fun JsonObject.optInt(k: String, d: Int = 0) = prim(k)?.asLong()?.toInt() ?: d
    private fun JsonObject.optString(k: String, d: String = "") = prim(k)?.content ?: d
    private fun JsonObject.optBoolean(k: String, d: Boolean = false) = prim(k)?.booleanOrNull ?: d

    private fun JsonObject.getLong(k: String): Long =
        prim(k)?.asLong() ?: throw IllegalArgumentException("missing number \"$k\"")

    private fun JsonObject.getObj(k: String): JsonObject =
        obj(k) ?: throw IllegalArgumentException("missing object \"$k\"")

    private fun JsonObject.getArr(k: String): JsonArray =
        arr(k) ?: throw IllegalArgumentException("missing array \"$k\"")

    private fun longSet(a: JsonArray?): Set<Long> =
        a?.mapNotNullTo(LinkedHashSet()) { (it as? JsonPrimitive)?.asLong() } ?: emptySet()

    private fun longArr(s: Collection<Long>): JsonArray = buildJsonArray { s.sorted().forEach { add(JsonPrimitive(it)) } }

    private fun wordFrom(o: JsonObject): Word {
        val formsObj = o.obj("forms") ?: JsonObject(emptyMap())
        val forms = LinkedHashMap<Lang, WordForm>()
        Lang.entries.forEach { lang ->
            val f = formsObj.obj(lang.code) ?: return@forEach
            forms[lang] = WordForm(f.optString("text"), f.optString("reading"))
        }
        return Word(o.getLong("id"), forms, longSet(o.arr("tags")))
    }

    private fun wordTo(w: Word): JsonObject = buildJsonObject {
        put("id", w.id)
        put("forms", buildJsonObject {
            w.forms.forEach { (lang, f) ->
                put(lang.code, buildJsonObject {
                    put("text", f.text)
                    put("reading", f.reading)
                })
            }
        })
        put("tags", longArr(w.tags))
    }

    private fun tagFrom(o: JsonObject): Tag {
        val namesObj = o.obj("names") ?: JsonObject(emptyMap())
        val names = LinkedHashMap<Lang, String>()
        Lang.entries.forEach { lang ->
            val v = namesObj.optString(lang.code)
            if (v.isNotBlank()) names[lang] = v
        }
        return Tag(o.getLong("id"), names, o.optBoolean("builtIn"))
    }

    private fun tagTo(t: Tag): JsonObject = buildJsonObject {
        put("id", t.id)
        put("names", buildJsonObject { t.names.forEach { (lang, name) -> put(lang.code, name) } })
        put("builtIn", t.builtIn)
    }

    private fun statsFrom(o: JsonObject) = WordStats(
        correct = o.optInt("correct"),
        wrong = o.optInt("wrong"),
        lateCorrect = o.optInt("late"),
        lastStudied = o.optLong("last"),
        streak = o.optInt("streak"),
        due = o.optLong("due")
    )

    private fun statsTo(s: WordStats): JsonObject = buildJsonObject {
        put("correct", s.correct)
        put("wrong", s.wrong)
        put("late", s.lateCorrect)
        put("last", s.lastStudied)
        put("streak", s.streak)
        put("due", s.due)
    }

    private fun <T> list(a: JsonArray, f: (JsonObject) -> T): List<T> =
        a.map { f(it as? JsonObject ?: throw IllegalArgumentException("array item is not an object")) }

    private fun objArr(items: List<JsonElement>) = JsonArray(items)

    // ---------- words.json ----------

    /** 解析 words.json；v5 以前沒有 seedVersion，視同 v5 種子（v5 起內容即 base_vocabulary_v2）。 */
    fun decodeWords(root: JsonObject): WordsDoc {
        val format = root.optInt("version", 1)
        return WordsDoc(
            words = list(root.getArr("words"), ::wordFrom),
            seedVersion = root.optInt("seedVersion", if (format >= 5) 5 else 0),
            editedBuiltIns = longSet(root.arr("editedBuiltIns")),
            deletedBuiltIns = longSet(root.arr("deletedBuiltIns")),
            formatVersion = format
        )
    }

    fun encodeWords(d: WordsDoc): JsonObject = buildJsonObject {
        put("version", WORDS_FORMAT)
        put("seedVersion", d.seedVersion)
        put("editedBuiltIns", longArr(d.editedBuiltIns))
        put("deletedBuiltIns", longArr(d.deletedBuiltIns))
        put("words", objArr(d.words.map(::wordTo)))
    }

    // ---------- tags.json ----------

    fun decodeTags(root: JsonObject) = TagsDoc(
        tags = list(root.getArr("tags"), ::tagFrom),
        editedBuiltIns = longSet(root.arr("editedBuiltIns")),
        deletedBuiltIns = longSet(root.arr("deletedBuiltIns"))
    )

    fun encodeTags(d: TagsDoc): JsonObject = buildJsonObject {
        put("version", TAGS_FORMAT)
        put("editedBuiltIns", longArr(d.editedBuiltIns))
        put("deletedBuiltIns", longArr(d.deletedBuiltIns))
        put("tags", objArr(d.tags.map(::tagTo)))
    }

    // ---------- stats.json ----------

    /** v1：鍵＝單字 id（放入 legacy 待遷移）；v2：鍵＝"id:PROMPT>TARGET"。 */
    fun decodeStats(root: JsonObject): StatsDoc {
        val obj = root.obj("stats") ?: JsonObject(emptyMap())
        val stats = LinkedHashMap<StatsKey, WordStats>()
        val legacy = LinkedHashMap<Long, WordStats>()
        obj.forEach { (key, value) ->
            val o = value as? JsonObject ?: return@forEach
            val sk = StatsKey.decode(key)
            if (sk != null) stats[sk] = statsFrom(o)
            else key.toLongOrNull()?.let { legacy[it] = statsFrom(o) }
        }
        return StatsDoc(stats, legacy)
    }

    fun encodeStats(stats: Map<StatsKey, WordStats>): JsonObject = buildJsonObject {
        put("version", STATS_FORMAT)
        put("stats", buildJsonObject { stats.forEach { (k, s) -> put(k.encode(), statsTo(s)) } })
    }

    // ---------- phonics.json ----------

    fun decodePhonics(root: JsonObject): Map<PhonicsKey, WordStats> {
        val result = LinkedHashMap<PhonicsKey, WordStats>()
        root.obj("stats")?.forEach { (key, value) ->
            val k = PhonicsKey.decode(key) ?: return@forEach
            result[k] = statsFrom(value as? JsonObject ?: return@forEach)
        }
        return result
    }

    fun encodePhonics(stats: Map<PhonicsKey, WordStats>): JsonObject = buildJsonObject {
        put("version", PHONICS_FORMAT)
        put("stats", buildJsonObject { stats.forEach { (k, s) -> put(k.encode(), statsTo(s)) } })
    }

    // ---------- seed.json ----------

    fun decodeSeed(root: JsonObject) = Seed(
        version = root.getLong("seedVersion").toInt(),
        words = list(root.getArr("words"), ::wordFrom),
        tags = list(root.getArr("tags"), ::tagFrom).map { it.copy(builtIn = true) }
    )

    // ---------- 備份 ----------

    fun encodeBackup(b: Backup): JsonObject = buildJsonObject {
        put("type", BACKUP_TYPE)
        put("version", BACKUP_FORMAT)
        put("exportedAt", nowMillis())
        put("words", encodeWords(b.words))
        put("tags", encodeTags(b.tags))
        put("stats", encodeStats(b.stats))
        b.phonics?.let { put("phonics", encodePhonics(it)) }
    }

    /** 解析備份；格式不符時丟出 IllegalArgumentException。 */
    fun decodeBackup(root: JsonObject): Backup {
        require(root.optString("type") == BACKUP_TYPE) { "not an LLV backup" }
        val words = decodeWords(root.getObj("words"))
        val tags = decodeTags(root.getObj("tags"))
        val stats = decodeStats(root.obj("stats") ?: JsonObject(emptyMap()))
        return Backup(words, tags, stats.stats, root.obj("phonics")?.let(::decodePhonics))
    }
}
