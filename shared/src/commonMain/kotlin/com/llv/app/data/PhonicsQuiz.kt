package com.llv.app.data

import kotlinx.serialization.Serializable
import kotlin.random.Random

/** 練習方式。 */
enum class PhonicsMode {
    /** 看符號選讀音。 */
    READING,

    /** 聽讀音選符號。 */
    LISTENING,

    /** 平假名 ↔ 片假名、大寫 ↔ 小寫（只有兩種寫法的語言）。 */
    SWAP;

    companion object {
        fun of(lang: Lang): List<PhonicsMode> =
            if (PhonicsData.of(lang).any { it.alt.isNotEmpty() }) entries else listOf(READING, LISTENING)
    }
}

/**
 * 基礎音的答題紀錄鍵（與單字的 [StatsKey] 分開）。
 * [alt]：題目顯示的是另一種寫法（片假名／小寫）；兩種寫法的熟練度分開計算。
 */
data class PhonicsKey(val itemId: String, val mode: PhonicsMode, val alt: Boolean) {
    fun encode(): String = "$itemId|${mode.name}|${if (alt) 1 else 0}"

    companion object {
        fun decode(s: String): PhonicsKey? {
            val p = s.split('|')
            if (p.size != 3 || p[0].isEmpty()) return null
            val mode = PhonicsMode.entries.firstOrNull { it.name == p[1] } ?: return null
            return PhonicsKey(p[0], mode, p[2] == "1")
        }
    }
}

/** 熟練度（總覽表上色）。 */
enum class Mastery { NEW, LEARNING, MASTERED }

/** 一題：選項以符號 id 表示，顯示文字由 [PhonicsQuiz.optionText] 決定。 */
@Serializable
data class PhonicsQuestion(val itemId: String, val alt: Boolean, val options: List<String>)

/** 一輪練習的狀態（不可變）。 */
@Serializable
data class PhonicsSession(
    val lang: Lang,
    val mode: PhonicsMode,
    val questions: List<PhonicsQuestion>,
    val index: Int = 0,
    /** 目前這題選了哪個選項（null＝未作答）。 */
    val picked: String? = null,
    val results: List<Boolean> = emptyList()
) {
    val finished: Boolean get() = index >= questions.size
    val current: PhonicsQuestion? get() = questions.getOrNull(index)
    val correctCount: Int get() = results.count { it }
    val wrongQuestions: List<PhonicsQuestion> get() = questions.filterIndexed { i, _ -> results.getOrNull(i) == false }

    /** 已作答或不是這題的選項時不變。 */
    fun answer(option: String): PhonicsSession {
        val q = current ?: return this
        if (picked != null || option !in q.options) return this
        return copy(picked = option, results = results + (option == q.itemId))
    }

    fun next(): PhonicsSession = if (picked == null) this else copy(index = index + 1, picked = null)
}

/** 基礎音的出題邏輯（純函式）。 */
object PhonicsQuiz {
    private const val OPTION_COUNT = 4

    /** 連續答對幾次算熟練。 */
    const val MASTERED_STREAK = 3

    val byId: Map<String, PhonicsItem> by lazy { PhonicsData.all.associateBy { it.id } }

    // ---------- 範圍 ----------

    /** 可以單獨選擇的練習範圍：日文以「行」為單位，其他語言以分類為單位。 */
    fun rangeOf(item: PhonicsItem): String =
        if (item.row.isEmpty()) item.group.name else "${item.group.name}/${item.row}"

    fun rangesOf(group: PhonicsGroup): Set<String> =
        PhonicsData.all.filter { it.group == group }.mapTo(LinkedHashSet(), ::rangeOf)

    fun itemsIn(lang: Lang, ranges: Set<String>): List<PhonicsItem> =
        PhonicsData.of(lang).filter { rangeOf(it) in ranges }

    // ---------- 熟練度與弱點 ----------

    /** 某符號（某種寫法）的熟練度：練過的每種方式都要連續答對 [MASTERED_STREAK] 次才算熟練。 */
    fun mastery(id: String, alt: Boolean, stats: Map<PhonicsKey, WordStats>): Mastery {
        val s = PhonicsMode.entries.mapNotNull { stats[PhonicsKey(id, it, alt)] }.filter { it.total > 0 }
        return when {
            s.isEmpty() -> Mastery.NEW
            s.all { it.streak >= MASTERED_STREAK } -> Mastery.MASTERED
            else -> Mastery.LEARNING
        }
    }

