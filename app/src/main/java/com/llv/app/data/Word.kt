package com.llv.app.data

enum class Lang(val code: String, val label: String) {
    EN("en", "English"),
    JA("ja", "日本語"),
    ZH("zh", "中文"),
    ZH_HANS("zh-Hans", "简中")
}

/**
 * A single vocabulary entry with English (+ KK phonetic), Japanese (word + kana reading),
 * Traditional Chinese (+ bopomofo 注音), and Simplified Chinese (+ pinyin 拼音).
 */
data class Word(
    val id: Long,
    val en: String,
    val phonetic: String,
    val ja: String,
    val jaKana: String,
    val zh: String,
    val zhHans: String = "",
    val zhBopomofo: String = "",
    val zhPinyin: String = ""
) {
    /** 列表/結算用的完整顯示（讀音以括號附註）。 */
    fun display(lang: Lang): String = when (lang) {
        Lang.EN -> if (phonetic.isNotBlank()) "$en（$phonetic）" else en
        Lang.JA -> if (jaKana.isNotBlank()) "$ja（$jaKana）" else ja
        Lang.ZH -> zh
        Lang.ZH_HANS -> zhHans.ifBlank { zh }
    }

    /** 卡片用的主要文字（不含讀音）。 */
    fun mainText(lang: Lang): String = when (lang) {
        Lang.EN -> en
        Lang.JA -> ja
        Lang.ZH -> zh
        Lang.ZH_HANS -> zhHans.ifBlank { zh }
    }

    /** 讀音：EN→KK音標、JA→假名、ZH→注音、ZH_HANS→拼音。 */
    fun reading(lang: Lang): String = when (lang) {
        Lang.EN -> phonetic
        Lang.JA -> jaKana
        Lang.ZH -> zhBopomofo
        Lang.ZH_HANS -> zhPinyin
    }

    /** Pure text for speech synthesis (no parentheses). */
    fun speechText(lang: Lang): String = when (lang) {
        Lang.EN -> en
        Lang.JA -> if (jaKana.isNotBlank()) jaKana else ja
        Lang.ZH -> zh
        Lang.ZH_HANS -> zhHans.ifBlank { zh }
    }
}
