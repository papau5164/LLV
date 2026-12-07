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

/** 內建標籤 id（SeedTags 與種子單字共用）。 */
const val TRAVEL_TAG_ID = 1L

/** 單一單字的答題統計（正確/錯誤/錯後又對次數＋最後學習時間）。 */
data class WordStats(
    val correct: Int = 0,
    val wrong: Int = 0,
    /** 曾答錯後、又答對的次數（用於計算「更正次數」＝lateCorrect − wrong）。 */
    val lateCorrect: Int = 0,
    val lastStudied: Long = 0L
) {
    val total: Int get() = correct + wrong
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
