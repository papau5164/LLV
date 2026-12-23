package com.llv.app.llm

import com.llv.app.platform.SecretStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val KEY = "sk-secret-1234567890abcd"

private class FakeSecrets(var works: Boolean = true) : SecretStore {
    val map = mutableMapOf<String, String>()
    override fun get(name: String) = map[name]
    override fun put(name: String, value: String): Boolean { if (works) map[name] = value; return works }
    override fun remove(name: String) { map.remove(name) }
}

class LlmTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val HttpRequestData.bearer get() = headers[HttpHeaders.Authorization]

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        LlmClient(HttpClient(MockEngine { requests += it; handler(it) }) { llmDefaults() })

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private val endpoint = LlmEndpoint("https://x.test/v1", KEY)
    private val models = """{"data":[{"id":"b"},{"id":"models/a"},{"no":"id"}]}"""

    // ---------- 位址 ----------

    @Test
    fun normalizeUrl() {
        fun n(s: String) = LlmRules.normalizeUrl(s)
        assertEquals("https://api.openai.com/v1", n(" https://api.openai.com/v1/ "))
        assertEquals("https://api.openai.com/v1", n("api.openai.com"))
        assertEquals("http://192.168.1.5:8000/v1", n("192.168.1.5:8000"))
        assertEquals("http://my-pc:11434/v1", n("my-pc:11434/v1/chat/completions"))
        assertEquals("https://h.test/api/v4", n("https://h.test/api/v4/models"))
        assertEquals("http://[fd00::1]:8000/v1", n("http://[fd00::1]:8000"))
        for (bad in listOf("", "ftp://x/v1", "https://", "https://user:pw@evil.test/v1", "https://a b.test", "https://a.test/v1?k=1"))
            assertNull(n(bad), bad)
    }

    @Test
    fun insecureHosts() {
        for (ok in listOf("http://10.0.0.1/v1", "http://100.101.2.3:8000/v1", "http://pc/v1", "http://pc.tail1.ts.net/v1", "https://a.com/v1", "http://[::1]:80/v1"))
            assertFalse(LlmRules.isInsecure(ok), ok)
        for (bad in listOf("http://a.com/v1", "http://8.8.8.8/v1", "http://100.200.1.1/v1", "http://172.32.0.1/v1"))
            assertTrue(LlmRules.isInsecure(bad), bad)
    }

    @Test
    fun catalog_isNormalized() = LlmCatalog.entries.forEach { assertEquals(it.url, LlmRules.normalizeUrl(it.url)) }

    // ---------- 連線 ----------

    @Test
    fun connect_verifiesKey() = runTest {
        val c = client { if (it.bearer == "Bearer $KEY") json(models) else json("""{"error":"no"}""", HttpStatusCode.Unauthorized) }
        assertEquals(ConnectionInfo(listOf("a", "b"), keyVerified = true), c.connect(endpoint))
        assertEquals("https://x.test/v1/models", requests.first().url.toString())
        assertEquals(LlmErrorKind.AUTH, assertFailsWith<LlmException> { c.connect(LlmEndpoint(endpoint.baseUrl, "wrong")) }.kind)
    }

    @Test
    fun connect_publicList_cannotVerifyKey() = runTest {
        val c = client { json(models) }
        assertEquals(false, c.connect(endpoint).keyVerified)
        assertNull(c.connect(LlmEndpoint(endpoint.baseUrl, null)).keyVerified)
        assertNull(requests.last().bearer)
    }

    @Test
    fun errors_areClassified_andKeyIsMasked() = runTest {
        for ((code, kind) in mapOf(
            302 to LlmErrorKind.REDIRECT, 400 to LlmErrorKind.REJECTED, 403 to LlmErrorKind.AUTH, 404 to LlmErrorKind.NOT_FOUND,
            429 to LlmErrorKind.RATE_LIMIT, 503 to LlmErrorKind.SERVER
        )) {
            requests.clear()
            val c = client {
                respond("""{"error":{"message":"bad key $KEY"}}""", HttpStatusCode.fromValue(code), headersOf(HttpHeaders.Location, "https://evil.test/"))
            }
            val x = assertFailsWith<LlmException> { c.listModels(endpoint) }
            assertEquals(kind, x.kind)
            assertFalse(KEY in x.detail || KEY in x.message!!, x.detail)
            assertTrue("bad key ***" in x.detail, x.detail)
            assertEquals(1, requests.size, "不可跟隨轉址")
        }
        val broken = client { throw IllegalStateException("cannot reach $KEY") }
        val x = assertFailsWith<LlmException> { broken.listModels(endpoint) }
        assertEquals(LlmErrorKind.UNREACHABLE, x.kind)
        assertFalse(KEY in x.toString() || KEY in endpoint.toString())
        val html = client { respond("<html>") }
        assertEquals(LlmErrorKind.BAD_RESPONSE, assertFailsWith<LlmException> { html.listModels(endpoint) }.kind)
    }

    // ---------- 對話 ----------

    @Test
    fun chat_sendsOpenAiFormat() = runTest {
        val c = client { json("""{"choices":[{"message":{"role":"assistant","content":"OK"}}]}""") }
        assertEquals("OK", c.chat(endpoint, "m1", listOf(ChatMessage("user", "嗨 \"x\""))))
        val r = requests.single()
        assertEquals("https://x.test/v1/chat/completions", r.url.toString())
        assertEquals("""{"model":"m1","messages":[{"role":"user","content":"嗨 \"x\""}],"stream":false}""", (r.body as TextContent).text)
        val empty = client { json("""{"choices":[{"message":{"content":null}}]}""") }
        assertEquals(LlmErrorKind.EMPTY, assertFailsWith<LlmException> { empty.chat(endpoint, "m", emptyList()) }.kind)
    }

    @Test
    fun stream_parsesSse() = runTest {
        fun sse(body: String) = client { respond(body, headers = headersOf(HttpHeaders.ContentType, "text/event-stream")) }
        val ok = ": ping\n\ndata: {\"choices\":[{\"delta\":{\"role\":\"assistant\"}}]}\n\ndata: {\"choices\":[{\"delta\":{\"content\":\"你\"}}]}\r\n\r\n" +
            "data:{\"choices\":[{\"delta\":{\"content\":\"好\"}}]}\n\ndata: {\"choices\":[],\"usage\":{}}\n\ndata: [DONE]\n\ndata: garbage\n"
        assertEquals(listOf("你", "好"), sse(ok).chatStream(endpoint, "m", emptyList()).toList())
        val err = assertFailsWith<LlmException> { sse("data: {\"error\":{\"message\":\"boom $KEY\"}}\n\n").chatStream(endpoint, "m", emptyList()).toList() }
        assertEquals(LlmErrorKind.SERVER to "boom ***", err.kind to err.detail)
        assertEquals(LlmErrorKind.EMPTY, assertFailsWith<LlmException> { sse("data: [DONE]\n\n").chatStream(endpoint, "m", emptyList()).toList() }.kind)
        val plain = client { json("""{"choices":[{"message":{"content":"整段"}}]}""") }
        assertEquals(listOf("整段"), plain.chatStream(endpoint, "m", emptyList()).toList())
    }

    // ---------- 設定 ----------

    @Test
    fun provider_keyIsStoredSeparately_andNotSentToNewUrl() = runTest {
        val secrets = FakeSecrets()
        var saved = LlmConfig()
        val s = LlmSettings(secrets, client { json(models) }) { saved = it }
        val id = s.saveProvider(ProviderDraft(null, " 我的 ", "x.test", " $KEY ")).getOrThrow()
        assertEquals(LlmProvider(id, "我的", "https://x.test/v1", "abcd"), saved.provider(id))
        assertEquals(KEY, secrets.map.values.single())
        assertFalse(KEY in Json.encodeToString(LlmConfig.serializer(), saved))

        val moved = ProviderDraft(id, "我的", "https://evil.test/v1")
        assertEquals(DraftError.KEY_REQUIRED_FOR_NEW_URL, s.check(moved))
        assertFailsWith<IllegalArgumentException> { s.testConnection(moved) }
        assertTrue(s.saveProvider(moved).isFailure)
        assertTrue(requests.isEmpty())

        // 位址沒變：沿用已儲存的金鑰
        s.testConnection(ProviderDraft(id, "", "https://x.test/v1/"))
        assertEquals("Bearer $KEY", requests.first().bearer)
        // 移除金鑰後可以換位址，且不再送出金鑰
        requests.clear()
        s.testConnection(moved.copy(removeKey = true))
        assertNull(requests.first().bearer)
        s.saveProvider(moved.copy(removeKey = true)).getOrThrow()
        assertFalse(saved.provider(id)!!.hasKey)
        assertTrue(secrets.map.isEmpty())
    }

    @Test
    fun provider_validation() {
        val s = LlmSettings(FakeSecrets(works = false), client { json(models) }) {}
        assertEquals(DraftError.NAME, s.check(ProviderDraft(null, " ", "x.test")))
        assertEquals(DraftError.URL, s.check(ProviderDraft(null, "a", "ftp://x")))
        assertEquals(DraftError.KEY, s.check(ProviderDraft(null, "a", "x.test", "金鑰")))
        val x = s.saveProvider(ProviderDraft(null, "a", "x.test", KEY)).exceptionOrNull() as DraftException
        assertEquals(DraftError.KEY_STORE_FAILED, x.error)
        assertTrue(s.config.providers.isEmpty(), "金鑰沒存成功時不可留下供應商")
        assertEquals("****", LlmRules.keyHint("short"))
        assertEquals("agnes", LlmRules.cleanName("\n agnes\n────\n────"))
        assertEquals(DraftError.NAME, s.check(ProviderDraft(null, "───", "x.test")))
    }

    @Test
    fun lostKey_reportsAuth_andDeleteRemovesKey() = runTest {
        val secrets = FakeSecrets()
        val s = LlmSettings(secrets, client { json(models) }) {}
        val id = s.saveProvider(ProviderDraft(null, "a", "x.test", KEY)).getOrThrow()
        s.update { it.addModel(id, "m") }
        secrets.map.clear()
        assertEquals(LlmErrorKind.AUTH, assertFailsWith<LlmException> { s.testModel(s.config.models.single()) }.kind)
        assertTrue(requests.isEmpty())
        s.saveProvider(ProviderDraft(id, "a", "x.test", KEY)).getOrThrow()
        s.deleteProvider(id)
        assertTrue(secrets.map.isEmpty())
        assertEquals(LlmConfig(), s.config)
    }

    @Test
    fun models_purposesAndSwitches() {
        var c = LlmConfig().upsertProvider(LlmProvider(1, "p", "https://x.test/v1")).addModel(1, "big").addModel(1, "small").addModel(1, " big ")
        assertEquals(listOf("big", "small"), c.models.map { it.name })
        val (big, small) = c.models
        assertEquals(big, c.modelFor(LlmPurpose.CHAT))
        assertEquals(big, c.modelFor(LlmPurpose.GRADE))
        c = c.select(LlmPurpose.GRADE, small.id)
        assertEquals(small, c.modelFor(LlmPurpose.GRADE))
        assertNull(c.updateModel(small.copy(enabled = false)).modelFor(LlmPurpose.GRADE))
        assertNull(c.upsertProvider(c.provider(1)!!.copy(enabled = false)).modelFor(LlmPurpose.CHAT))
        assertNull(c.removeModel(big.id).chatModel)
        assertNotNull(c.removeModel(big.id).gradeModel)
        assertEquals(c, Json.decodeFromString(LlmConfig.serializer(), Json.encodeToString(LlmConfig.serializer(), c)))
    }
}
