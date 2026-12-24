package com.llv.app.platform

/** 把兩段話接起來：用空格分詞的語言補一個空格。 */
fun joinSpeech(before: String, after: String, spaced: Boolean): String = when {
    before.isBlank() -> after
    after.isBlank() -> before
    else -> before.trimEnd() + (if (spaced) " " else "") + after.trimStart()
}

/**
 * 累積一次「按住說話」聽到的內容。
 *
 * 系統辨識在說話停頓後，常把後面的話當成新的一句，部分結果從頭開始、不再包含前一句；
 * 直接採用最新結果會蓋掉前一句。這裡分辨「修正同一句」與「開始新的一句」，後者接在前一句後面。
 */
internal class SpeechTranscript(private val spaced: Boolean) {
    /** 已結束的辨識所聽到的內容，不會再變。 */
    private var locked = ""

    /** 目前這次辨識中，停頓之前的句子。 */
    private var earlier = ""

    /** 正在說的這一句，辨識器還可能修正。 */
    private var current = ""
    private var ended = false
    private var lastUpdate = 0L

    val text: String get() = join(locked, join(earlier, current))

    /** 收到辨識結果；[final] 表示這次辨識的最後結果。 */
    fun update(new: String, now: Long, final: Boolean = false) {
        if (new.isBlank()) return
        val paused = !final && now - lastUpdate >= PAUSE_MILLIS
        val shrunk = tokens(new).size * 2 < tokens(current).size
        if (earlier.isNotBlank() && covers(new, join(earlier, current), 0.8)) {
            earlier = "" // 有些版本最後會給出包含所有句子的完整結果
        } else if (current.isNotBlank() && (ended || paused || shrunk) && !continues(new)) {
            earlier = join(earlier, current)
        }
        current = new
        ended = false
        lastUpdate = now
    }

    /** 辨識器表示這一句說完了。 */
    fun endUtterance() {
        ended = true
    }

    /** 這次辨識結束，接下來的內容來自新的辨識。 */
    fun endSession() {
        locked = text
        earlier = ""
        current = ""
        ended = false
    }

    private fun join(a: String, b: String) = joinSpeech(a, b, spaced)

    /** 新結果仍保留目前這一句的大部分內容，表示是同一句的延伸或修正。 */
    private fun continues(new: String): Boolean {
        val old = letters(current)
        return letters(new).commonPrefixWith(old).length * 2 >= old.length || covers(new, current, 0.5)
    }

    /** [old] 的詞依序出現在 [new] 裡的比例是否達到 [ratio]。 */
    private fun covers(new: String, old: String, ratio: Double): Boolean {
        val a = tokens(old)
        val b = tokens(new)
        var row = IntArray(b.size + 1)
        for (x in a) {
            val next = IntArray(b.size + 1)
            for (j in b.indices) next[j + 1] = if (x == b[j]) row[j] + 1 else maxOf(row[j + 1], next[j])
            row = next
        }
        return row.last() >= a.size * ratio
    }

    private fun letters(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun tokens(s: String): List<String> =
        if (spaced) s.split(' ').map(::letters).filter { it.isNotEmpty() } else letters(s).map { it.toString() }

    private companion object {
        /** 隔這麼久才有新結果，視為說話停頓過。 */
        const val PAUSE_MILLIS = 700L
    }
}
