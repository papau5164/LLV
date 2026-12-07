package com.llv.app.data

import android.content.Context
import org.json.JSONObject

/**
 * 答題統計持久化（stats.json）：{ wordId → {correct, wrong, lastStudied} }。
 * 與單字內容分離：每次作答只寫这个小檔，不動 words.json。
 */
class StatsRepository(context: Context) {

    private val file = context.filesDir.resolve("stats.json")

    fun load(): Map<Long, WordStats> = runCatching {
        val root = JSONObject(file.readText())
        val obj = root.optJSONObject("stats") ?: JSONObject()
        val map = HashMap<Long, WordStats>()
        obj.keys().forEach { key ->
            val id = key.toLongOrNull() ?: return@forEach
            val o = obj.getJSONObject(key)
            map[id] = WordStats(
                correct = o.optInt("correct", 0),
                wrong = o.optInt("wrong", 0),
                lateCorrect = o.optInt("late", 0),
                lastStudied = o.optLong("last", 0L)
            )
        }
        map
    }.getOrElse { emptyMap() }

    fun save(stats: Map<Long, WordStats>) {
        val obj = JSONObject()
        stats.forEach { (id, s) ->
            obj.put(
                id.toString(),
                JSONObject()
                    .put("correct", s.correct)
                    .put("wrong", s.wrong)
                    .put("late", s.lateCorrect)
                    .put("last", s.lastStudied)
            )
        }
        file.writeText(
            JSONObject()
                .put("version", 1)
                .put("stats", obj)
                .toString()
        )
    }
}
