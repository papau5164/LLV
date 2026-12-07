package com.llv.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON 檔案持久化（內部儲存）。
 * v3 格式：{ "version": 3, "words": [ { "id": 1001, "forms": { "en": {"text":..,"reading":..}, ... }, "tags": [1] } ] }
 * v2（無 tags）／v1（每語言一直列欄位）會自動升級；升級時移除舊 40 種子單字（id 1~40）並種入旅遊 100 單。
 */
class WordRepository(context: Context) {

    private val file = context.filesDir.resolve("words.json")

    fun load(): MutableList<Word> {
        if (!file.exists()) {
            val seeded = SeedWords.list().toMutableList()
            save(seeded)
            return seeded
        }
        val raw = file.readText()
        val parsed = runCatching {
            if (raw.trimStart().startsWith("[")) parseLegacy(raw) to 1 else parseV3(raw)
        }.getOrElse { SeedWords.list().toMutableList() to 3 }
        val words = parsed.first
        val version = parsed.second

        var changed = false
        if (version < 3) {
            // 一次性升級：移除舊種子單字（id 1~40）、種入新旅遊種子（id 1001~1100）
            val before = words.size
            words.removeAll { it.id in 1L..40L }
            if (words.size != before) changed = true
            val existingIds = words.map { it.id }.toSet()
            SeedWords.list().filter { it.id !in existingIds }.forEach { words.add(it) }
            changed = true
        }
        // 遷移：內建單字（同 id）缺語言/讀音時從 SeedWords 補上（用戶自建單字不動）
        if (migrateFromSeed(words)) changed = true
        if (changed) save(words)
        return words
    }

    /** v3 格式解析（相容 v2：無 tags 欄位時補空集合）。回傳 (單字列表, 檔案版本)。 */
    private fun parseV3(raw: String): Pair<MutableList<Word>, Int> {
        val root = JSONObject(raw)
        val version = root.optInt("version", 2)
        val arr = root.getJSONArray("words")
        val words = MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val formsObj = o.optJSONObject("forms") ?: JSONObject()
            val forms = HashMap<Lang, WordForm>()
            Lang.entries.forEach { lang ->
                val f = formsObj.optJSONObject(lang.code) ?: return@forEach
                forms[lang] = WordForm(
                    text = f.optString("text", ""),
                    reading = f.optString("reading", "")
                )
            }
            val tags = o.optJSONArray("tags")
                ?.let { a -> (0 until a.length()).map { a.getLong(it) }.toSet() }
                ?: emptySet()
            Word(id = o.getLong("id"), forms = forms, tags = tags)
        }
        return words to version
    }

    /** v1 舊格式（每語言一直列欄位）→ 轉成 forms map。 */
    private fun parseLegacy(raw: String): MutableList<Word> {
        val arr = JSONArray(raw)
        return MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val forms = HashMap<Lang, WordForm>()
            o.optString("en", "").ifBlank { null }
                ?.let { forms[Lang.EN] = WordForm(it, o.optString("phonetic", "")) }
            o.optString("ja", "").ifBlank { null }
                ?.let { forms[Lang.JA] = WordForm(it, o.optString("jaKana", "")) }
            o.optString("zh", "").ifBlank { null }
                ?.let { forms[Lang.ZH] = WordForm(it, o.optString("zhBopomofo", "")) }
            o.optString("zhHans", "").ifBlank { null }
                ?.let { forms[Lang.ZH_HANS] = WordForm(it, o.optString("zhPinyin", "")) }
            Word(id = o.getLong("id"), forms = forms)
        }
    }

    /** 從 SeedWords 補齊缺漏的語言/讀音（只比對同 id 的內建單字，不覆蓋用戶編輯）。回傳是否有修改。 */
    private fun migrateFromSeed(words: MutableList<Word>): Boolean {
        val byId = SeedWords.list().associateBy { it.id }
        var migrated = false
        for (i in words.indices) {
            val w = words[i]
            val seed = byId[w.id] ?: continue
            var forms: HashMap<Lang, WordForm>? = null
            var changed = false
            Lang.entries.forEach { lang ->
                val seedForm = seed.forms[lang] ?: return@forEach
                val cur = w.forms[lang] ?: WordForm()
                val text = cur.text.ifBlank { seedForm.text }
                val reading = cur.reading.ifBlank { seedForm.reading }
                if (text != cur.text || reading != cur.reading) {
                    if (forms == null) forms = HashMap(w.forms)
                    forms[lang] = WordForm(text, reading)
                    changed = true
                }
            }
            if (changed && forms != null) {
                words[i] = w.copy(forms = forms)
                migrated = true
            }
        }
        return migrated
    }

    fun save(words: List<Word>) {
        val arr = JSONArray()
        words.forEach { w ->
            val formsObj = JSONObject()
            w.forms.forEach { (lang, form) ->
                formsObj.put(
                    lang.code,
                    JSONObject()
                        .put("text", form.text)
                        .put("reading", form.reading)
                )
            }
            val tagsArr = JSONArray()
            w.tags.forEach { tagsArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("forms", formsObj)
                    .put("tags", tagsArr)
            )
        }
        file.writeText(
            JSONObject()
                .put("version", 3)
                .put("words", arr)
                .toString()
        )
    }
}
