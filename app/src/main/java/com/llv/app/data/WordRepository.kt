package com.llv.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON 檔案持久化（內部儲存）。
 * v4 格式：{ "version": 4, "words": [ { "id": 2, "forms": { "en": {"text":..,"reading":..}, ... }, "tags": [1] } ] }
 * 舊版（v1~v3）由 AppState 於啟動時一次性全重置（清空舊單字/標籤/統計，種入新種子資料）。
 */
class WordRepository(context: Context) {

    private val file = context.filesDir.resolve("words.json")

    /** 是否需要 v4 全重置：既有檔案版本 < 4（或無法解析，如 v1 陣列格式）。 */
    fun needsSeedReset(): Boolean {
        if (!file.exists()) return false
        return runCatching {
            JSONObject(file.readText()).optInt("version", 1) < 4
        }.getOrDefault(true)
    }

    fun load(): MutableList<Word> {
        if (!file.exists()) {
            val seeded = SeedWords.list().toMutableList()
            save(seeded)
            return seeded
        }
        val raw = file.readText()
        val version = runCatching { JSONObject(raw).optInt("version", 1) }.getOrDefault(1)
        // v<4 或解析失敗：退回種子資料（正常情況下 AppState 已先做全重置）
        val words = if (version < 4) SeedWords.list().toMutableList()
        else runCatching { parse(raw) }.getOrElse { SeedWords.list().toMutableList() }
        var changed = version < 4
        // 遷移：內建單字（同 id）缺語言/讀音時從 SeedWords 補上（用戶自建單字不動）
        if (migrateFromSeed(words)) changed = true
        if (changed) save(words)
        return words
    }

    private fun parse(raw: String): MutableList<Word> {
        val root = JSONObject(raw)
        val arr = root.getJSONArray("words")
        return MutableList(arr.length()) { i ->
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
                .put("version", 4)
                .put("words", arr)
                .toString()
        )
    }
}
