package com.llv.app.data

/** 測試用的小型單字/標籤建構器。 */
fun word(id: Long, en: String, ja: String = "$en-ja", tags: Set<Long> = setOf(1L)) = Word(
    id,
    mapOf(Lang.EN to WordForm(en, ""), Lang.JA to WordForm(ja, "")),
    tags
)

fun tag(id: Long, en: String, builtIn: Boolean = id < SeedMerger.USER_TAG_ID_START) =
    Tag(id, mapOf(Lang.EN to en), builtIn)

fun seed(version: Int, words: List<Word>, tags: List<Tag> = listOf(tag(1, "Numbers"))) =
    Seed(version, words, tags)
