package com.llv.app.chat

import com.llv.app.data.Lang
import com.llv.app.llm.ChatMessage
import com.llv.app.llm.LlmErrorKind
import com.llv.app.llm.LlmException
import com.llv.app.llm.LlmPurpose
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ChatTest {
    private val good = """{"content":90,"grammar":80,"naturalness":71,"mistakes":["少了を"],"suggestions":[
        {"style":"plain","text":"水をください","reading":"みずをください","translation":"請給我水"},
        {"style":"natural","text":"お水お願いします","reading":"","translation":"麻煩給我水"},
        {"style":"formal","text":"お水をいただけますか","translation":"可以給我水嗎"}]}"""

    // ---------- 評分格式 ----------

    @Test
    fun parseGrade_acceptsWrappedJson() {
        for (raw in listOf(good, "```json\n$good\n```", "<think>{\"content\":1}</think>\n好的：$good\n以上")) {
            val g = assertNotNull(ChatPrompts.parseGrade(raw), raw)
            assertEquals(80, g.score)
            assertEquals(listOf("少了を"), g.mistakes)
            assertEquals(PhraseStyle.entries, g.suggestions.map { it.style })
            assertEquals("みずをください", g.suggestions[0].reading)
        }
    }

    @Test
    fun parseGrade_rejectsInsteadOfGuessing() {
        for (bad in listOf(
            "", "很棒！90 分", "{", good.dropLast(30),
            good.replace("\"content\":90,", ""), good.replace("90", "900"), good.replace("90", "\"很好\""),
            good.replace("mistakes", "errors"), good.replace("suggestions", "tips"),
            """{"content":90,"grammar":80,"naturalness":70,"mistakes":[],"suggestions":[{"style":"plain","text":"","translation":"x"}]}"""
        )) assertNull(ChatPrompts.parseGrade(bad), bad)
    }

    @Test
    fun stripThinking() {
        assertEquals("嗨", ChatPrompts.stripThinking("<think>想\n想</think>\n嗨"))
        assertEquals("", ChatPrompts.stripThinking("<think>還在想"))
        assertEquals("嗨", ChatPrompts.stripThinking("嗨"))
    }

    // ---------- 提示詞 ----------

    @Test
    fun prompts_carryLanguagesAndRoles() {
        val c = Conversation(1, Lang.JA, Lang.ZH, ChatScenario.HOTEL, ChatLevel.BEGINNER,
            listOf(ChatTurn(false, "いらっしゃいませ"), ChatTurn(true, "水ください")))
        val line = ChatPrompts.nextLine(c)
        assertEquals(listOf("system", "user", "assistant", "user"), line.map { it.role })
        assertTrue("Japanese" in line[0].content && "hotel" in line[0].content)
        val grade = ChatPrompts.grade(c, 1)
        assertTrue("Taiwan" in grade[0].content)
        assertTrue("Partner: いらっしゃいませ" in grade[1].content && grade[1].content.endsWith("水ください"))
        assertFalse("Learner: 水ください" in grade[1].content, "要評的那句不放進上下文")
        val long = c.copy(turns = List(100) { ChatTurn(it % 2 == 1, "t$it") })
        assertEquals(42, ChatPrompts.nextLine(long).size)
    }

    // ---------- 流程 ----------

    private var saved = ChatDoc()
    private val asked = mutableListOf<Pair<LlmPurpose, List<ChatMessage>>>()
    private fun TestScope.trainer(answer: (LlmPurpose) -> Flow<String>?) =
        ChatTrainer(this, { p, m -> asked += p to m; answer(p) }, { saved = it })

    private fun ChatTrainer.begin() = start(Lang.JA, Lang.ZH, ChatScenario.RESTAURANT, ChatLevel.BEGINNER)

    @Test
    fun conversation_flow() = runTest {
        val t = trainer { if (it == LlmPurpose.CHAT) flowOf("いらっ", "しゃいませ") else flowOf(good) }
        val id = t.begin()
        assertEquals("", t.streamingLine(id))
        assertFalse(t.send(id, "太早"), "AI 還在說話")
        runCurrent()
        assertNull(t.streamingLine(id))
        assertEquals("いらっしゃいませ", t.conversation(id)!!.turns.single().text)
        t.requestLine(id)
        assertEquals(1, asked.size, "輪到使用者時不重複要求")

        assertFalse(t.send(id, "  "))
        assertTrue(t.send(id, " 水ください "))
        assertTrue(t.isBusy(id, 1))
        runCurrent()
        val turns = t.conversation(id)!!.turns
        assertEquals(listOf(false, true, false), turns.map { it.fromUser })
        assertEquals("水ください", turns[1].text)
        assertEquals(80, turns[1].grade!!.score)
        assertEquals(80, t.conversation(id)!!.averageScore)
        assertEquals(t.conversations, saved.conversations)
        assertEquals(saved, Json.decodeFromString(ChatDoc.serializer(), Json.encodeToString(ChatDoc.serializer(), saved)))
    }

    @Test
    fun failures_areShown_andRetryable() = runTest {
        var mode = 0
        val t = trainer { p ->
            when {
                mode == 0 -> null
                mode == 1 -> flow { emit("部分"); throw LlmException(LlmErrorKind.TIMEOUT) }
                p == LlmPurpose.CHAT -> flowOf("はい")
                mode == 2 -> flowOf("不是 JSON")
                else -> flowOf(good)
            }
        }
        val id = t.begin(); runCurrent()
        assertEquals(ChatIssue.NoModel, t.lineIssue(id))
        mode = 1; t.requestLine(id); runCurrent()
        assertEquals(ChatIssue.Llm(LlmErrorKind.TIMEOUT, ""), t.lineIssue(id))
        assertTrue(t.conversation(id)!!.turns.isEmpty(), "中斷的句子不可留下")
        mode = 2; t.requestLine(id); runCurrent()
        assertNull(t.lineIssue(id))
        t.send(id, "水"); runCurrent()
        assertEquals(ChatIssue.BadGradeFormat, t.turnIssue(id, 1))
        assertEquals(3, t.conversation(id)!!.turns.size, "評分失敗不影響對話")
        mode = 3; t.grade(id, 1); runCurrent()
        assertNull(t.turnIssue(id, 1))
        assertNotNull(t.conversation(id)!!.turns[1].grade)
    }

    @Test
    fun translate_isCached() = runTest {
        val t = trainer { flowOf("歡迎光臨") }
        val id = t.begin(); runCurrent()
        val got = mutableListOf<String>()
        t.translate(id, 0) { got += it }; runCurrent()
        t.translate(id, 0) { got += it }
        assertEquals(listOf("歡迎光臨", "歡迎光臨"), got)
        assertEquals(2, asked.size)
    }

    @Test
    fun deletedWhileWaiting_doesNotComeBack() = runTest {
        val gate = CompletableDeferred<Unit>()
        val t = trainer { flow { gate.await(); emit("はい") } }
        val id = t.begin(); runCurrent()
        t.delete(id); gate.complete(Unit); runCurrent()
        assertTrue(t.conversations.isEmpty() && saved.conversations.isEmpty())
    }
}
