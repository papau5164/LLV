package com.llv.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Simple JSON-file persistence in internal storage. */
class WordRepository(context: Context) {

    private val file = context.filesDir.resolve("words.json")

    fun load(): MutableList<Word> {
        if (!file.exists()) {
            val seeded = SeedWords.list().toMutableList()
            save(seeded)
            return seeded
        }
        val arr = JSONArray(file.readText())
        val words = MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Word(
                id = o.getLong("id"),
                en = o.getString("en"),
                phonetic = o.optString("phonetic", ""),
                ja = o.getString("ja"),
                jaKana = o.optString("jaKana", ""),
                zh = o.getString("zh")
            )
        }
        // 遷移：舊資料沒有 phonetic 時，從內建單字表比對補上 KK 音標
        val byId = SeedWords.list().associateBy { it.id }
        val byEn = SeedWords.list().associateBy { it.en.lowercase() }
        var migrated = false
        for (i in words.indices) {
            val w = words[i]
            if (w.phonetic.isBlank()) {
                val seed = byId[w.id]?.takeIf { it.en.equals(w.en, ignoreCase = true) }
                    ?: byEn[w.en.lowercase()]
                if (seed != null) {
                    words[i] = w.copy(phonetic = seed.phonetic)
                    migrated = true
                }
            }
        }
        if (migrated) save(words)
        return words
    }

    fun save(words: List<Word>) {
        val arr = JSONArray()
        words.forEach { w ->
            arr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("en", w.en)
                    .put("phonetic", w.phonetic)
                    .put("ja", w.ja)
                    .put("jaKana", w.jaKana)
                    .put("zh", w.zh)
            )
        }
        file.writeText(arr.toString())
    }
}
