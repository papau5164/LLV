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
            PhonicsGroup.PY_INITIALS to 23, PhonicsGroup.PY_FINALS to 36, PhonicsGroup.PY_TONES to 5,
            PhonicsGroup.KO_VOWELS to 10, PhonicsGroup.KO_CONSONANTS to 14, PhonicsGroup.KO_TENSE to 5,
            PhonicsGroup.KO_DIPHTHONGS to 11, PhonicsGroup.KO_FINALS to 7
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
            assertTrue(ex.meanings.values.none { it.isBlank() }, item.id)
        }
    }

    /** 把韓文音節拆成 初聲、中聲、終聲，確認例詞真的含有該符號。 */
    @Test
    fun hangulExamples_containSymbol() {
        val ini = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
        val vow = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
        // 終聲的七種代表音（索引為 Unicode 終聲序號）
        val sounds = ",k,k,k,n,n,n,t,l,k,m,l,l,l,p,l,m,p,p,t,t,ng,t,t,k,t,p,t".split(',')
        for (item in PhonicsData.of(Lang.KO)) {
            val syllables = item.example!!.text.map { it - '가' }
            val found = if (item.group == PhonicsGroup.KO_FINALS) syllables.any { "-" + sounds[it % 28] == item.reading }
            else syllables.any { item.symbol == ini[it / 588].toString() || item.symbol == vow[it % 588 / 28].toString() } ||
                (item.symbol == "ㅇ" && syllables.any { it % 28 == 21 })
            assertTrue(found, "${item.id} 例詞 ${item.example!!.text}")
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
}
