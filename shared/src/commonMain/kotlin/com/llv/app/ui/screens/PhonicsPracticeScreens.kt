package com.llv.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.llv.app.data.PhonicsGroup
import com.llv.app.data.PhonicsMode
import com.llv.app.data.PhonicsQuestion
import com.llv.app.data.PhonicsQuiz
import com.llv.app.data.PhonicsSession
import com.llv.app.ui.AppState
import com.llv.app.ui.PhonicsText
import com.llv.app.ui.SoundOnGreen
import com.llv.app.ui.UiText
import com.llv.app.ui.icons.Icons
import com.llv.app.ui.icons.Subtitles
import com.llv.app.ui.icons.VolumeUp

/** 練習設定：方式、寫法、範圍、只練弱點、題數。 */
@Composable
fun PhonicsSetupScreen(state: AppState, onBack: () -> Unit, onStart: () -> Unit) {
    val lang = state.phonicsLang
    var mode by rememberSaveable { mutableStateOf(PhonicsMode.READING) }
    var weakOnly by rememberSaveable { mutableStateOf(false) }
    var count by rememberSaveable { mutableStateOf(10) }
    var ranges by remember(lang) { mutableStateOf(state.phonicsRanges(lang)) }
    val alt = state.phonicsAlt && hasTwoScripts(lang)

    fun toggle(keys: Set<String>) {
        ranges = if (ranges.containsAll(keys)) ranges - keys else ranges + keys
        state.savePhonicsRanges(lang, ranges)
    }

    val inRange = PhonicsQuiz.itemsIn(lang, ranges)
    val weak = PhonicsQuiz.weakItems(inRange, mode, alt, state.phonicsStats)
    val pool = if (weakOnly) weak else inRange
    val questionCount = if (count > 0) minOf(count, pool.size) else pool.size

    Scaffold(
        topBar = { PhonicsTopBar("${UiText.t(PhonicsText.PRACTICE)}：${UiText.langLabel(lang)}", onBack) },
        bottomBar = {
            Button(
                onClick = {
                    state.updatePhonicsSession(PhonicsQuiz.start(lang, mode, alt, pool, count, state.phonicsStats))
                    onStart()
                },
                enabled = pool.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)
            ) { Text(UiText.t(PhonicsText.START, questionCount)) }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Section(UiText.t(PhonicsText.MODE)) {
                ChipRow {
                    PhonicsMode.of(lang).forEach { m ->
                        TagChip(UiText.t(PhonicsText.mode(m, lang)), selected = m == mode) { mode = m }
                    }
                }
                if (mode == PhonicsMode.LISTENING) MissingVoice(state, lang)
            }
            // 互換練習兩個方向都會出，不需要選寫法
            if (hasTwoScripts(lang) && mode != PhonicsMode.SWAP) {
                Section(UiText.t(PhonicsText.SCRIPT)) { ScriptChips(state, lang) }
            }
            Section(UiText.t(PhonicsText.RANGE)) {
                PhonicsGroup.entries.filter { it.lang == lang }.forEach { group ->
                    val keys = PhonicsQuiz.rangesOf(group)
                    ChipRow {
                        TagChip(group.names.getValue(UiText.current), selected = ranges.containsAll(keys)) { toggle(keys) }
                        // 日文可以只選某幾行（只有一行的不必再列）
                        if (keys.size > 1) keys.forEach { k ->
                            TagChip(k.substringAfter('/'), selected = k in ranges) { toggle(setOf(k)) }
                        }
                    }
                }
            }
            Section(UiText.t(PhonicsText.COUNT)) {
                ChipRow {
                    listOf(10, 20, -1).forEach { n ->
                        TagChip(if (n > 0) "$n" else UiText.t(PhonicsText.ALL), selected = n == count) { count = n }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().clickable { weakOnly = !weakOnly }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(UiText.t(PhonicsText.WEAK_ONLY, weak.size), Modifier.weight(1f))
                    Switch(checked = weakOnly, onCheckedChange = { weakOnly = it })
                }
                Text(
                    UiText.t(PhonicsText.WEAK_HINT),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

/** 四選一練習；答完顯示正解、例詞，最後是結算。 */
@Composable
fun PhonicsQuizScreen(state: AppState, onBack: () -> Unit) {
    val session = state.phonicsSession
    if (session == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    DisposableEffect(Unit) { onDispose { state.speaker.stop() } }

    Scaffold(
        topBar = {
            PhonicsTopBar(UiText.t(PhonicsText.mode(session.mode, session.lang)), onBack) {
                if (session.mode == PhonicsMode.LISTENING && !session.finished) {
                    IconButton(onClick = { state.phonicsSubtitle = !state.phonicsSubtitle }) {
                        Icon(
                            Icons.Default.Subtitles,
                            contentDescription = UiText.t(PhonicsText.SUBTITLE),
                            tint = if (state.phonicsSubtitle) SoundOnGreen else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                // 平板上不要拉得太寬
                Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val q = session.current
                if (q == null) Results(state, session, onBack) else Question(state, session, q)
            }
        }
    }
}

@Composable
private fun Question(state: AppState, session: PhonicsSession, q: PhonicsQuestion) {
    val item = PhonicsQuiz.byId.getValue(q.itemId)
    val listening = session.mode == PhonicsMode.LISTENING
    val answered = session.picked != null

    // 聽音題自動播放一次（旋轉螢幕重建時不重播）；換一輪練習時重新計算
    var playedFor by rememberSaveable { mutableStateOf("") }
    val questionKey = "${session.questions.hashCode()}/${session.index}"
    LaunchedEffect(questionKey) {
        if (listening && playedFor != questionKey) state.speakPhonics(item)
        playedFor = questionKey
    }

    LinearProgressIndicator(
        progress = { session.results.size.toFloat() / session.questions.size },
        modifier = Modifier.fillMaxWidth()
    )
    Text("${session.index + 1} / ${session.questions.size}", style = MaterialTheme.typography.bodyMedium)
    Text(
        UiText.t(
            when (session.mode) {
                PhonicsMode.READING -> PhonicsText.ASK_READING
                PhonicsMode.LISTENING -> PhonicsText.ASK_LISTENING
                PhonicsMode.SWAP -> PhonicsText.ASK_SWAP
            }
        ),
        style = MaterialTheme.typography.titleMedium
    )

    // 題目：聽音題是喇叭（字幕可關），其他是符號
    if (listening) {
        Surface(
            onClick = { state.speakPhonics(item) },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = UiText.t(PhonicsText.REPLAY),
                modifier = Modifier.padding(24.dp).size(64.dp)
            )
        }
        Text(
            // 關閉字幕時保留高度，避免版面跳動
            if (state.phonicsSubtitle || answered) "[${item.reading}]" else " ",
            style = MaterialTheme.typography.headlineSmall
        )
        MissingVoice(state, session.lang)
    } else {
        Text(item.text(q.alt), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
    }

    q.options.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { id ->
                OptionButton(
                    text = PhonicsQuiz.optionText(PhonicsQuiz.byId.getValue(id), session.mode, q.alt),
                    correct = if (answered) id == q.itemId else null,
                    picked = id == session.picked,
                    modifier = Modifier.weight(1f)
                ) {
                    state.answerPhonics(id)
                    // 作答後唸出正解；聽音題已經聽過，其餘遵守靜音設定
                    if (!listening && state.soundEnabled) state.speakPhonics(item)
                }
            }
        }
    }

    if (answered) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    UiText.t(if (session.picked == q.itemId) UiText.ANSWER_CORRECT else UiText.ANSWER_WRONG),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    listOf(item.symbol, item.alt, "[${item.reading}]").filter { it.isNotEmpty() }.joinToString("  "),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            IconButton(onClick = { state.speakPhonics(item) }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = UiText.t(PhonicsText.REPLAY))
            }
        }
        PhonicsExampleLine(state, item)
        Button(
            onClick = { state.phonicsSession?.let { state.updatePhonicsSession(it.next()) } },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(UiText.t(if (session.index == session.questions.lastIndex) PhonicsText.SEE_RESULT else PhonicsText.NEXT))
        }
    }
}

/** [correct]：null＝未作答；作答後正解標綠色 ✓、選錯的標紅色 ✗。 */
@Composable
private fun OptionButton(text: String, correct: Boolean?, picked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val wrongPick = correct == false && picked
    Surface(
        onClick = onClick,
        enabled = correct == null,
        modifier = modifier.heightIn(min = 72.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (correct == true) AnswerCorrectBg else if (wrongPick) AnswerWrongBg else colors.surface,
        contentColor = if (correct == true) AnswerCorrectFg else if (wrongPick) AnswerWrongFg else colors.onSurface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
            Text(
                (if (correct == true) "✓ " else if (wrongPick) "✗ " else "") + text,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun Results(state: AppState, session: PhonicsSession, onBack: () -> Unit) {
    val wrong = session.wrongQuestions
    fun again(questions: List<PhonicsQuestion>) = state.updatePhonicsSession(PhonicsQuiz.again(session, questions))

    Text(UiText.t(UiText.FINISHED), style = MaterialTheme.typography.headlineMedium)
    Text(
        UiText.t(UiText.SCORE, session.correctCount, session.questions.size),
        style = MaterialTheme.typography.titleLarge
    )
    if (wrong.isNotEmpty()) {
        Text(UiText.t(PhonicsText.WRONG_LIST), Modifier.fillMaxWidth())
        Box(Modifier.fillMaxWidth()) {
            ChipRow {
                wrong.forEach { q ->
                    val item = PhonicsQuiz.byId.getValue(q.itemId)
                    TagChip("${item.text(q.alt)}  ${item.reading}", selected = false) { state.speakPhonics(item) }
                }
            }
        }
        Button(onClick = { again(wrong) }, modifier = Modifier.fillMaxWidth()) {
            Text(UiText.t(PhonicsText.RETRY_WRONG))
        }
    }
    OutlinedButton(onClick = { again(session.questions) }, modifier = Modifier.fillMaxWidth()) {
        Text(UiText.t(PhonicsText.RETRY_ALL))
    }
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
        Text(UiText.t(PhonicsText.CHANGE_RANGE))
    }
}
