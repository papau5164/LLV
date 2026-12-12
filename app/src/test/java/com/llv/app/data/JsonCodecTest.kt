package com.llv.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class JsonCodecTest {

    private fun roundTrip(o: JSONObject) = JSONObject(o.toString())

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
        val d = JsonCodec.decodeWords(JSONObject(raw))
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
        val d = JsonCodec.decodeStats(JSONObject(v1))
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

    @Test(expected = IllegalArgumentException::class)
    fun backup_rejectsOtherJson() {
        JsonCodec.decodeBackup(JSONObject("""{"words":[]}"""))
    }

    /** 驗證打包進 APK 的 assets/seed.json（由 tools/gen_seed.py 產生）。 */
    @Test
    fun bundledSeed_isValid() {
        val f = listOf(File("src/main/assets/seed.json"), File("app/src/main/assets/seed.json")).first { it.exists() }
        val seed = JsonCodec.decodeSeed(JSONObject(f.readText()))
        assertEquals(602, seed.words.size)
        assertEquals(10, seed.tags.size)
        assertEquals(seed.words.size, seed.wordIds.size) // id 不重複
        assertTrue(seed.words.all { SeedMerger.isBuiltInWord(it.id) })
        assertTrue(seed.tags.all { it.builtIn && it.id < SeedMerger.USER_TAG_ID_START })
        assertTrue(seed.words.all { w -> w.tags.isNotEmpty() && w.tags.all { it in seed.tagIds } })
        assertTrue(seed.words.all { w -> Lang.entries.all { w.hasText(it) } })
    }
}
