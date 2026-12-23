package com.llv.app.i18n

import com.llv.app.chat.ChatLevel
import com.llv.app.chat.ChatScenario
import com.llv.app.data.Lang
import com.llv.app.data.PhonicsData
import com.llv.app.data.PhonicsGroup
import com.llv.app.ui.ChatText
import com.llv.app.ui.LlmText
import com.llv.app.ui.PhonicsText
import com.llv.app.ui.UiText
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 每種語言的內容是否完整。用反射收集所有畫面字串，新增字串或語言時不必改這個測試。
 * 失敗訊息會列出缺少的內容（單字是否齊全見 BundledSeedTest）。
 */
class LanguagePackTest {
    /** 字串直接寫在程式裡的語言；其他語言用語言檔。 */
    private val inline = setOf(Lang.EN, Lang.JA, Lang.ZH, Lang.ZH_HANS)

    @Suppress("UNCHECKED_CAST")
    private fun flatten(v: Any?): List<Map<Lang, String>> {
        val m = v as? Map<*, *> ?: return emptyList()
        return if (m.values.all { it is Map<*, *> }) m.values.flatMap(::flatten) else listOf(m as Map<Lang, String>)
    }

    /** 物件裡所有字串：屬性，以及參數是列舉或布林的函式（每種參數都呼叫一次）。 */
    private fun stringsOf(o: Any): List<Map<Lang, String>> = o.javaClass.declaredMethods
        .filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic && Map::class.java.isAssignableFrom(it.returnType) }
        .filter { m -> m.parameterTypes.all { it.isEnum || it == Boolean::class.java } }
        .flatMap { m ->
            val args = m.parameterTypes.fold(listOf(emptyList<Any>())) { acc, type ->
                val values = if (type.isEnum) type.enumConstants.toList() else listOf(true, false)
                acc.flatMap { a -> values.map { a + it } }
            }
            args.flatMap { flatten(m.invoke(o, *it.toTypedArray())) }
        }

    private val ui = listOf(UiText, ChatText, LlmText, PhonicsText).flatMap(::stringsOf) +
        PhonicsGroup.entries.map { it.names } + ChatLevel.entries.map { it.names } + ChatScenario.entries.map { it.names }
    private val meanings = PhonicsData.all.mapNotNull { it.example?.meanings }

    private fun placeholders(s: String) = Regex("""%\d+\$[sd]""").findAll(s).map { it.value }.toList().sorted()

    @Test
    fun strings_areCollected() = assertTrue(ui.size > 240 && meanings.size > 150, "${ui.size} / ${meanings.size}")

    @Test
    fun everyLanguage_isInlineOrHasOnePack() =
        assertEquals(Lang.entries.toSet() - inline, LanguagePacks.all.map { it.lang }.toSet())

    @Test
    fun inlineStrings_areComplete() {
        for (s in ui + meanings) for (l in inline) {
            assertTrue(s[l] != null && (s[l]!!.isNotBlank() || s.getValue(Lang.EN).isBlank() || l == Lang.EN), "$l 缺少：$s")
            assertEquals(placeholders(s.getValue(Lang.EN)), placeholders(s.getValue(l)).takeIf { s[Lang.EN]!!.isNotEmpty() }.orEmpty(), "$l 參數不同：$s")
        }
    }

    @Test
    fun packs_areComplete() {
        for (p in LanguagePacks.all) {
            fun check(kind: String, source: List<Map<Lang, String>>, translated: Map<String, String>) {
                val needed = source.filter { p.lang !in it }.map { it.getValue(Lang.EN) }.filter { it.isNotEmpty() }.toSet()
                assertEquals(emptySet(), needed - translated.filterValues { it.isNotBlank() }.keys, "${p.lang} $kind 沒翻譯")
                assertEquals(emptySet(), translated.keys - needed, "${p.lang} $kind 有用不到的翻譯（原文改過？）")
                translated.forEach { (en, t) -> assertEquals(placeholders(en), placeholders(t), "${p.lang} 參數不同：$en") }
            }
            check("介面", ui, p.ui)
            check("例詞", meanings, p.meanings)
        }
    }

    @Test
    fun everyLanguage_hasNamesAndPhonics() {
        assertEquals(Lang.entries.toSet(), UiText.LANG_LABELS.keys)
        assertEquals(Lang.entries.toSet(), UiText.READING_NAMES.keys)
        assertEquals(Lang.entries.toSet(), PhonicsData.all.map { it.lang }.toSet())
        assertEquals(Lang.entries.size, Lang.entries.map { it.code }.toSet().size)
    }
}
