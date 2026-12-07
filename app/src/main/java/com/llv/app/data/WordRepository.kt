package com.llv.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON 檔案持久化（內部儲存）。
 * v2 格式：{ "version": 2, "words": [ { "id": 1, "forms": { "en": {"text":..,"reading":..}, ... } } ] }
 * 舊版 v1（每語言一直列欄位）會自動轉換為 v2。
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
        val words = runCatching {
            if (raw.trimStart().startsWith("[")) parseLegacy(raw) else parseV2(raw)
        }.getOrElse { SeedWords.list().toMutableList() }
        // 遷移：內建單字缺語言/讀音時從 SeedWords 比對補上（用戶自建單字不動）
        if (migrateFromSeed(words)) save(words)
        return words
    }

    /** v2 格式解析。 */
    private fun parseV2(raw: String): MutableList<Word> {
        val arr = JSONObject(raw).getJSONArray("words")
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
            Word(id = o.getLong("id"), forms = forms)
        }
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

    /** 從 SeedWords 補齊缺漏的語言/讀音（只比對內建單字：id＋英文相符）。回傳是否有修改。 */
    private fun migrateFromSeed(words: MutableList<Word>): Boolean {
        val seeds = SeedWords.list()
        val byId = seeds.associateBy { it.id }
        val byEn = seeds.associateBy { it.text(Lang.EN).lowercase() }
        var migrated = false
        for (i in words.indices) {
            val w = words[i]
            val seed = byId[w.id]?.takeIf { it.text(Lang.EN).equals(w.text(Lang.EN), ignoreCase = true) }
                ?: byEn[w.text(Lang.EN).lowercase()]
            if (seed == null) continue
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
            arr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("forms", formsObj)
            )
        }
        file.writeText(
            JSONObject()
                .put("version", 2)
                .put("words", arr)
                .toString()
        )
    }
}
