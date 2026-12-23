package com.llv.app.ui

import com.llv.app.data.Lang
import com.llv.app.data.QuizSession
import com.llv.app.data.StudyFilter
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/** 取代 Android 專屬 API 的跨平台實作（String.format、Bundle）。 */
class CrossPlatformTest {

    @Test
    fun format_numberedPlaceholders() {
        assertEquals("A → B", UiText.format("%1\$s → %2\$s", arrayOf("A", "B")))
        assertEquals("答對 3 / 10", UiText.format("答對 %1\$d / %2\$d", arrayOf(3, 10)))
        assertEquals("2 then 1", UiText.format("%2\$d then %1\$d", arrayOf(1, 2)))
        assertEquals("no args %1\$s", UiText.format("no args %1\$s", emptyArray()))
    }

    @Test
    fun everyUiString_formatsWithoutLeftovers() {
        // 每個帶參數的字串代入參數後不應殘留 %…$
        val samples = listOf(UiText.LIST_TITLE, UiText.TTS_MISSING, UiText.IMPORT_CONFIRM_MSG)
        for (s in samples) for ((_, text) in UiText.allLanguages(s).also { assertEquals(Lang.entries.toSet(), it.keys) }) {
            val out = UiText.format(text, arrayOf("x", "y", "z"))
            assertEquals(false, Regex("""%\d+\$""").containsMatchIn(out), out)
        }
    }

    @Test
    fun savedState_roundTrip() {
        val f = StudyFilter(tags = setOf(1, 5), dueOnly = true, wrongMin = 3, quizCount = 20)
        assertEquals(f, Json.decodeFromString(StudyFilter.serializer(), Json.encodeToString(StudyFilter.serializer(), f)))

        val q = QuizSession(
            Lang.JA, Lang.ZH_HANS, deck = listOf(3, 1, 2), index = 1, answered = setOf(0),
            results = listOf(3L to true), revealed = true, answerOverride = Lang.EN
        )
        assertEquals(q, Json.decodeFromString(QuizSession.serializer(), Json.encodeToString(QuizSession.serializer(), q)))
    }
}
