package com.llv.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.llv.app.chat.ChatIssue
import com.llv.app.chat.ChatLevel
import com.llv.app.chat.ChatScenario
import com.llv.app.chat.ChatTurn
import com.llv.app.chat.Conversation
import com.llv.app.chat.Grade
import com.llv.app.data.Lang
import com.llv.app.llm.LlmPurpose
import com.llv.app.platform.SpeechError
import com.llv.app.platform.rememberSpeechInput
import com.llv.app.ui.AppState
import com.llv.app.ui.ChatText
import com.llv.app.ui.LlmText
import com.llv.app.ui.SoundOnGreen
import com.llv.app.ui.UiText
import com.llv.app.ui.icons.Delete
import com.llv.app.ui.icons.Icons
import com.llv.app.ui.icons.Subtitles
import com.llv.app.ui.icons.VolumeOff
import com.llv.app.ui.icons.VolumeUp
import kotlinx.coroutines.launch

/** 選語言、程度、情境開始對話；下方是最近的對話，可以接著練。 */
@Composable
fun ChatSetupScreen(state: AppState, onBack: () -> Unit, onSettings: () -> Unit, onOpen: (Long) -> Unit) {
    val explain = state.targetLang
    // 練習的語言不能和說明用的語言相同
    var lang by rememberSaveable { mutableStateOf(state.promptLang) }
    var level by rememberSaveable { mutableStateOf(ChatLevel.BEGINNER) }
    var scenario by rememberSaveable { mutableStateOf(ChatScenario.RESTAURANT) }
    var deleting by remember { mutableStateOf<Conversation?>(null) }
    val ready = LlmPurpose.entries.all { state.llm.config.modelFor(it) != null }

    Scaffold(topBar = { PhonicsTopBar(UiText.t(ChatText.TITLE), onBack) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    UiText.t(ChatText.PRIVACY),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Label(ChatText.LANGUAGE)
                ChipRow {
                    Lang.entries.filter { it != explain }.forEach { l ->
                        TagChip(UiText.langLabel(l), selected = l == lang) { lang = l }
                    }
                }
                Label(ChatText.LEVEL)
                ChipRow {
                    ChatLevel.entries.forEach { l ->
                        TagChip(l.names.getValue(UiText.current), selected = l == level) { level = l }
                    }
                }
                Label(ChatText.SCENARIO)
                ChipRow {
                    ChatScenario.entries.forEach { s ->
                        TagChip("${s.icon} ${s.names.getValue(UiText.current)}", selected = s == scenario) { scenario = s }
                    }
                }
                if (ready) {
                    Button(
                        onClick = { onOpen(state.chat.start(lang, explain, scenario, level)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(UiText.t(ChatText.START)) }
                } else {
                    Text(UiText.t(ChatText.NEED_MODEL), color = MaterialTheme.colorScheme.error)
                    Button(onClick = onSettings, modifier = Modifier.fillMaxWidth()) { Text(UiText.t(ChatText.OPEN_SETTINGS)) }
                }
                if (state.chat.conversations.isNotEmpty()) Label(ChatText.HISTORY)
                state.chat.conversations.forEach { c ->
                    Card(Modifier.fillMaxWidth().clickable { onOpen(c.id) }) {
                        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text("${c.scenario.icon} ${c.scenario.names.getValue(UiText.current)}")
                                Text(
                                    listOfNotNull(
                                        UiText.langLabel(c.lang),
                                        c.level.names.getValue(UiText.current),
                                        c.averageScore?.let { UiText.t(ChatText.AVERAGE, it) }
                                    ).joinToString("・"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { deleting = c }) {
                                Icon(Icons.Default.Delete, contentDescription = UiText.t(UiText.DELETE))
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { c ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { Text(UiText.t(ChatText.DELETE_CHAT_MSG)) },
            confirmButton = {
                TextButton(onClick = { state.chat.delete(c.id); deleting = null }) { Text(UiText.t(UiText.DELETE)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(UiText.t(UiText.CANCEL)) } }
        )
    }
}

@Composable
private fun Label(s: Map<Lang, String>) =
    Text(UiText.t(s), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

/** 對話畫面：AI 的句子（可朗讀、關字幕、翻譯、收藏）、使用者的句子與評分、輸入列。 */
@Composable
fun ChatScreen(state: AppState, id: Long, onBack: () -> Unit) {
    val chat = state.chat
    val c = chat.conversation(id)
    if (c == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val streaming = chat.streamingLine(id)
    val issue = chat.lineIssue(id)
    DisposableEffect(Unit) { onDispose { state.speaker.stop() } }

    // 朗讀新的 AI 句子；開啟舊對話或旋轉螢幕時不重唸
    var spokenTurns by rememberSaveable { mutableStateOf(c.turns.size) }
    LaunchedEffect(c.turns.size) {
        val last = c.turns.lastOrNull()
        if (c.turns.size > spokenTurns && last?.fromUser == false && state.chatSpeak) state.speaker.speak(c.lang, last.text)
        spokenTurns = c.turns.size
    }

    val list = rememberLazyListState()
    // 開啟舊對話時捲到最後；之後有新進度（下一句、評分、錯誤）時，讓自己剛說的那句在最上面，
    // 下方依序是評分與 AI 的下一句
    val progress = Triple(c.turns.size, c.turns.count { it.grade != null }, issue != null)
    val opened = remember { progress }
    LaunchedEffect(progress) {
        // 第 0 項是缺少語音的提示
        if (progress == opened) list.scrollToItem(c.turns.size)
        else list.animateScrollToItem(c.turns.indexOfLast { it.fromUser } + 1)
    }

    Scaffold(
        topBar = {
            PhonicsTopBar(c.scenario.names.getValue(UiText.current), onBack) {
                IconButton(onClick = {
                    state.chatSpeak = !state.chatSpeak
                    if (!state.chatSpeak) state.speaker.stop()
                }) {
                    Icon(
                        if (state.chatSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = UiText.t(ChatText.SPEAK_LINES), tint = onOff(state.chatSpeak)
                    )
                }
                IconButton(onClick = { state.chatSubtitle = !state.chatSubtitle }) {
                    Icon(
                        Icons.Default.Subtitles,
                        contentDescription = UiText.t(ChatText.SUBTITLE), tint = onOff(state.chatSubtitle)
                    )
                }
            }
        },
        bottomBar = { InputBar(state, c, enabled = streaming == null && c.turns.lastOrNull()?.fromUser == false) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 16.dp),
                state = list,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { MissingVoice(state, c.lang) }
                itemsIndexed(c.turns) { i, turn ->
                    if (turn.fromUser) UserTurn(state, c, i, turn) else AiTurn(state, c, i, turn)
                }
                if (streaming != null) item {
                    // 關字幕時不逐字顯示，避免先看到內容
                    Bubble(false) { Text(streaming.takeIf { it.isNotEmpty() && state.chatSubtitle } ?: UiText.t(ChatText.WAITING)) }
                }
                if (streaming == null && (issue != null || c.turns.lastOrNull()?.fromUser != false)) item {
                    // 沒有 issue 但還沒輪到使用者：等待途中 App 被關閉，讓使用者繼續
                    Column {
                        issue?.let { IssueText(it) }
                        TextButton(onClick = { chat.requestLine(id) }) { Text(UiText.t(ChatText.RETRY)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun onOff(on: Boolean) = if (on) SoundOnGreen else MaterialTheme.colorScheme.error

@Composable
private fun IssueText(issue: ChatIssue) = Text(
    when (issue) {
        ChatIssue.NoModel -> UiText.t(ChatText.NEED_MODEL)
        ChatIssue.BadGradeFormat -> UiText.t(ChatText.BAD_GRADE)
        // 伺服器的原始訊息只在設定頁測試時顯示
        is ChatIssue.Llm -> UiText.t(LlmText.error(issue.kind))
    },
    color = MaterialTheme.colorScheme.error,
    style = MaterialTheme.typography.bodyMedium
)

@Composable
private fun Bubble(mine: Boolean, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 480.dp)
        ) {
            Box((if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(12.dp)) { content() }
        }
    }
}

@Composable
private fun AiTurn(state: AppState, c: Conversation, index: Int, turn: ChatTurn) {
    var revealed by rememberSaveable(c.id, index) { mutableStateOf(false) }
    var showTranslation by rememberSaveable(c.id, index) { mutableStateOf(false) }
    val visible = state.chatSubtitle || revealed
    Column {
        Bubble(false, onClick = if (visible) null else ({ revealed = true })) {
            Column {
                Text(if (visible) turn.text else UiText.t(ChatText.TAP_TO_SHOW), style = MaterialTheme.typography.bodyLarge)
                if (visible && showTranslation) turn.translation?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayButton(state, c.lang, turn.text)
            if (visible) {
                val busy = state.chat.isBusy(c.id, index)
                TextButton(
                    onClick = {
                        if (showTranslation) showTranslation = false
                        else state.chat.translate(c.id, index) { showTranslation = true }
                    },
                    enabled = !busy
                ) { Text(UiText.t(if (busy) ChatText.WAITING else ChatText.TRANSLATE)) }
                // 收藏需要翻譯：還沒翻譯過時先取得
                SaveButton(state, c.lang, turn.text, enabled = !busy) {
                    state.chat.translate(c.id, index) { state.savePhrase(c.lang, turn.text, "", c.explain, it) }
                }
            }
        }
        state.chat.turnIssue(c.id, index)?.let { IssueText(it) }
    }
}

@Composable
private fun UserTurn(state: AppState, c: Conversation, index: Int, turn: ChatTurn) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Bubble(true) { Text(turn.text, style = MaterialTheme.typography.bodyLarge) }
        val issue = state.chat.turnIssue(c.id, index)
        when {
            turn.grade != null -> GradeCard(state, c, turn.grade)
            state.chat.isBusy(c.id, index) -> Text(
                UiText.t(ChatText.GRADING), Modifier.fillMaxWidth(), textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall
            )
            // 沒有 issue：評分途中 App 被關閉
            else -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                issue?.let { IssueText(it) }
                TextButton(onClick = { state.chat.grade(c.id, index) }) { Text(UiText.t(ChatText.RETRY)) }
            }
        }
    }
}

@Composable
private fun GradeCard(state: AppState, c: Conversation, g: Grade) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(UiText.t(ChatText.SCORE, g.score), style = MaterialTheme.typography.titleLarge)
            Text(
                UiText.t(ChatText.SCORE_PARTS, g.content, g.grammar, g.naturalness),
                style = MaterialTheme.typography.bodySmall
            )
            if (g.mistakes.isEmpty()) Text("✓ " + UiText.t(ChatText.NO_MISTAKES), color = SoundOnGreen)
            g.mistakes.forEach { Text("• $it") }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(UiText.t(ChatText.BETTER), style = MaterialTheme.typography.titleSmall)
            g.suggestions.forEach { s ->
                Text(
                    UiText.t(ChatText.style(s.style)),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary
                )
                Text(s.text, style = MaterialTheme.typography.bodyLarge)
                Text(s.translation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayButton(state, c.lang, s.text)
                    SaveButton(state, c.lang, s.text) { state.savePhrase(c.lang, s.text, s.reading, c.explain, s.translation) }
                }
            }
        }
    }
}

@Composable
private fun PlayButton(state: AppState, lang: Lang, text: String) {
    IconButton(onClick = { state.speaker.speak(lang, text) }) {
        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = UiText.t(ChatText.PLAY))
    }
}

@Composable
private fun SaveButton(state: AppState, lang: Lang, text: String, enabled: Boolean = true, onSave: () -> Unit) {
    val saved = state.isPhraseSaved(lang, text)
    TextButton(onClick = onSave, enabled = enabled && !saved) {
        Text(UiText.t(if (saved) ChatText.SAVED else ChatText.SAVE_PHRASE))
    }
}

/** 打字，或按住說話；辨識結果會放進輸入框，送出前可以修改。 */
@Composable
private fun InputBar(state: AppState, c: Conversation, enabled: Boolean) {
    var text by rememberSaveable(c.id) { mutableStateOf("") }
    var error by remember { mutableStateOf<SpeechError?>(null) }
    val speech = rememberSpeechInput()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val canTalk by rememberUpdatedState(enabled)

    Surface(tonalElevation = 3.dp) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            error?.let {
                Text(UiText.t(ChatText.speech(it)), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = if (speech.listening) (text + speech.partial) else text,
                    onValueChange = { text = it },
                    readOnly = speech.listening,
                    placeholder = { Text(UiText.t(ChatText.INPUT_HINT)) },
                    maxLines = 4,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        state.speaker.stop()
                        if (state.chat.send(c.id, text)) {
                            focus.clearFocus() // 收起鍵盤，才看得到評分與下一句
                            text = ""
                            error = null
                        }
                    },
                    enabled = enabled && !speech.listening && text.isNotBlank()
                ) { Text(UiText.t(ChatText.SEND)) }
            }
            val colors = MaterialTheme.colorScheme
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = if (speech.listening) colors.errorContainer else colors.surface,
                contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth().pointerInput(c.id) {
                    // 不用 detectTapGestures：開始聽時鍵盤會收起、按鈕跟著移動，手指超出範圍會被當成取消
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        if (!canTalk) return@awaitEachGesture
                        error = null
                        if (!speech.hasPermission()) {
                            // 權限視窗會中斷按壓：允許後請使用者再按一次
                            scope.launch { if (!speech.requestPermission()) error = SpeechError.NO_PERMISSION }
                            return@awaitEachGesture
                        }
                        state.speaker.stop() // 避免把朗讀的聲音錄進去
                        focus.clearFocus()
                        speech.start(
                            c.lang,
                            // 接在已輸入的文字後面，可以分幾次說
                            onText = { heard -> text = if (text.isBlank()) heard else text.trimEnd() + (if (c.lang == Lang.EN) " " else "") + heard },
                            onError = { error = it }
                        )
                        try {
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            speech.stop()
                        }
                    }
                }
            ) {
                Text(
                    UiText.t(if (speech.listening) ChatText.LISTENING else ChatText.HOLD_TO_TALK),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}
