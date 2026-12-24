package com.llv.app.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class SpeechTranscriptTest {
    /** 依序送入（毫秒, 文字），回傳最後累積的內容。 */
    private fun hear(spaced: Boolean, vararg r: Pair<Long, String>) =
        SpeechTranscript(spaced).apply { r.forEach { (t, s) -> update(s, t) } }.text

    @Test
    fun pauseKeepsPreviousSentence() {
        assertEquals("I like coffee But not tea", hear(true, 0L to "I", 200L to "I like coffee", 2000L to "But", 2200L to "But not tea"))
        assertEquals("我想喝咖啡不要加糖", hear(false, 0L to "我想", 200L to "我想喝咖啡", 2000L to "不", 2200L to "不要加糖"))
        assertEquals("コーヒーをください砂糖なしで", hear(false, 0L to "コーヒーをください", 2000L to "砂糖", 2200L to "砂糖なしで"))
        assertEquals("커피 주세요 설탕은 빼고요", hear(true, 0L to "커피 주세요", 2000L to "설탕은", 2200L to "설탕은 빼고요"))
    }

    @Test
    fun severalPausesKeepEverySentence() =
        assertEquals("one two three four five six", hear(true, 0L to "one two", 1000L to "three four", 2000L to "five six"))

    @Test
    fun restartWithSameFirstWordIsDetected() =
        assertEquals("I like the red apple I want", hear(true, 0L to "I like the red apple", 300L to "I", 500L to "I want"))

    @Test
    fun cumulativeResultsAreNotRepeated() {
        assertEquals("I like coffee but not tea", hear(true, 0L to "I like coffee", 2000L to "I like coffee but", 2200L to "I like coffee but not tea"))
        assertEquals("我想喝咖啡不要加糖", hear(false, 0L to "我想喝咖啡", 2000L to "我想喝咖啡不要加糖"))
    }

    @Test
    fun correctionsReplaceTheSameSentence() {
        assertEquals("I like it", hear(true, 0L to "Eye", 200L to "I like it"))
        assertEquals("안녕하세요", hear(true, 0L to "안녕하세", 1500L to "안녕하세요"))
        assertEquals("I like coffee.", hear(true, 0L to "i like coffee", 1500L to "I like coffee."))
    }

    @Test
    fun endedUtteranceStartsANewOneWithoutDelay() {
        val t = SpeechTranscript(true)
        t.update("Hello", 0)
        t.endUtterance()
        t.update("Good morning", 100)
        assertEquals("Hello Good morning", t.text)
    }

    @Test
    fun finalResult() {
        val t = SpeechTranscript(true)
        t.update("I like coffee", 0)
        t.update("But not tea", 2000)
        t.update("", 2500, final = true)
        assertEquals("I like coffee But not tea", t.text)
        // 最後結果包含全部句子：不重複
        t.update("I like coffee, but not tea.", 2600, final = true)
        assertEquals("I like coffee, but not tea.", t.text)
        // 放開後才到的修正不算停頓
        val s = SpeechTranscript(true)
        s.update("High", 0)
        s.update("Hello", 3000, final = true)
        assertEquals("Hello", s.text)
    }

    @Test
    fun newSessionAppends() {
        val t = SpeechTranscript(true)
        t.update("yes", 0)
        t.endSession()
        assertEquals("yes", t.text)
        t.update("yes", 100)
        assertEquals("yes yes", t.text)
    }
}
