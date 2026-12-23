package com.llv.app.data

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 讀實際檔案，只在 JVM（Android host test）執行。 */
class BundledSeedTest {
    /** 驗證打包進 APK 的 assets/seed.json（由 tools/gen_seed.py 產生）。 */
    @Test
    fun bundledSeed_isValid() {
        val f = listOf(File("../app/src/main/assets/seed.json"), File("app/src/main/assets/seed.json")).first { it.exists() }
        val seed = JsonCodec.decodeSeed(JsonCodec.parse(f.readText()))
        assertEquals(602, seed.words.size)
        assertEquals(10, seed.tags.size)
        assertEquals(seed.words.size, seed.wordIds.size) // id 不重複
        assertTrue(seed.words.all { SeedMerger.isBuiltInWord(it.id) })
        assertTrue(seed.tags.all { it.builtIn && it.id < SeedMerger.USER_TAG_ID_START })
        assertTrue(seed.words.all { w -> w.tags.isNotEmpty() && w.tags.all { it in seed.tagIds } })
        for (lang in Lang.entries) {
            assertEquals(emptyList(), seed.words.filter { !it.hasText(lang) || it.reading(lang).isBlank() }.map { it.id }, "$lang 缺少單字或讀音")
            assertTrue(seed.tags.all { !it.names[lang].isNullOrBlank() }, "$lang 缺少標籤名稱")
        }
    }
}
