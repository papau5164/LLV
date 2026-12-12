package com.llv.app.data

import java.util.Locale

/** 文字系統：決定提示文字方向等（CJK 直排／拉丁文字旋轉）。 */
enum class Script { CJK, LATIN }

/**
 * 語言中繼資料：所有語言相關的靜態資訊集中在這裡。
 * 新增語言只需加一個 enum 值並補齊中繼資料，不必修改各畫面的 when 分支。
 */
enum class Lang(
    val code: String,          // IETF 語言代碼（同時作為 JSON key）
    val label: String,         // 本名（語言自身名稱，不隨 UI 語系）
    val flag: String,          // 國旗 emoji
    val shortCode: String,     // 英文簡稱（國旗关闭時顯示）
    val ttsLocale: Locale,     // TTS 發音 locale
    val script: Script,        // 文字系統
    val speakReading: Boolean, // 發音時是否優先使用讀音（如日文假名）
    val hello: String          // 語音回饋用的問候語（該語言自身）
) {
    EN("en", "English", "🇬🇧", "EN", Locale.US, Script.LATIN, false, "Hello"),
    JA("ja", "日本語", "🇯🇵", "JP", Locale.JAPAN, Script.CJK, true, "こんにちは"),
    ZH("zh", "中文", "🇹🇼", "TC", Locale.TRADITIONAL_CHINESE, Script.CJK, false, "哈囉"),
    ZH_HANS("zh-Hans", "简中", "🇨🇳", "SC", Locale.SIMPLIFIED_CHINESE, Script.CJK, false, "你好")
}

/** 單一語言的單字文字＋讀音（如英文＋KK音標、日文＋假名、繁中＋注音、簡中＋拼音）。 */
data class WordForm(val text: String = "", val reading: String = "")

/**
 * 標籤（題組）：如「旅遊」「職場」。名稱多語系（隨 App 語系顯示）。
 * 多對多設計：標籤不複製單字，單字只存所屬標籤 id 集合。
 */
data class Tag(
    val id: Long,
    val names: Map<Lang, String>,
    val builtIn: Boolean = false
) {
    /** 顯示名稱：目前語系 → 英文 → 任何非空名稱。 */
    fun name(lang: Lang): String =
        names[lang]?.takeIf { it.isNotBlank() }
            ?: names[Lang.EN]?.takeIf { it.isNotBlank() }
            ?: names.values.firstOrNull { it.isNotBlank() }
            ?: ""
}

/**
 * 單一單字（在某個測驗方向）的答題統計＋間隔複習（SRS）狀態。
 * streak＝目前連續答對次數；due＝下次該複習的時間（epoch ms，0＝立即）。
 */
data class WordStats(
    val correct: Int = 0,
    val wrong: Int = 0,
    /** 曾答錯後、又答對的次數。 */
    val lateCorrect: Int = 0,
    val lastStudied: Long = 0L,
    val streak: Int = 0,
    val due: Long = 0L
) {
    val total: Int get() = correct + wrong

    /** 是否到期該複習：從未測驗或 due 已到。 */
    fun isDue(now: Long): Boolean = total == 0 || due <= now

    /** 作答後的新統計：答對→連續次數＋1、依階梯延後下次複習；答錯→連續歸零、立即到期。 */
    fun answered(correct: Boolean, now: Long): WordStats =
        if (correct) {
            val s = streak + 1
            copy(
                correct = this.correct + 1,
                lateCorrect = if (wrong > 0) lateCorrect + 1 else lateCorrect,
                lastStudied = now,
                streak = s,
                due = now + intervalDays(s) * DAY_MS
            )
        } else {
            copy(wrong = wrong + 1, lastStudied = now, streak = 0, due = now)
        }

    operator fun plus(o: WordStats) = WordStats(
        correct + o.correct, wrong + o.wrong, lateCorrect + o.lateCorrect,
        maxOf(lastStudied, o.lastStudied), maxOf(streak, o.streak), minOf(due, o.due)
    )

    companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000

        /** Leitner 式複習間隔（天）：連續答對 1→1、2→3、3→7、4→14、5→30、6+→60。 */
        fun intervalDays(streak: Int): Long = when {
            streak <= 0 -> 0
            streak == 1 -> 1
            streak == 2 -> 3
            streak == 3 -> 7
            streak == 4 -> 14
            streak == 5 -> 30
            else -> 60
        }
    }
}

/** 統計鍵：單字＋測驗方向（題目語言→答案語言）。不同方向的熟練度分開計算。 */
data class StatsKey(val wordId: Long, val prompt: Lang, val target: Lang) {
    fun encode(): String = "$wordId:${prompt.name}>${target.name}"

    companion object {
        fun decode(s: String): StatsKey? {
            val colon = s.indexOf(':')
            val arrow = s.indexOf('>')
            if (colon <= 0 || arrow <= colon) return null
            val id = s.substring(0, colon).toLongOrNull() ?: return null
            val p = Lang.entries.firstOrNull { it.name == s.substring(colon + 1, arrow) } ?: return null
            val t = Lang.entries.firstOrNull { it.name == s.substring(arrow + 1) } ?: return null
            return StatsKey(id, p, t)
        }
    }
}

/**
 * 單字：每种语言对应一个 WordForm（文字＋讀音），資料驅動。
 * 新增語言時不必修改 Word 結構。tags＝所屬標籤 id 集合（多對多）。
 */
data class Word(
    val id: Long,
    val forms: Map<Lang, WordForm>,
    val tags: Set<Long> = emptySet()
) {
    fun text(lang: Lang): String = forms[lang]?.text?.trim() ?: ""
    fun reading(lang: Lang): String = forms[lang]?.reading?.trim() ?: ""
    fun hasText(lang: Lang): Boolean = text(lang).isNotBlank()

    /** 題目語言與答案語言都有資料才作為考題（不完整單字不入題庫）。 */
    fun isCompleteFor(prompt: Lang, target: Lang): Boolean = hasText(prompt) && hasText(target)

    /** 卡片用的主要文字（不含讀音）。 */
    fun mainText(lang: Lang): String = text(lang)

    /** 列表/結算用的顯示：文字（讀音）。 */
    fun display(lang: Lang): String {
        val t = text(lang)
        if (t.isBlank()) return ""
        val r = reading(lang)
        return if (r.isNotBlank()) "$t（$r）" else t
    }

    /** 發音用的純文字（不含括號）。 */
    fun speechText(lang: Lang): String {
        val t = text(lang)
        return if (lang.speakReading && reading(lang).isNotBlank()) reading(lang) else t
    }
}