    /** 弱點：曾經答錯，而且還沒重新連續答對 [MASTERED_STREAK] 次。 */
    fun isWeak(s: WordStats): Boolean = s.wrong > 0 && s.streak < MASTERED_STREAK

    /** 這種練習方式用到的紀錄；互換練習兩個方向都算。 */
    private fun statsFor(item: PhonicsItem, mode: PhonicsMode, alt: Boolean, stats: Map<PhonicsKey, WordStats>) =
        (if (mode == PhonicsMode.SWAP) listOf(false, true) else listOf(alt))
            .mapNotNull { stats[PhonicsKey(item.id, mode, it)] }

    fun weakItems(
        items: List<PhonicsItem>, mode: PhonicsMode, alt: Boolean, stats: Map<PhonicsKey, WordStats>
    ): List<PhonicsItem> = items.filter { i -> statsFor(i, mode, alt, stats).any(::isWeak) }

    // ---------- 出題 ----------

    /**
     * 出一輪題目：弱點 → 沒練過 → 還在學 → 已熟練，依序取 [count] 個（-1＝全部），再打亂順序。
     */
    fun start(
        lang: Lang,
        mode: PhonicsMode,
        alt: Boolean,
        items: List<PhonicsItem>,
        count: Int,
        stats: Map<PhonicsKey, WordStats>,
        random: Random = Random.Default
    ): PhonicsSession {
        fun rank(item: PhonicsItem): Int {
            val s = statsFor(item, mode, alt, stats).filter { it.total > 0 }
            return when {
                // 答錯越多越前面
                s.any(::isWeak) -> -1 - s.sumOf { it.wrong }
                s.isEmpty() -> 0
                s.any { it.streak < MASTERED_STREAK } -> 1
                else -> 2
            }
        }
        val ordered = items.shuffled(random).sortedBy(::rank)
        val picked = (if (count > 0) ordered.take(count) else ordered).shuffled(random)
        return PhonicsSession(lang, mode, picked.map { item ->
            val showAlt = if (mode == PhonicsMode.SWAP) random.nextBoolean() else alt
            PhonicsQuestion(item.id, showAlt, options(item, mode, showAlt, random))
        })
    }

    /** 用同樣的題目（例如答錯的）再練一次：題目與選項順序重新打亂。 */
    fun again(session: PhonicsSession, questions: List<PhonicsQuestion>, random: Random = Random.Default) =
        PhonicsSession(session.lang, session.mode, questions.shuffled(random).map { it.copy(options = it.options.shuffled(random)) })

    /** 正解＋干擾選項：優先取同分類；答案文字相同或同音的不能當干擾選項，否則會有兩個正解。 */
    private fun options(item: PhonicsItem, mode: PhonicsMode, alt: Boolean, random: Random): List<String> {
        val chosen = mutableListOf(item)
        val (same, others) = PhonicsData.of(item.lang).shuffled(random).partition { it.group == item.group }
        for (c in same + others) {
            if (chosen.size == OPTION_COUNT) break
            val clash = chosen.any {
                optionText(it, mode, alt) == optionText(c, mode, alt) || soundKey(it) == soundKey(c) ||
                    (it.id in lookAlike && c.id in lookAlike)
            }
            if (!clash) chosen += c
        }
        return chosen.map { it.id }.shuffled(random)
    }

    /** 小寫 l 和大寫 I 在多數字型長得一樣，不能出現在同一題。 */
    private val lookAlike = setOf("en:L", "en:I")

    /** 選項顯示的文字。[alt]＝題目的寫法。 */
    fun optionText(item: PhonicsItem, mode: PhonicsMode, alt: Boolean): String = when (mode) {
        PhonicsMode.READING -> item.reading
        PhonicsMode.LISTENING -> item.text(alt)
        PhonicsMode.SWAP -> item.text(!alt)
    }

    /** 代表字不同、但 TTS 唸起來相同或幾乎相同的，視為同音。 */
    private val soundAlike = mapOf("誒" to "欸", "喔" to "窝")

    internal fun soundKey(item: PhonicsItem): String = item.speech.first().let { soundAlike[it] ?: it }
}
