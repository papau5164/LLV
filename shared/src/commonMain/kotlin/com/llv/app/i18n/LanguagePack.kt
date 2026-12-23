package com.llv.app.i18n

import com.llv.app.data.Lang

/**
 * 語言檔：英、日、繁、簡以外的語言，介面翻譯集中在一個檔案。
 *
 * 以英文原文為鍵；畫面字串裡沒有該語言時由 `UiText.t` 到這裡查，查不到才顯示英文。
 * 有沒有漏翻、參數是否一致由 LanguagePackTest 檢查。新增語言的步驟見 docs/新增語言.md。
 */
class LanguagePack(
    val lang: Lang,
    /** 介面字串。 */
    val ui: Map<String, String>,
    /** 基礎音例詞的意思。 */
    val meanings: Map<String, String>
)

object LanguagePacks {
    val all: List<LanguagePack> = listOf(KoreanPack)

    private val byLang = all.associateBy { it.lang }

    fun find(lang: Lang, english: String): String? =
        byLang[lang]?.let { it.ui[english] ?: it.meanings[english] }
}
