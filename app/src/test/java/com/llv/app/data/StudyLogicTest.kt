package com.llv.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyLogicTest {
    private val now = 1_000_000_000L
    private val words = listOf(
        word(1, "a", tags = setOf(1)),
        word(2, "b", tags = setOf(1)),
        word(3, "c", tags = setOf(2)),
        Word(4, mapOf(Lang.EN to WordForm("no-ja", "")), setOf(1)) // 缺日文 → 不完整
    )
    private val stats = mapOf(
        1L to WordStats(correct = 6, wrong = 0, streak = 3, due = now + 1),
        2L to WordStats(correct = 1, wrong = 3, streak = 0, due = now - 1)
    )

    private fun pool(f: StudyFilter) =
        StudyLogic.pool(words, f, Lang.JA, Lang.EN, { stats[it] ?: WordStats() }, now).map { it.id }

    @Test
    fun noTags_meansEmptyPool() = assertEquals(emptyList<Long>(), pool(StudyFilter()))

    @Test
    fun tagsAndCompleteness() = assertEquals(listOf(1L, 2L, 3L), pool(StudyFilter(tags = setOf(1, 2))))

    @Test
    fun frequentWrong() {
        val f = StudyFilter(tags = setOf(1, 2), frequentWrongOnly = true, wrongMin = 2)
        assertEquals(listOf(2L, 3L), pool(f)) // 3 從未測驗 → 必定加入
        assertEquals(listOf(2L), pool(f.copy(includeNeverTested = false)))
    }

    @Test
    fun frequentWrong_withCorrection() {
        val f = StudyFilter(tags = setOf(1), frequentWrongOnly = true, wrongMin = 3, wrongUseCorrectAdj = true)
        assertEquals(emptyList<Long>(), pool(f)) // word 2: 3 − 1 = 2 < 3
    }

    @Test
    fun familiarExcluded() {
        val f = StudyFilter(tags = setOf(1), correctOverOnly = true, correctMin = 5)
        assertEquals(listOf(2L), pool(f))
    }

    @Test
    fun dueOnly() {
        val f = StudyFilter(tags = setOf(1, 2), dueOnly = true)
        assertEquals(listOf(2L, 3L), pool(f)) // 1 尚未到期
    }

    @Test
    fun pickDeck_respectsCount() {
        val pool = words.take(3)
        assertEquals(2, StudyLogic.pickDeck(pool, 2).size)
        assertEquals(3, StudyLogic.pickDeck(pool, -1).size)
        assertEquals(3, StudyLogic.pickDeck(pool, 10).size)
    }

    @Test
    fun srsIntervals() {
        var s = WordStats()
        assertTrue(s.isDue(now))
        s = s.answered(true, now)
        assertEquals(1, s.streak)
        assertEquals(now + WordStats.DAY_MS, s.due)
        assertFalse(s.isDue(now))
        s = s.answered(true, now).answered(true, now)
        assertEquals(now + 7 * WordStats.DAY_MS, s.due)
        s = s.answered(false, now)
        assertEquals(0, s.streak)
        assertTrue(s.isDue(now))
        s = s.answered(true, now)
        assertEquals(1, s.lateCorrect)
        assertEquals(4, s.correct)
        assertEquals(1, s.wrong)
    }
}
