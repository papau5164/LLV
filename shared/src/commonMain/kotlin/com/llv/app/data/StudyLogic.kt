package com.llv.app.data

import kotlinx.serialization.Serializable

/** 「背單字」設定頁的篩選條件。 */
@Serializable
data class StudyFilter(
    /** 題組（多選；空集合＝0 個單字）。 */
    val tags: Set<Long> = emptySet(),
    /** 必定加入從未測驗過的單字（不受下列過濾影響）。 */
    val includeNeverTested: Boolean = true,
    /** 只出到期該複習的單字（間隔複習）。 */
    val dueOnly: Boolean = false,
    /** 挑出常錯字：錯 wrongMin 次以上。 */
    val frequentWrongOnly: Boolean = false,
    val wrongMin: Int = 2,
    /** 常錯字改比對 wrong − correct。 */
    val wrongUseCorrectAdj: Boolean = false,
    /** 剔除熟悉字：對 correctMin 次以上不出。 */
    val correctOverOnly: Boolean = false,
    val correctMin: Int = 5,
    /** 熟悉字改比對 correct − wrong。 */
    val correctUseWrongAdj: Boolean = false,
    /** 隨機測驗數量（-1＝全部）。 */
    val quizCount: Int = -1
) {
    val anyStatsFilter: Boolean get() = dueOnly || frequentWrongOnly || correctOverOnly
}

/** 出題邏輯（純函式）。 */
object StudyLogic {

    /** 標籤∩題目/答案語言皆完整的單字（篩選條件的上限計算也用這個）。 */
    fun baseWords(words: List<Word>, tags: Set<Long>, prompt: Lang, target: Lang): List<Word> =
        words.filter { w -> w.tags.any { it in tags } && w.isCompleteFor(prompt, target) }

    /** 題庫：baseWords ∩ 到期/常錯字/熟悉字篩選。 */
    fun pool(
        words: List<Word>,
        filter: StudyFilter,
        prompt: Lang,
        target: Lang,
        statsOf: (Long) -> WordStats,
        now: Long
    ): List<Word> {
        val base = baseWords(words, filter.tags, prompt, target)
        if (!filter.anyStatsFilter) return base
        return base.filter { w -> passes(statsOf(w.id), filter, now) }
    }

    fun passes(s: WordStats, f: StudyFilter, now: Long): Boolean {
        if (f.includeNeverTested && s.total == 0) return true
        val dueOk = !f.dueOnly || s.isDue(now)
        val wrongOk = !f.frequentWrongOnly ||
            (if (f.wrongUseCorrectAdj) s.wrong - s.correct else s.wrong) >= f.wrongMin
        val familiarOut = f.correctOverOnly &&
            (if (f.correctUseWrongAdj) s.correct - s.wrong else s.correct) >= f.correctMin
        return dueOk && wrongOk && !familiarOut
    }

    /** 洗牌後取 quizCount 個（-1 或超過數量＝全部）。 */
    fun pickDeck(pool: List<Word>, quizCount: Int, shuffle: (List<Word>) -> List<Word> = { it.shuffled() }): List<Long> {
        val s = shuffle(pool)
        val picked = if (quizCount in 1 until s.size) s.take(quizCount) else s
        return picked.map { it.id }
    }
}

/**
 * 一輪測驗的狀態（不可變；所有操作回傳新狀態）。
 * 全部作答完才結束；跳題不算作答；已作答的卡片顯示答案面、唯讀。
 */
@Serializable
data class QuizSession(
    val prompt: Lang,
    val target: Lang,
    val deck: List<Long>,
    val index: Int = 0,
    val answered: Set<Int> = emptySet(),
    /** 依作答順序：(單字 id, 是否答對)。 */
    val results: List<Pair<Long, Boolean>> = emptyList(),
    val revealed: Boolean = false,
    /** 答案面語言臨時切換（null＝用 target）。 */
    val answerOverride: Lang? = null
) {
    val finished: Boolean get() = deck.isNotEmpty() && answered.size >= deck.size
    val currentId: Long? get() = deck.getOrNull(index)
    val correctCount: Int get() = results.count { it.second }
    val wrongCount: Int get() = results.size - correctCount
    val wrongIds: List<Long> get() = results.filter { !it.second }.map { it.first }
    val answerLang: Lang get() = answerOverride ?: target
    val currentAnswered: Boolean get() = index in answered

    fun reveal() = copy(revealed = true)

    /** 跳到某張：已作答的直接顯示答案面。 */
    fun goTo(i: Int): QuizSession =
        if (i !in deck.indices) this else copy(index = i, revealed = i in answered)

    fun next(): QuizSession = when {
        index < deck.size - 1 -> goTo(index + 1)
        // 最後一題往後：回到前方最近一張未作答
        else -> (index - 1 downTo 0).firstOrNull { it !in answered }?.let { goTo(it) } ?: this
    }

    fun prev(): QuizSession = if (index > 0) goTo(index - 1) else this

    /** 作答：記錄→自動跳到下一張未作答（環繞）；全部答完則 finished。 */
    fun answer(correct: Boolean): QuizSession {
        if (index in answered || index !in deck.indices) return this
        val newAnswered = answered + index
        val base = copy(answered = newAnswered, results = results + (deck[index] to correct))
        if (newAnswered.size >= deck.size) return base.copy(revealed = false)
        val n = deck.size
        val nextIdx = (1..n).map { (index + it) % n }.first { it !in newAnswered }
        return base.goTo(nextIdx)
    }

    fun withDeck(newDeck: List<Long>) = QuizSession(prompt, target, newDeck)
}
