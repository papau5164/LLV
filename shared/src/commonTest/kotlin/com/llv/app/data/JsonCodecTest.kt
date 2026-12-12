package com.llv.app.data

import kotlinx.serialization.json.JsonObject
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test
import kotlin.test.assertFailsWith

class JsonCodecTest {

    private fun roundTrip(o: JsonObject) = JsonCodec.parse(o.toString())

    @Test
    fun words_roundTrip() {
        val d = WordsDoc(
            listOf(word(1, "one"), word(10_001, "mine", tags = emptySet())),
            seedVersion = 5, editedBuiltIns = setOf(1), deletedBuiltIns = setOf(2, 3)
        )
        assertEquals(d, JsonCodec.decodeWords(roundTrip(JsonCodec.encodeWords(d))))
    }

    @Test
    fun v5Words_withoutSeedVersion() {
        val raw = """{"version":5,"words":[{"id":1,"forms":{"en":{"text":"one","reading":""}},"tags":[1]}]}"""
        val d = JsonCodec.decodeWords(JsonCodec.parse(raw))
        assertEquals(5, d.formatVersion)
        assertEquals(5, d.seedVersion)
        assertEquals("one", d.words.single().text(Lang.EN))
    }

    @Test
    fun tags_roundTrip() {
        val d = TagsDoc(listOf(tag(1, "A"), tag(100, "B")), editedBuiltIns = setOf(1))
        assertEquals(d, JsonCodec.decodeTags(roundTrip(JsonCodec.encodeTags(d))))
    }

    @Test
    fun stats_roundTrip_andLegacy() {
        val m = mapOf(StatsKey(5, Lang.ZH_HANS, Lang.JA) to WordStats(1, 2, 1, 99, 3, 1234))
        assertEquals(StatsDoc(m), JsonCodec.decodeStats(roundTrip(JsonCodec.encodeStats(m))))

        val v1 = """{"version":1,"stats":{"7":{"correct":2,"wrong":1,"late":1,"last":5}}}"""
        val d = JsonCodec.decodeStats(JsonCodec.parse(v1))
        assertTrue(d.stats.isEmpty())
        assertEquals(WordStats(2, 1, 1, 5), d.legacy[7])
    }

    @Test
    fun statsKey_encoding() {
        val k = StatsKey(42, Lang.ZH_HANS, Lang.EN)
        assertEquals(k, StatsKey.decode(k.encode()))
        assertEquals(null, StatsKey.decode("42"))
    }

    @Test
    fun backup_roundTrip() {
        val b = Backup(
            WordsDoc(listOf(word(1, "one")), 5),
            TagsDoc(listOf(tag(1, "A"))),
            mapOf(StatsKey(1, Lang.JA, Lang.EN) to WordStats(correct = 1))
        )
        assertEquals(b, JsonCodec.decodeBackup(roundTrip(JsonCodec.encodeBackup(b))))
    }

    @Test
    fun backup_rejectsOtherJson() {
        assertFailsWith<IllegalArgumentException> { JsonCodec.decodeBackup(JsonCodec.parse("""{"words":[]}""")) }
    }

    @Test
    fun backup_prettyOutput_parsesBack() {
        val b = Backup(WordsDoc(listOf(word(1, "one")), 5), TagsDoc(listOf(tag(1, "A"))), emptyMap())
        assertEquals(b, JsonCodec.decodeBackup(JsonCodec.parse(JsonCodec.pretty(JsonCodec.encodeBackup(b)))))
    }

    /** 舊版（org.json）寫出的檔案：數字可能帶小數點、欄位可能缺少 → 與舊版相同的寬鬆讀法。 */
    @Test
    fun lenientNumbers_andMissingFields() {
        val raw = """{"version":2,"stats":{"3:EN>JA":{"correct":2.0,"wrong":"1","last":7}}}"""
        assertEquals(WordStats(correct = 2, wrong = 1, lastStudied = 7), JsonCodec.decodeStats(JsonCodec.parse(raw)).stats.values.single())
    }
}
