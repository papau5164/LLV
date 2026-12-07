package com.llv.app.data

enum class Lang(val code: String, val label: String) {
    EN("en", "English"),
    JA("ja", "日本語"),
    ZH("zh", "中文")
}

/**
 * A single vocabulary entry with English (+ KK phonetic), Japanese (word + kana reading)
 * and Chinese. English shows its KK phonetic in parentheses, same style as Japanese kana.
 */
data class Word(
    val id: Long,
    val en: String,
    val phonetic: String,
    val ja: String,
    val jaKana: String,
    val zh: String
) {
    fun display(lang: Lang): String = when (lang) {
        Lang.EN -> if (phonetic.isNotBlank()) "$en（$phonetic）" else en
        Lang.JA -> if (jaKana.isNotBlank()) "$ja（$jaKana）" else ja
        Lang.ZH -> zh
    }

    /** Pure text for speech synthesis (no parentheses). */
    fun speechText(lang: Lang): String = when (lang) {
        Lang.EN -> en
        Lang.JA -> if (jaKana.isNotBlank()) jaKana else ja
        Lang.ZH -> zh
    }
}
