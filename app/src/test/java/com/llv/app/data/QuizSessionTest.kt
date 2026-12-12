package com.llv.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizSessionTest {
    private fun session() = QuizSession(Lang.JA, Lang.EN, listOf(10L, 20L, 30L))

    @Test
    fun answer_movesToNextUnanswered_andFinishes() {
        var q = session().reveal().answer(true)
        assertEquals(1, q.index)
        assertFalse(q.revealed)
        q = q.next().reveal().answer(false) // 跳過 index 1，答 index 2
        assertEquals(1, q.index)            // 環繞回未作答
        assertFalse(q.finished)
        q = q.reveal().answer(true)
        assertTrue(q.finished)
        assertEquals(2, q.correctCount)
        assertEquals(listOf(30L), q.wrongIds)
    }

    @Test
    fun answeredCard_isReadOnly_andShownRevealed() {
        var q = session().reveal().answer(true)
        q = q.prev()
        assertEquals(0, q.index)
        assertTrue(q.revealed)
        assertTrue(q.currentAnswered)
        assertEquals(q, q.answer(false)) // 已作答不可重答
    }

    @Test
    fun nextOnLastCard_goesBackToNearestUnanswered() {
        var q = session().goTo(2)
        q = q.next()
        assertEquals(1, q.index)
    }

    @Test
    fun withDeck_resetsEverything() {
        val q = session().reveal().answer(false).copy(answerOverride = Lang.ZH).withDeck(listOf(10L))
        assertEquals(listOf(10L), q.deck)
        assertTrue(q.results.isEmpty())
        assertEquals(Lang.EN, q.answerLang)
    }
}
