package com.llv.app.llm

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.prepareGet
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.HttpStatement
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.utils.io.readLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject

enum class LlmErrorKind {
    /** 連不上（位址錯、沒開機、不在同一個網路）。 */
    UNREACHABLE, TIMEOUT,

    /** 401 / 403：金鑰錯誤或沒有權限。 */
    AUTH, NOT_FOUND, RATE_LIMIT, SERVER,

    /** 伺服器要求轉址；不跟隨，避免金鑰與對話被帶到別處。 */
    REDIRECT,

    /** 其他 4xx，通常是參數或模型名稱不被接受。 */
    REJECTED,

    /** 回應不是 OpenAI 相容格式。 */
    BAD_RESPONSE,

    /** 有回應但沒有內容。 */
    EMPTY
}

/** [detail]：伺服器的原始訊息（已遮蔽金鑰），只在設定頁測試時顯示。 */
class LlmException(val kind: LlmErrorKind, val detail: String = "", cause: Throwable? = null) :
    Exception("$kind $detail", cause)

/** 連線目標。刻意不是 data class：自動產生的 toString 會把金鑰印出來。 */
class LlmEndpoint(val baseUrl: String, val key: String?)

data class ChatMessage(val role: String, val content: String)

/**
 * 連線結果。[keyVerified]：null＝沒有金鑰；false＝模型清單本來就公開，讀得到不代表金鑰正確。
 */
data class ConnectionInfo(val models: List<String>, val keyVerified: Boolean?)

/** 各平台引擎共用的設定。不安裝 Logging，避免金鑰或對話寫入 Log。 */
fun HttpClientConfig<*>.llmDefaults() {
    followRedirects = false
    expectSuccess = false
    install(HttpTimeout) { connectTimeoutMillis = 10_000 }
}

/** OpenAI 相容 API（/models、/chat/completions）；雲端與地端共用。 */
class LlmClient(private val http: HttpClient) {

    suspend fun connect(e: LlmEndpoint): ConnectionInfo {
        val models = listModels(e)
        val verified = if (e.key == null) null else try {
            listModels(LlmEndpoint(e.baseUrl, null))
            false
        } catch (_: LlmException) {
            true
        }
        return ConnectionInfo(models, verified)
    }

    suspend fun listModels(e: LlmEndpoint): List<String> = guarded(e) {
        http.prepareGet("${e.baseUrl}/models") {
            auth(e)
            timeout { requestTimeoutMillis = 20_000 }
        }.executeChecked(e) { r ->
            val root = parse(r.bodyAsText())
            // 多數是 {"data":[…]}，少數直接回傳陣列
            val list = (root as? JsonArray) ?: (root as? JsonObject)?.get("data") as? JsonArray
                ?: throw LlmException(LlmErrorKind.BAD_RESPONSE)
            list.mapNotNull { (it as? JsonObject)?.text("id")?.removePrefix("models/") }.distinct().sorted()
        }
    }

    /** 一次取得完整回答。 */
    suspend fun chat(e: LlmEndpoint, model: String, messages: List<ChatMessage>): String = guarded(e) {
        http.preparePost("${e.baseUrl}/chat/completions") {
            chatBody(e, model, messages, stream = false)
            // 地端模型第一次載入可能很久
            timeout { requestTimeoutMillis = 120_000; socketTimeoutMillis = 120_000 }
        }.executeChecked(e) { r ->
            answerOf(parse(r.bodyAsText())).ifBlank { throw LlmException(LlmErrorKind.EMPTY) }
        }
    }

