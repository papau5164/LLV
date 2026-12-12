package com.llv.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedMergerTest {
    private val dir = Lang.JA to Lang.EN
    private val seed5 = seed(5, listOf(word(1, "one"), word(2, "two"), word(3, "three")))

    @Test
    fun freshInstall_usesSeed() {
        val s = SeedMerger.reconcile(seed5, null, null, null, dir)
        assertEquals(listOf(1L, 2L, 3L), s.words.words.map { it.id })
        assertEquals(5, s.words.seedVersion)
        assertEquals(listOf(1L), s.tags.tags.map { it.id })
        assertTrue(s.wordsChanged && s.tagsChanged)
    }

    @Test
    fun sameSeedVersion_currentFormat_isUntouched() {
        val stored = WordsDoc(listOf(word(1, "uno"), word(10_001, "mine")), 5)
        val s = SeedMerger.reconcile(seed5, stored, TagsDoc(listOf(tag(1, "Numbers"))), null, dir)
        assertEquals(stored.words, s.words.words)
        assertFalse(s.wordsChanged)
    }

    @Test
    fun clearedField_isNotRefilledFromSeed() {
        // 使用者把內建單字的日文清空 → 重新啟動後不應被種子補回（舊版 migrateFromSeed 的 bug）
        val edited = Word(1, mapOf(Lang.EN to WordForm("one", "")), setOf(1L))
        val stored = WordsDoc(listOf(edited, word(2, "two"), word(3, "three")), 5, editedBuiltIns = setOf(1L))
        val s = SeedMerger.reconcile(seed5, stored, TagsDoc(listOf(tag(1, "Numbers"))), null, dir)
        assertEquals("", s.words.words.first { it.id == 1L }.text(Lang.JA))
    }

    @Test
    fun v5Format_infersEditedAndDeleted() {
        // v5 檔：沒有 seedVersion/edited/deleted；word 2 被改過、word 3 被刪除
        val stored = WordsDoc(
            listOf(word(1, "one"), word(2, "TWO!"), word(10_001, "mine")),
            seedVersion = 5, formatVersion = 5
        )
        val s = SeedMerger.reconcile(seed5, stored, TagsDoc(listOf(tag(1, "Numbers"))), null, dir)
        assertEquals(setOf(2L), s.words.editedBuiltIns)
        assertEquals(setOf(3L), s.words.deletedBuiltIns)
        assertEquals(stored.words, s.words.words)
        assertTrue(s.wordsChanged)
    }

    @Test
    fun seedUpgrade_mergesWithoutLosingUserData() {
        val seed6 = seed(6, listOf(word(1, "one*"), word(2, "two*"), word(3, "three*"), word(4, "four")))
        val stored = WordsDoc(
            words = listOf(word(1, "one"), word(2, "my two"), word(10_001, "mine"), word(9, "old built-in")),
            seedVersion = 5,
            editedBuiltIns = setOf(2L),
            deletedBuiltIns = setOf(3L)
        )
        val stats = StatsDoc(
            mapOf(
                StatsKey(1, Lang.JA, Lang.EN) to WordStats(correct = 3),
                StatsKey(10_001, Lang.JA, Lang.EN) to WordStats(wrong = 2)
            )
        )
        val s = SeedMerger.reconcile(seed6, stored, TagsDoc(listOf(tag(1, "Numbers"))), stats, dir)
        val byId = s.words.words.associateBy { it.id }

        assertEquals("one*", byId.getValue(1).text(Lang.EN))     // 未編輯 → 新種子
        assertEquals("my two", byId.getValue(2).text(Lang.EN))   // 編輯過 → 保留
        assertNull(byId[3])                                       // 刪除過 → 不復活
        assertEquals("four", byId.getValue(4).text(Lang.EN))     // 新增
        assertEquals("mine", byId.getValue(10_001).text(Lang.EN)) // 自建 → 保留
        assertNull(byId[9])                                       // 新種子已移除且未編輯 → 移除
        assertEquals(6, s.words.seedVersion)
        // 統計保留
        assertEquals(3, s.stats.getValue(StatsKey(1, Lang.JA, Lang.EN)).correct)
        assertEquals(2, s.stats.getValue(StatsKey(10_001, Lang.JA, Lang.EN)).wrong)
    }

    @Test
    fun seedUpgrade_tags() {
        val seed6 = seed(
            6, listOf(word(1, "one")),
            tags = listOf(tag(1, "Numbers*"), tag(2, "Colors*"), tag(3, "Food"))
        )
        val storedTags = TagsDoc(
            tags = listOf(tag(1, "Numbers"), tag(2, "My colors"), tag(100, "Mine")),
            editedBuiltIns = setOf(2L),
            deletedBuiltIns = setOf(3L)
        )
        val stored = WordsDoc(listOf(word(1, "one", tags = setOf(1L, 2L, 100L))), 5)
        val s = SeedMerger.reconcile(seed6, stored, storedTags, null, dir)
        val names = s.tags.tags.associate { it.id to it.names[Lang.EN] }
        assertEquals(mapOf(1L to "Numbers*", 2L to "My colors", 100L to "Mine"), names)
    }

    @Test
    fun legacyFormat_keepsUserWords_dropsBuiltInStats() {
        val stored = WordsDoc(
            listOf(word(2, "old seed"), word(10_001, "mine", tags = setOf(100L, 7L))),
            seedVersion = 0, formatVersion = 4
        )
        val storedTags = TagsDoc(listOf(tag(7, "old built-in"), tag(100, "Mine")))
        val stats = StatsDoc(
            emptyMap(),
            legacy = mapOf(2L to WordStats(correct = 1), 10_001L to WordStats(wrong = 4))
        )
        val s = SeedMerger.reconcile(seed5, stored, storedTags, stats, dir)

        assertEquals(listOf(1L, 2L, 3L, 10_001L), s.words.words.map { it.id })
        assertEquals("two", s.words.words.first { it.id == 2L }.text(Lang.EN))
        assertEquals(listOf(1L, 100L), s.tags.tags.map { it.id })
        // 自建單字指向已消失的舊內建標籤 7 → 解除
        assertEquals(setOf(100L), s.words.words.first { it.id == 10_001L }.tags)
        assertEquals(mapOf(StatsKey(10_001, Lang.JA, Lang.EN) to WordStats(wrong = 4)), s.stats)
    }

    @Test
    fun v1Stats_migrateToCurrentDirection() {
        val stored = WordsDoc(seed5.words, 5)
        val stats = StatsDoc(emptyMap(), legacy = mapOf(1L to WordStats(correct = 2)))
        val s = SeedMerger.reconcile(seed5, stored, TagsDoc(seed5.tags), stats, dir)
        assertEquals(2, s.stats.getValue(StatsKey(1, Lang.JA, Lang.EN)).correct)
        assertTrue(s.statsChanged)
    }

    @Test
    fun orphanStats_areRemoved() {
        val stored = WordsDoc(seed5.words, 5)
        val stats = StatsDoc(mapOf(StatsKey(999, Lang.JA, Lang.EN) to WordStats(correct = 1)))
        val s = SeedMerger.reconcile(seed5, stored, TagsDoc(seed5.tags), stats, dir)
        assertTrue(s.stats.isEmpty())
        assertTrue(s.statsChanged)
    }
}
