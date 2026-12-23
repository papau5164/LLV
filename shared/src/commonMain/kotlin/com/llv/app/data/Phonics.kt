package com.llv.app.data

/** 基礎音的分類（總覽表的分頁、練習範圍）。 */
enum class PhonicsGroup(val lang: Lang, val names: Map<Lang, String>) {
    EN_LETTERS(Lang.EN, names("Letters", "アルファベット", "字母", "字母")),

    JA_SEION(Lang.JA, names("Basic (seion)", "清音", "清音", "清音")),
    JA_DAKUON(Lang.JA, names("Voiced (dakuon)", "濁音", "濁音", "浊音")),
    JA_HANDAKUON(Lang.JA, names("Semi-voiced (handakuon)", "半濁音", "半濁音", "半浊音")),
    JA_YOON(Lang.JA, names("Contracted (yoon)", "拗音", "拗音", "拗音")),

    ZH_INITIALS(Lang.ZH, names("Initials", "声母", "聲母", "声母")),
    ZH_MEDIALS(Lang.ZH, names("Medials", "介音", "介音", "介音")),
    ZH_FINALS(Lang.ZH, names("Finals", "韻母", "韻母", "韵母")),
    ZH_TONES(Lang.ZH, names("Tones", "声調", "聲調", "声调")),

    PY_INITIALS(Lang.ZH_HANS, names("Initials", "声母", "聲母", "声母")),
    PY_FINALS(Lang.ZH_HANS, names("Finals", "韻母", "韻母", "韵母")),
    PY_TONES(Lang.ZH_HANS, names("Tones", "声調", "聲調", "声调")),

    KO_VOWELS(Lang.KO, names("Vowels", "母音", "母音", "元音")),
    KO_CONSONANTS(Lang.KO, names("Consonants", "子音", "子音", "辅音")),
    KO_TENSE(Lang.KO, names("Tense consonants", "濃音", "雙子音（緊音）", "紧音")),
    KO_DIPHTHONGS(Lang.KO, names("Compound vowels", "合成母音", "複合母音", "复合元音")),
    KO_FINALS(Lang.KO, names("Final consonants (batchim)", "終声（パッチム）", "收尾音（終聲）", "收音（终声）"))
}

private fun names(en: String, ja: String, zh: String, hans: String) =
    mapOf(Lang.EN to en, Lang.JA to ja, Lang.ZH to zh, Lang.ZH_HANS to hans)

/** 例詞：[text] 原文、[reading] 讀音（日文假名）、[meanings] 各 App 語系的意思（其他語言在語言檔）。 */
data class PhonicsExample(val text: String, val reading: String, val meanings: Map<Lang, String>)

/**
 * 一個基礎音符號（App 內建、唯讀，跟使用者的單字庫分開）。
 *
 * [speech]：實際送給 TTS 的文字，第一個是採用的，其餘是候選。
 * 注音「ㄅ」、拼音「b」直接送給 TTS 常唸錯，所以改送代表字（玻）。
 */
data class PhonicsItem(
    /** 固定不變的識別碼（答題紀錄用），例如 "ja:か"。 */
    val id: String,
    val group: PhonicsGroup,
    /** 主要寫法：大寫字母／平假名／注音／拼音。 */
    val symbol: String,
    /** 對應的另一種寫法：小寫字母／片假名；沒有則空字串。 */
    val alt: String,
    /** 讀音標示：英文 KK 音標、日文羅馬字、注音對應的拼音、拼音對應的注音、韓文羅馬拼音。 */
    val reading: String,
    val speech: List<String>,
    /** 表格的列（例如「か行」）；沒有分列的為空字串。 */
    val row: String = "",
    /** 表格的欄（五十音表的 a i u e o）；沒有固定欄位的為 -1。 */
    val column: Int = -1,
    val example: PhonicsExample? = null
) {
    val lang: Lang get() = group.lang

    /** 指定寫法的文字；沒有另一種寫法時一律用主要寫法。 */
    fun text(alt: Boolean): String = if (alt && this.alt.isNotEmpty()) this.alt else symbol
}
