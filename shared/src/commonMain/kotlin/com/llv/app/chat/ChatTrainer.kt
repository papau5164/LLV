package com.llv.app.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.llv.app.data.Lang
import com.llv.app.llm.ChatMessage
import com.llv.app.llm.LlmErrorKind
import com.llv.app.llm.LlmException
import com.llv.app.llm.LlmPurpose
import com.llv.app.platform.nowMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.launch

/**
 * 對話訓練的狀態與流程。請求在 ViewModel 的 scope 執行，旋轉螢幕或暫時離開畫面不會中斷。
 * [ask]：送出請求並回傳串流文字；沒有可用模型時回傳 null。
 */
class ChatTrainer(
    private val scope: CoroutineScope,
    private val ask: (LlmPurpose, List<ChatMessage>) -> Flow<String>?,
    private val save: (ChatDoc) -> Unit
) {
    /** 最近使用的在前。 */
    var conversations by mutableStateOf<List<Conversation>>(emptyList())
        private set

    // 進行中的請求與錯誤只留在記憶體。鍵：對話 id（下一句）或「對話 id／第幾句」（評分、翻譯）
    private val streaming = mutableStateMapOf<Long, String>()
    private val lineIssues = mutableStateMapOf<Long, ChatIssue>()
    private val busyTurns = mutableStateMapOf<String, Boolean>()
    private val turnIssues = mutableStateMapOf<String, ChatIssue>()

    fun load(d: ChatDoc) { conversations = d.conversations }

    fun conversation(id: Long): Conversation? = conversations.firstOrNull { it.id == id }

    /** AI 正在說的句子（逐段增加）；null＝沒有在等 AI。 */
    fun streamingLine(id: Long): String? = streaming[id]
    fun lineIssue(id: Long): ChatIssue? = lineIssues[id]
    fun isBusy(id: Long, turn: Int): Boolean = "$id/$turn" in busyTurns
    fun turnIssue(id: Long, turn: Int): ChatIssue? = turnIssues["$id/$turn"]

    /** 開始新對話，並請 AI 說第一句；回傳對話 id。 */
    fun start(lang: Lang, explain: Lang, scenario: ChatScenario, level: ChatLevel): Long {
        val id = (conversations.maxOfOrNull { it.id } ?: 0L) + 1L
        conversations = (listOf(Conversation(id, lang, explain, scenario, level, updatedAt = nowMillis())) + conversations).take(MAX_CONVERSATIONS)
        persist()
        requestLine(id)
        return id
    }

    /** 送出使用者的一句：評分與 AI 下一句同時進行。AI 還在說話時不接受。 */
    fun send(id: Long, text: String): Boolean {
        val c = conversation(id) ?: return false
        val t = text.trim()
        if (t.isEmpty() || id in streaming) return false
        append(id, ChatTurn(fromUser = true, text = t))
        grade(id, c.turns.size)
        requestLine(id)
        return true
    }

    /** 請 AI 說下一句（也用於失敗後重試）。 */
    fun requestLine(id: Long) {
        val c = conversation(id) ?: return
        // 已經輪到使用者時不重複要求
        if (id in streaming || c.turns.lastOrNull()?.fromUser == false) return
        lineIssues.remove(id)
        streaming[id] = ""
        scope.launch {
            try {
                val flow = ask(LlmPurpose.CHAT, ChatPrompts.nextLine(c)) ?: throw NoModelException()
                val raw = StringBuilder()
                flow.collect {
                    raw.append(it)
                    streaming[id] = ChatPrompts.stripThinking(raw.toString())
                }
                val line = ChatPrompts.stripThinking(raw.toString())
                if (line.isEmpty()) throw LlmException(LlmErrorKind.EMPTY)
                append(id, ChatTurn(fromUser = false, text = line))
            } catch (e: LlmException) {
                lineIssues[id] = ChatIssue.Llm(e.kind, e.detail)
            } catch (_: NoModelException) {
                lineIssues[id] = ChatIssue.NoModel
            } finally {
                streaming.remove(id)
            }
        }
    }

    /** 評分第 [index] 句（也用於重試）。 */
    fun grade(id: Long, index: Int) = onTurn(id, index) { c, turn ->
        if (!turn.fromUser) return@onTurn
        val raw = answer(LlmPurpose.GRADE, ChatPrompts.grade(c, index))
        val grade = ChatPrompts.parseGrade(raw)
        if (grade == null) turnIssues["$id/$index"] = ChatIssue.BadGradeFormat
        else updateTurn(id, index) { it.copy(grade = grade) }
    }

    /** 取得 AI 句子的翻譯；已經有時直接使用。 */
    fun translate(id: Long, index: Int, then: (String) -> Unit = {}) {
        conversation(id)?.turns?.getOrNull(index)?.translation?.let { return then(it) }
        onTurn(id, index) { c, turn ->
            val t = ChatPrompts.stripThinking(answer(LlmPurpose.CHAT, ChatPrompts.translate(c, turn.text)))
            if (t.isEmpty()) throw LlmException(LlmErrorKind.EMPTY)
            updateTurn(id, index) { it.copy(translation = t) }
            then(t)
        }
    }

    fun delete(id: Long) {
        conversations = conversations.filter { it.id != id }
        persist()
    }

    private class NoModelException : Exception()

    private suspend fun answer(p: LlmPurpose, messages: List<ChatMessage>): String =
        (ask(p, messages) ?: throw NoModelException()).fold(StringBuilder()) { b, s -> b.append(s) }.toString()

    private fun onTurn(id: Long, index: Int, block: suspend (Conversation, ChatTurn) -> Unit) {
        val key = "$id/$index"
        val c = conversation(id) ?: return
        val turn = c.turns.getOrNull(index) ?: return
        if (key in busyTurns) return
        busyTurns[key] = true
        turnIssues.remove(key)
        scope.launch {
            try {
                block(c, turn)
            } catch (e: LlmException) {
                turnIssues[key] = ChatIssue.Llm(e.kind, e.detail)
            } catch (_: NoModelException) {
                turnIssues[key] = ChatIssue.NoModel
            } finally {
                busyTurns.remove(key)
            }
        }
    }

    private fun append(id: Long, turn: ChatTurn) = update(id) { it.copy(turns = it.turns + turn) }

    private fun updateTurn(id: Long, index: Int, f: (ChatTurn) -> ChatTurn) =
        update(id) { c -> c.copy(turns = c.turns.mapIndexed { i, t -> if (i == index) f(t) else t }) }

    /** 對話可能在等待期間被刪除：找不到時不動作。 */
    private fun update(id: Long, f: (Conversation) -> Conversation) {
        val c = conversation(id) ?: return
        conversations = listOf(f(c).copy(updatedAt = nowMillis())) + conversations.filter { it.id != id }
        persist()
    }

    private fun persist() = save(ChatDoc(conversations))

    companion object {
        const val MAX_CONVERSATIONS = 50
    }
}