    /** 串流回答（SSE），逐段送出文字；不支援串流而直接回傳 JSON 的伺服器也能用。 */
    fun chatStream(e: LlmEndpoint, model: String, messages: List<ChatMessage>): Flow<String> = channelFlow {
        guarded(e) {
            http.preparePost("${e.baseUrl}/chat/completions") {
                chatBody(e, model, messages, stream = true)
                // 不限總時間，只限制多久沒有新資料
                timeout {
                    requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                    socketTimeoutMillis = 120_000
                }
            }.executeChecked(e) { r ->
                var any = false
                if (r.contentType()?.match(ContentType.Application.Json) == true) {
                    answerOf(parse(r.bodyAsText())).takeIf { it.isNotBlank() }?.let { any = true; send(it) }
                } else {
                    val body = r.bodyAsChannel()
                    while (true) {
                        val line = body.readLine() ?: break
                        if (!line.startsWith("data:")) continue // 空行、註解（: keep-alive）、event:
                        val data = line.substring(5).trim()
                        if (data == "[DONE]") break
                        val o = parse(data) as? JsonObject ?: throw LlmException(LlmErrorKind.BAD_RESPONSE)
                        o["error"]?.takeIf { it is JsonObject || it is JsonPrimitive && it.contentOrNull != null }
                            ?.let { throw LlmException(LlmErrorKind.SERVER, errorText(data)) }
                        val delta = (o.firstChoice()?.get("delta") as? JsonObject)?.text("content")
                        if (!delta.isNullOrEmpty()) { any = true; send(delta) }
                    }
                }
                if (!any) throw LlmException(LlmErrorKind.EMPTY)
            }
        }
    }

    // ---------- 內部 ----------

    private fun HttpRequestBuilder.auth(e: LlmEndpoint) { e.key?.let { bearerAuth(it) } }

    private fun HttpRequestBuilder.chatBody(e: LlmEndpoint, model: String, messages: List<ChatMessage>, stream: Boolean) {
        auth(e)
        contentType(ContentType.Application.Json)
        setBody(buildJsonObject {
            put("model", model)
            putJsonArray("messages") {
                messages.forEach { m -> addJsonObject { put("role", m.role); put("content", m.content) } }
            }
            put("stream", stream)
        }.toString())
    }

    private suspend fun <T> HttpStatement.executeChecked(e: LlmEndpoint, read: suspend (HttpResponse) -> T): T = execute { r ->
        val code = r.status.value
        if (code !in 200..299) {
            val kind = when (code) {
                in 300..399 -> LlmErrorKind.REDIRECT
                401, 403 -> LlmErrorKind.AUTH
                404 -> LlmErrorKind.NOT_FOUND
                408, 504 -> LlmErrorKind.TIMEOUT
                429 -> LlmErrorKind.RATE_LIMIT
                in 500..599 -> LlmErrorKind.SERVER
                else -> LlmErrorKind.REJECTED
            }
            throw LlmException(kind, "HTTP $code ${errorText(r.bodyAsText())}".trim())
        }
        read(r)
    }

    /** 統一轉成 [LlmException]，並遮蔽訊息中的金鑰。 */
    private suspend fun <T> guarded(e: LlmEndpoint, block: suspend () -> T): T = try {
        block()
    } catch (x: LlmException) {
        // 有些服務會在錯誤訊息裡重複收到的金鑰
        throw if (e.key != null && e.key in x.detail) LlmException(x.kind, x.detail.replace(e.key, "***")) else x
    } catch (x: HttpRequestTimeoutException) {
        throw LlmException(LlmErrorKind.TIMEOUT)
    } catch (x: ConnectTimeoutException) {
        throw LlmException(LlmErrorKind.UNREACHABLE)
    } catch (x: SocketTimeoutException) {
        throw LlmException(LlmErrorKind.TIMEOUT)
    } catch (x: CancellationException) {
        throw x
    } catch (x: Exception) {
        // 只留例外類型：訊息可能含位址或標頭內容
        throw LlmException(LlmErrorKind.UNREACHABLE, x::class.simpleName.orEmpty())
    }

    private fun parse(text: String): JsonElement =
        runCatching { Json.parseToJsonElement(text) }.getOrElse { throw LlmException(LlmErrorKind.BAD_RESPONSE) }

    private fun JsonObject.text(k: String): String? = (this[k] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.firstChoice(): JsonObject? = (this["choices"] as? JsonArray)?.firstOrNull() as? JsonObject

    private fun answerOf(root: JsonElement): String {
        val message = (root as? JsonObject)?.firstChoice()?.get("message") as? JsonObject
            ?: throw LlmException(LlmErrorKind.BAD_RESPONSE)
        return message.text("content").orEmpty()
    }

    /** 取出 {"error":{"message":…}} 或 {"error":"…"}；不是 JSON 時用原文前段。 */
    private fun errorText(body: String): String {
        val o = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull()
        val err = o?.get("error")
        val msg = (err as? JsonObject)?.text("message") ?: (err as? JsonPrimitive)?.contentOrNull ?: o?.text("message") ?: body
        return msg.replace(Regex("\\s+"), " ").trim().take(300)
    }
}
