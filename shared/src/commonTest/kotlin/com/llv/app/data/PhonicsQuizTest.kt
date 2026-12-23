package com.llv.app.data

import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhonicsQuizTest {
    private val seion = PhonicsData.all.filter { it.group == PhonicsGroup.JA_SEION }
    private fun key(id: String, alt: Boolean = false, mode: PhonicsMode = PhonicsMode.READING) = PhonicsKey(id, mode, alt)

    @Test
    fun modes_swapOnlyForTwoScripts() {
        assertEquals(3, PhonicsMode.of(Lang.JA).size)
        assertEquals(3, PhonicsMode.of(Lang.EN).size)
        assertFalse(PhonicsMode.SWAP in PhonicsMode.of(Lang.ZH))
        assertFalse(PhonicsMode.SWAP in PhonicsMode.of(Lang.ZH_HANS))
    }

    @Test
    fun options_areUnambiguous() {
        for (lang in Lang.entries) for (mode in PhonicsMode.of(lang)) for (seed in 1..10) {
            val s = PhonicsQuiz.start(lang, mode, seed % 2 == 0 && mode != PhonicsMode.SWAP && lang.hasAlt(),
                PhonicsData.of(lang), -1, emptyMap(), Random(seed))
            assertEquals(PhonicsData.of(lang).size, s.questions.size)
            for (q in s.questions) {
                val items = q.options.map { PhonicsQuiz.byId.getValue(it) }
                assertEquals(4, items.size)
                assertTrue(q.itemId in q.options)
                assertFalse("en:L" in q.options && "en:I" in q.options, "l 與 I 無法分辨")
                assertEquals(4, items.map { PhonicsQuiz.optionText(it, mode, q.alt) }.toSet().size, "$lang $mode $q")
                assertEquals(4, items.map(PhonicsQuiz::soundKey).toSet().size, "$lang $mode $q")
                assertTrue(items.none { PhonicsQuiz.optionText(it, mode, q.alt).isEmpty() })
            }
        }
    }

    private fun Lang.hasAlt() = PhonicsMode.SWAP in PhonicsMode.of(this)

    @Test
    fun ranges_selectRows() {
        assertEquals(5, PhonicsQuiz.itemsIn(Lang.JA, setOf("JA_SEION/か行")).size)
        assertEquals(20, PhonicsQuiz.itemsIn(Lang.JA, PhonicsQuiz.rangesOf(PhonicsGroup.JA_DAKUON)).size)
        assertEquals(21, PhonicsQuiz.itemsIn(Lang.ZH, setOf("ZH_INITIALS")).size)
        assertEquals(0, PhonicsQuiz.itemsIn(Lang.EN, setOf("ZH_INITIALS")).size)
    }

    @Test
    fun weakItems_comeFirst_andMasteredLast() {
        val stats = seion.associate { key(it.id) to WordStats(correct = 3, streak = 3) } +
            (key("ja:ぬ") to WordStats(wrong = 2)) + (key("ja:め") to WordStats(correct = 1, wrong = 1, streak = 1)) -
            key("ja:る")
        fun ids(n: Int) = PhonicsQuiz.start(Lang.JA, PhonicsMode.READING, false, seion, n, stats).questions.map { it.itemId }.toSet()
        assertEquals(setOf("ja:ぬ"), ids(1))
        assertEquals(setOf("ja:ぬ", "ja:め"), ids(2))
        assertEquals(setOf("ja:ぬ", "ja:め", "ja:る"), ids(3))
        assertEquals(listOf("ja:ぬ", "ja:め"), PhonicsQuiz.weakItems(seion, PhonicsMode.READING, false, stats).map { it.id })
        assertTrue(PhonicsQuiz.weakItems(seion, PhonicsMode.READING, true, stats).isEmpty(), "片假名分開計算")
    }

    @Test
    fun mastery_levels() {
        fun m(vararg s: Pair<PhonicsKey, WordStats>) = PhonicsQuiz.mastery("ja:か", false, mapOf(*s))
        assertEquals(Mastery.NEW, m())
        assertEquals(Mastery.NEW, m(key("ja:か", alt = true) to WordStats(correct = 5, streak = 5)))
        assertEquals(Mastery.LEARNING, m(key("ja:か") to WordStats(correct = 1, streak = 1)))
        assertEquals(Mastery.MASTERED, m(key("ja:か") to WordStats(correct = 3, streak = 3)))
        assertEquals(
            Mastery.LEARNING,
            m(key("ja:か") to WordStats(correct = 3, streak = 3), key("ja:か", mode = PhonicsMode.LISTENING) to WordStats(wrong = 1))
        )
    }

    @Test
    fun session_flow_andSavedState() {
        var s = PhonicsQuiz.start(Lang.JA, PhonicsMode.SWAP, false, seion.take(2), -1, emptyMap(), Random(1))
        assertEquals(s, s.next(), "沒作答不能下一題")
        val q = s.current!!
        s = s.answer(q.options.first { it != q.itemId })
        assertEquals(listOf(false), s.answer(q.itemId).results, "不能改答案")
        assertEquals(s, Json.decodeFromString(PhonicsSession.serializer(), Json.encodeToString(PhonicsSession.serializer(), s)))
        s = s.next()
        s = s.answer(s.current!!.itemId).next()
        assertTrue(s.finished)
        assertEquals(1, s.correctCount)
        assertEquals(listOf(q), s.wrongQuestions)
        val again = PhonicsQuiz.again(s, s.wrongQuestions)
        assertEquals(listOf(q.itemId), again.questions.map { it.itemId })
        assertFalse(again.finished)
    }

    @Test
    fun stats_roundTrip_andBackup() {
        val m = mapOf(key("zh-Hans:ü", mode = PhonicsMode.LISTENING) to WordStats(1, 2, 1, 99, 0, 5), key("ja:きゃ", true) to WordStats(correct = 1))
        assertEquals(m, JsonCodec.decodePhonics(JsonCodec.parse(JsonCodec.encodePhonics(m).toString())))
        val b = Backup(WordsDoc(listOf(word(1, "one")), 5), TagsDoc(listOf(tag(1, "A"))), emptyMap(), m)
        assertEquals(b, JsonCodec.decodeBackup(JsonCodec.parse(JsonCodec.encodeBackup(b).toString())))
        // 舊備份沒有基礎音紀錄 → null（匯入時保留現有紀錄）
        val old = JsonCodec.encodeBackup(b.copy(phonics = null))
        assertFalse("phonics" in old)
        assertEquals(null, JsonCodec.decodeBackup(old).phonics)
    }
}
