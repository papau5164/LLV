package com.llv.app.data


/**
 * 語言中繼資料：所有語言相關的靜態資訊集中在這裡，畫面不針對個別語言寫分支。
 * 新增語言的完整步驟見 docs/新增語言.md；缺少的內容會由單元測試指出。
 *
 * 列舉名稱會存進使用者設定與紀錄，發布後不可更改。
 */
enum class Lang(
    /** IETF 語言代碼（同時作為 JSON key；系統語言也用它比對）。 */
    val code: String,
    /** 本名（語言自身名稱，不隨 UI 語系）。 */
    val label: String,
    /** 國旗 emoji。 */
    val flag: String,
    /** 英文簡稱（國旗關閉時顯示）。 */
    val shortCode: String,
    /** 發音與語音辨識的語言（BCP 47；Android / iOS 共用）。 */
    val ttsTag: String,
    /** 詞與詞之間用空格（英文、韓文）；否則為連寫的文字（中、日文），提示文字可逐字直排。 */
    val spaced: Boolean,
    /** 發音時是否優先使用讀音（如日文假名）。 */
    val speakReading: Boolean,
    /** 語音回饋用的問候語（該語言自身）。 */
    val hello: String,
    /** 給 LLM 的語言名稱（英文）。 */
    val promptName: String,
    /** 要求 LLM 為句子附上的讀音；null＝不需要。 */
    val promptReading: String? = null
) {
    EN("en", "English", "🇬🇧", "EN", "en-US", true, false, "Hello", "English"),
    JA("ja", "日本語", "🇯🇵", "JP", "ja-JP", false, true, "こんにちは", "Japanese", "the whole sentence in hiragana"),
    ZH("zh", "中文", "🇹🇼", "TC", "zh-TW", false, false, "哈囉", "Traditional Chinese as used in Taiwan"),
    ZH_HANS("zh-Hans", "简中", "🇨🇳", "SC", "zh-CN", false, false, "你好", "Simplified Chinese (Mandarin)"),
    KO("ko", "한국어", "🇰🇷", "KR", "ko-KR", true, false, "안녕하세요", "Korean", "the whole sentence in Revised Romanization")
}

/** 單一語言的單字文字＋讀音（如英文＋KK音標、日文＋假名、繁中＋注音、簡中＋拼音、韓文＋羅馬拼音）。 */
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
