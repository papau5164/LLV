package com.llv.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 標籤目錄持久化（tags.json）。首次啟動自動種入內建標籤（五大類別：數字/時間/顏色/日常/旅遊）。 */
class TagRepository(context: Context) {

    private val file = context.filesDir.resolve("tags.json")

    fun load(): MutableList<Tag> {
        if (!file.exists()) {
            val seeded = SeedTags.builtIn().toMutableList()
            save(seeded)
            return seeded
        }
        return runCatching { parse(file.readText()) }
            .getOrElse { SeedTags.builtIn().toMutableList() }
    }

    private fun parse(raw: String): MutableList<Tag> {
        val arr = JSONObject(raw).getJSONArray("tags")
        return MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val namesObj = o.optJSONObject("names") ?: JSONObject()
            val names = HashMap<Lang, String>()
            Lang.entries.forEach { lang ->
                val v = namesObj.optString(lang.code, "")
                if (v.isNotBlank()) names[lang] = v
            }
            Tag(o.getLong("id"), names, o.optBoolean("builtIn", false))
        }
    }

    fun save(tags: List<Tag>) {
        val arr = JSONArray()
        tags.forEach { t ->
            val namesObj = JSONObject()
            t.names.forEach { (lang, name) -> namesObj.put(lang.code, name) }
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("names", namesObj)
                    .put("builtIn", t.builtIn)
            )
        }
        file.writeText(
            JSONObject()
                .put("version", 1)
                .put("tags", arr)
                .toString()
        )
    }
}
