package com.llv.app.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhonicsDataTest {

    @Test
    fun counts_matchPlan() {
        val expected = mapOf(
            PhonicsGroup.EN_LETTERS to 26,
            PhonicsGroup.JA_SEION to 46, PhonicsGroup.JA_DAKUON to 20,
            PhonicsGroup.JA_HANDAKUON to 5, PhonicsGroup.JA_YOON to 33,
            PhonicsGroup.ZH_INITIALS to 21, PhonicsGroup.ZH_MEDIALS to 3,
            PhonicsGroup.ZH_FINALS to 13, PhonicsGroup.ZH_TONES to 5,
            PhonicsGroup.PY_INITIALS to 23, PhonicsGroup.PY_FINALS to 36, PhonicsGroup.PY_TONES to 5
        )
        assertEquals(expected, PhonicsData.all.groupingBy { it.group }.eachCount())
    }

    @Test
    fun items_areComplete() {
        val all = PhonicsData.all
        assertEquals(all.size, all.map { it.id }.toSet().size, "id 重複")
        for (item in all) {
            assertTrue(item.symbol.isNotBlank() && item.reading.isNotBlank(), item.id)
            assertTrue(item.speech.isNotEmpty() && item.speech.none { it.isBlank() }, item.id)
            assertEquals(item.speech.size, item.speech.toSet().size, "${item.id} 候選重複")
        }
    }

    @Test
    fun examples_containSymbol_andAllMeanings() {
        for (item in PhonicsData.of(Lang.EN) + PhonicsData.of(Lang.JA)) {
            val ex = item.example!!
            val source = ex.reading.ifBlank { ex.text.uppercase() }
            assertTrue(item.symbol in source || item.alt in source, "${item.id} 例詞 $source 不含符號")
            assertEquals(Lang.entries.toSet(), ex.meanings.keys, item.id)
            assertTrue(ex.meanings.values.none { it.isBlank() }, item.id)
        }
    }

    @Test
    fun kana_tablePositionsAreUnique() {
        PhonicsData.of(Lang.JA).groupBy { it.group }.forEach { (group, items) ->
            assertEquals(items.size, items.map { it.row to it.column }.toSet().size, group.name)
        }
        val byId = PhonicsData.all.associateBy { it.id }
        assertEquals("キャ", byId.getValue("ja:きゃ").alt)
        assertEquals(4, byId.getValue("ja:よ").column)
        assertEquals(4, byId.getValue("ja:を").column)
    }

    @Test
    fun check_roundTripAndReport() {
        val results = mapOf("ja:あ" to 0, "zh:ㄅ" to 1, "zh-Hans:eng" to PhonicsCheck.BAD)
        assertEquals(results, PhonicsCheck.decode(PhonicsCheck.encode(results)))
        val report = PhonicsCheck.report("test", results)
        assertTrue("ㄅ：改用「波」" in report, report)
        assertTrue("✗ eng" in report, report)
        assertTrue("あ" !in report, report)
    }
}
