package com.llv.app.data

/**
 * 基礎音試聽結果：符號 id → 唸得正確的候選編號（[PhonicsItem.speech] 的索引），
 * [BAD] 表示全部候選都唸錯。
 */
object PhonicsCheck {
    const val BAD = -1

    fun encode(results: Map<String, Int>): String =
        results.entries.joinToString("\n") { "${it.key}=${it.value}" }

    fun decode(text: String): Map<String, Int> =
        text.lines().mapNotNull { line ->
            val eq = line.lastIndexOf('=')
            if (eq <= 0) return@mapNotNull null
            val v = line.substring(eq + 1).toIntOrNull() ?: return@mapNotNull null
            line.substring(0, eq) to v
        }.toMap()

    /** 給開發者的報告：只列出需要修改的符號。 */
    fun report(device: String, results: Map<String, Int>, items: List<PhonicsItem> = PhonicsData.all): String =
        buildString {
            appendLine("LLV 基礎音試聽 [$device]")
            Lang.entries.forEach { lang ->
                val all = items.filter { it.lang == lang }
                val heard = all.filter { it.id in results }
                appendLine("${lang.ttsTag}：已聽 ${heard.size}/${all.size}")
                heard.forEach { item ->
                    val choice = results.getValue(item.id)
                    when {
                        choice == BAD -> appendLine("  ✗ ${item.symbol}：全部唸錯（${item.speech.joinToString("、")}）")
                        choice > 0 -> appendLine("  → ${item.symbol}：改用「${item.speech.getOrNull(choice)}」")
                    }
                }
            }
        }.trimEnd()
}
