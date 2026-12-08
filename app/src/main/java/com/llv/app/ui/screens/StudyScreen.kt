package com.llv.app.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.data.Script
import com.llv.app.data.Word
import com.llv.app.ui.AppState
import com.llv.app.ui.SoundOnGreen
import com.llv.app.ui.UiText
import com.llv.app.ui.icon
import com.llv.app.ui.iconColor
import java.util.Locale

/** 答對按鈕：淡綠底色＋深綠字。 */
private val AnswerCorrectBg = Color(0xFFC8E6C9)
private val AnswerCorrectFg = Color(0xFF1B5E20)

/** 答錯按鈕：粉紅底色＋深紅字。 */
private val AnswerWrongBg = Color(0xFFFFCDD2)
private val AnswerWrongFg = Color(0xFFB71C1C)

private class SessionResult(val word: Word, val correct: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(
    state: AppState,
    promptLang: Lang,
    targetLang: Lang,
    onBack: () -> Unit,
    onReselect: () -> Unit
) {
    // 牌堆：設定頁篩選後的題庫隨機取 N 個（含題組∩語言完整∩常錯字）
    var deck by remember(promptLang, targetLang, state.studyTags) {
        mutableStateOf(state.pickDeck(promptLang, targetLang))
    }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(listOf<SessionResult>()) }
    // 本輪已作答的卡片索引（跳題不計入；全部作答完才結束＝Q1=A）
    var answeredIndices by remember { mutableStateOf(setOf<Int>()) }
    val finished = deck.isNotEmpty() && answeredIndices.size >= deck.size

    // 導航：同步設定 revealed＝新卡是否已作答（已作答直接顯示答案面、唯讀）
    fun goTo(newIndex: Int) {
        revealed = newIndex in answeredIndices
        index = newIndex
    }

    // 從 from 往後（環繞）找第一張未作答的卡
    fun nextUnanswered(from: Int, answered: Set<Int>): Int? {
        val n = deck.size
        for (i in 0 until n) {
            val idx = (from + i) % n
            if (idx !in answered) return idx
        }
        return null
    }

    // 作答：記錄統計→標記已答→自動跳下一張未作答（全部answered則結束）
    fun answerCurrent(correct: Boolean) {
        if (index in answeredIndices) return
        val w = deck[index]
        state.recordAnswer(w.id, correct)
        results = results + SessionResult(w, correct)
        val newAnswered = answeredIndices + index
        answeredIndices = newAnswered
        if (newAnswered.size >= deck.size) {
            revealed = false // 全部作答完→結束畫面
            return
        }
        nextUnanswered(index + 1, newAnswered)?.let { goTo(it) }
    }

    // 答案面語言切換：僅當下單字有效（換下一字即重設），不影響 App 語系
    var answerLangOverride by remember { mutableStateOf<Lang?>(null) }
    val answerLang = answerLangOverride ?: targetLang
    // 清除測驗紀錄確認對話框
    var showClearDialog by remember { mutableStateOf(false) }

    // 語音合成（TTS）：每次發音前先切換該語言的 locale
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var pendingSpeak by remember { mutableStateOf<Pair<Lang, String>?>(null) }
    DisposableEffect(promptLang) {
        var t: TextToSpeech? = null
        t = TextToSpeech(context) { status ->
            val inst = t
            if (inst != null && status == TextToSpeech.SUCCESS) {
                val result = inst.setLanguage(promptLang.ttsLocale)
                // 裝置缺少該語言語音時 fallback 到英文
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    inst.setLanguage(Locale.US)
                }
                tts = inst
            }
        }
        onDispose { t.shutdown() }
    }

    fun speak(lang: Lang, text: String, queueMode: Int = TextToSpeech.QUEUE_FLUSH) {
        if (!state.soundEnabled) return
        val t = tts
        if (t != null) {
            t.setLanguage(lang.ttsLocale)
            t.speak(text, queueMode, null, "llv")
        } else {
            // TTS 還在初始化，先記下來，初始化完成后再讀
            pendingSpeak = lang to text
        }
    }

    LaunchedEffect(tts) {
        val t = tts
        val p = pendingSpeak
        if (t != null && p != null) {
            t.setLanguage(p.first.ttsLocale)
            t.speak(p.second, TextToSpeech.QUEUE_FLUSH, null, "llv")
            pendingSpeak = null
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        UiText.t(
                            UiText.STUDY_TITLE,
                            UiText.langLabel(promptLang),
                            UiText.langLabel(targetLang)
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = UiText.t(UiText.BACK)
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (deck.isEmpty()) {
                val emptyMsg = when {
                    state.words.isEmpty() -> UiText.NO_WORDS
                    state.studyTags.isNotEmpty() &&
                        state.words.none { w -> w.tags.any { it in state.studyTags } } -> UiText.NO_TAG_WORDS
                    else -> UiText.NO_COMPLETE_WORDS
                }
                Text(UiText.t(emptyMsg))
                return@Column
            }

            if (finished) {
                val correctCount = results.count { it.correct }
                val wrongWords = results.filter { !it.correct }.map { it.word }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(16.dp))
                    Text(UiText.t(UiText.FINISHED), style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        UiText.t(UiText.SCORE, correctCount, results.size),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(24.dp))

                    // 按鈕固定不隨列表滑動
                    if (wrongWords.isNotEmpty()) {
                        Button(
                            onClick = {
                                deck = wrongWords.shuffled()
                                answeredIndices = emptySet()
                                results = emptyList()
                                goTo(0)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(UiText.t(UiText.PRACTICE_WRONG))
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            deck = state.pickDeck(promptLang, targetLang)
                            answeredIndices = emptySet()
                            results = emptyList()
                            goTo(0)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(UiText.t(UiText.RESTART_ALL))
                    }
                    Spacer(Modifier.height(4.dp))
                    // 重新篩選測驗單字：跳回「背單字」設定頁（與全部再次測驗同樣式）
                    OutlinedButton(
                        onClick = onReselect,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(UiText.t(UiText.RESELECT_FILTER))
                    }
                    Spacer(Modifier.height(16.dp))

                    // 需要加強的單字：獨立列表，只有這區塊可滑動
                    if (wrongWords.isNotEmpty()) {
                        Text(
                            UiText.t(UiText.NEED_REVIEW),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            wrongWords.forEach { w ->
                                Text(
                                    "${w.display(promptLang)} → ${w.display(targetLang)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                return@Column
            }

            val word = deck[index]

            // 題組名稱（有選題組時顯示在進度條上方）
            if (state.studyTags.isNotEmpty()) {
                Text(
                    deckTitle(state),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                )
            }

            // 新題目出現：重設答案語言切換＋自動讀一次題目
            LaunchedEffect(index, deck) {
                answerLangOverride = null
                if (state.soundEnabled) speak(promptLang, word.speechText(promptLang))
            }

            // 點「看答案」顯示答案時：答案先讀（答案語言）、題目後讀（題目語言）
            LaunchedEffect(revealed) {
                if (revealed && state.soundEnabled) {
                    speak(answerLang, word.speechText(answerLang))
                    speak(promptLang, word.speechText(promptLang), TextToSpeech.QUEUE_ADD)
                }
            }

            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / deck.size },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            // 用 Box 重疊佈局：圖示貼左、計數真置中、進度貼右
            Box(modifier = Modifier.fillMaxWidth()) {
                // 左側：顯示/隱藏發音＋聲音開關＋圖示模式切換（間距縮小）
                Row(modifier = Modifier.align(Alignment.CenterStart)) {
                    IconButton(
                        onClick = { state.showReading = !state.showReading },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            if (state.showReading) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = UiText.t(UiText.SHOW_READING),
                            tint = if (state.showReading) SoundOnGreen else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { state.soundEnabled = !state.soundEnabled },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            if (state.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = UiText.t(UiText.SOUND_READ),
                            tint = if (state.soundEnabled) SoundOnGreen else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    // 🌐 圖示模式切換（與首頁同一設定；系統為簡中時強制簡稱、隱藏按鈕）
                    if (!state.forceCodeMode) {
                        IconButton(
                            onClick = { state.showFlags = !state.showFlags },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Language,
                                contentDescription = UiText.t(UiText.TOGGLE_ICON_MODE),
                                tint = if (state.showFlags) SoundOnGreen else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                // 正中間：答對（綠）/答錯（紅）數量
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "😄 ${results.count { it.correct }}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SoundOnGreen
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        "😓 ${results.count { !it.correct }}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                // 右側：進度
                Text(
                    "${index + 1} / ${deck.size}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
            Spacer(Modifier.height(16.dp))

            key(word.id) {
                FlashCard(
                    word = word,
                    promptLang = promptLang,
                    answerLang = answerLang,
                    revealed = revealed,
                    soundOn = state.soundEnabled,
                    showReading = state.showReading,
                    showFlags = state.effectiveShowFlags,
                    tagNames = state.tagNamesOf(word),
                    stats = state.statsOf(word.id),
                    onNavigateNext = {
                        if (index < deck.size - 1) {
                            goTo(index + 1)
                        } else {
                            // 最後一題：左滑→回滾至前方最近一張未作答的題
                            (index - 1 downTo 0).firstOrNull { it !in answeredIndices }
                                ?.let { goTo(it) }
                        }
                    },
                    onNavigatePrev = {
                        if (index > 0) goTo(index - 1)
                    },
                    onRevealChange = { revealed = it }
                ) {
                    // 點擊卡片：答案面＝答案（答案語言）＋題目（題目語言）都朗讀；題目面＝唸題目
                    if (revealed) {
                        speak(answerLang, word.speechText(answerLang))
                        speak(promptLang, word.speechText(promptLang), TextToSpeech.QUEUE_ADD)
                    } else {
                        speak(promptLang, word.speechText(promptLang))
                    }
                }
            }

            // 答案面工具列：答案語言切換（下拉選單，僅當下單字）＋清除此單字測驗紀錄
            if (revealed) {
                Spacer(Modifier.height(8.dp))
                var langMenuOpen by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        UiText.t(UiText.ANSWER_LANG),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    // 答案語言下拉選單（錨定下方 Box；空間不足自動翻轉、內容可滾動）
                    Box {
                        Row(
                            modifier = Modifier
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { langMenuOpen = !langMenuOpen }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                answerLang.icon(state.effectiveShowFlags),
                                style = MaterialTheme.typography.titleSmall,
                                color = answerLang.iconColor(state.effectiveShowFlags)
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                Icons.Filled.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = langMenuOpen,
                            onDismissRequest = { langMenuOpen = false }
                        ) {
                            Lang.entries.filter { word.hasText(it) }.forEach { lang ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Text(
                                            lang.icon(state.effectiveShowFlags),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    },
                                    text = { Text(lang.label) },
                                    trailingIcon = {
                                        if (lang == answerLang) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        answerLangOverride = lang
                                        langMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Filled.DeleteSweep,
                            contentDescription = UiText.t(UiText.CLEAR_WORD_RECORD),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 清除測驗紀錄確認對話框
            if (showClearDialog) {
                AlertDialog(
                    onDismissRequest = { showClearDialog = false },
                    title = { Text(UiText.t(UiText.CLEAR_RECORD_TITLE)) },
                    text = { Text(UiText.t(UiText.CLEAR_RECORD_MSG)) },
                    confirmButton = {
                        TextButton(onClick = {
                            state.clearStats(word.id)
                            showClearDialog = false
                        }) { Text(UiText.t(UiText.CONFIRM)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearDialog = false }) {
                            Text(UiText.t(UiText.CANCEL))
                        }
                    }
                )
            }

            Spacer(Modifier.height(if (revealed) 12.dp else 24.dp))
            when {
                !revealed -> {
                    Button(
                        onClick = { revealed = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(UiText.t(UiText.SHOW_ANSWER))
                    }
                }
                // 已作答（Q2=A）：顯示答案面唯讀，不提供重複作答
                index in answeredIndices -> { /* 無按鈕 */ }
                else -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { answerCurrent(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AnswerCorrectBg,
                                contentColor = AnswerCorrectFg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Text(UiText.t(UiText.ANSWER_CORRECT))
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = { answerCurrent(false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AnswerWrongBg,
                                contentColor = AnswerWrongFg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Text(UiText.t(UiText.ANSWER_WRONG))
                        }
                    }
                }
            }
        }
    }
}

/** 題組標題：單選＝標籤名、多選＝N個標籤。 */
private fun deckTitle(state: AppState): String = when {
    state.studyTags.size == 1 -> state.tagName(state.studyTags.first())
    else -> "${state.studyTags.size} ${UiText.t(UiText.TAGS)}"
}

@Composable
private fun FlashCard(
    word: Word,
    promptLang: Lang,
    answerLang: Lang,
    revealed: Boolean,
    soundOn: Boolean,
    showReading: Boolean,
    showFlags: Boolean,
    tagNames: List<String> = emptyList(),
    stats: com.llv.app.data.WordStats = com.llv.app.data.WordStats(),
    onNavigateNext: () -> Unit,
    onNavigatePrev: () -> Unit,
    onRevealChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    // 翻轉角：0＝題目面、180＝答案面。換卡由外層 key(word.id) 重建→
    // Animatable 直接初始於正確面、不從舊角度動畫（修正「下一題瞬間閃過答案」）
    val rotation = remember { Animatable(if (revealed) 180f else 0f) }
    // 垂直拖曳偷看：即時角度（null＝未拖曳）；拖曳中優先於 rotation.value
    var dragRotation by remember { mutableStateOf<Float?>(null) }
    var isPeeking by remember { mutableStateOf(false) }
    // 水平拖曳輪盤回饋：整體卡片即時水平位移
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    // 拖曳放開動畫期間抑制 LaunchedEffect(revealed) 搶動畫
    var dragResolving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val dens = LocalDensity.current
    val peekScale = with(dens) { 360f / 280.dp.toPx() } // 拖曳半張卡高(140dp)≈180°
    val navThreshold = with(dens) { 56.dp.toPx() }
    val maxOffset = with(dens) { 72.dp.toPx() }

    // 外部改變 revealed（看答案／導航／作答）→ 動畫翻轉；拖曳中或放開動畫期間跳過
    LaunchedEffect(revealed) {
        if (!dragResolving && !isPeeking) {
            rotation.animateTo(if (revealed) 180f else 0f)
        }
    }

    val displayRotation = dragRotation ?: rotation.value
    val frontVisible = displayRotation <= 90f

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (revealed) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .pointerInput(Unit) {
                var totalX = 0f
                var totalY = 0f
                var axis = 0 // 0＝未判定 1＝水平 2＝垂直
                var startRot = 0f
                detectDragGestures(
                    onDragStart = {
                        totalX = 0f
                        totalY = 0f
                        axis = 0
                        startRot = rotation.value
                        dragOffsetX = 0f
                    },
                    onDrag = { change, dragAmount ->
                        totalX += dragAmount.x
                        totalY += dragAmount.y
                        if (axis == 0 && (abs(totalX) > 12f || abs(totalY) > 12f)) {
                            axis = if (abs(totalX) >= abs(totalY)) 1 else 2
                        }
                        when (axis) {
                            // 垂直：偷看翻轉（上滑＝掀開看答案、下滑＝蓋回）
                            2 -> {
                                isPeeking = true
                                change.consume()
                                dragRotation =
                                    (startRot - totalY * peekScale).coerceIn(0f, 180f)
                            }
                            // 水平：輪盤位移回饋（放開時決定翻頁）
                            1 -> {
                                change.consume()
                                dragOffsetX =
                                    (totalX * 0.4f).coerceIn(-maxOffset, maxOffset)
                            }
                            else -> Unit
                        }
                    },
                    onDragEnd = {
                        val endedAxis = axis
                        isPeeking = false
                        when (endedAxis) {
                            // 垂直：摶開超過一半→顯示答案；否則蓋回
                            2 -> {
                                val endRot = dragRotation ?: rotation.value
                                val target = if (endRot > 90f) 180f else 0f
                                dragResolving = true
                                scope.launch {
                                    rotation.snapTo(endRot)
                                    dragRotation = null
                                    rotation.animateTo(target)
                                    dragResolving = false
                                }
                                onRevealChange(target == 180f)
                            }
                            // 水平：依位移判定前/下一題
                            1 -> {
                                dragOffsetX = 0f
                                when {
                                    totalX < -navThreshold -> onNavigateNext()
                                    totalX > navThreshold -> onNavigatePrev()
                                }
                            }
                            else -> {
                                dragRotation = null
                                dragOffsetX = 0f
                            }
                        }
                        totalX = 0f
                        totalY = 0f
                        axis = 0
                    },
                    onDragCancel = {
                        isPeeking = false
                        dragRotation = null
                        dragOffsetX = 0f
                        totalX = 0f
                        totalY = 0f
                        axis = 0
                    }
                )
            }
            .graphicsLayer { translationX = dragOffsetX }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // 正面：隨卡片翻轉；超過 90° 時隱藏，避免看到鏡像文字
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(16.dp)
                    .graphicsLayer {
                        rotationX = displayRotation
                        cameraDistance = 16f * density
                        alpha = if (frontVisible) 1f else 0f
                    }
            ) {
                Text(
                    promptLang.icon(showFlags),
                    color = promptLang.iconColor(showFlags),
                    style = MaterialTheme.typography.titleMedium
                )
                WordBlock(word, promptLang, showReading = showReading)
            }
            // 背面：上面放答案語言（可切換），下面放題目語言（字體適中，避免底部被裁切）
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(12.dp)
                    .graphicsLayer {
                        rotationX = displayRotation - 180f
                        cameraDistance = 16f * density
                        alpha = if (frontVisible) 0f else 1f
                    }
            ) {
                Text(
                    answerLang.icon(showFlags),
                    color = answerLang.iconColor(showFlags),
                    style = MaterialTheme.typography.titleMedium
                )
                WordBlock(
                    word, answerLang, showReading,
                    mainStyle = MaterialTheme.typography.displaySmall,
                    readingStyle = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    promptLang.icon(showFlags),
                    color = promptLang.iconColor(showFlags),
                    style = MaterialTheme.typography.titleMedium
                )
                WordBlock(
                    word, promptLang, showReading,
                    mainStyle = MaterialTheme.typography.displaySmall,
                    readingStyle = MaterialTheme.typography.titleMedium
                )
                // 答案面才顯示：所屬標籤＋答題統計（題目面保持乾淨）
                if (tagNames.isNotEmpty() || stats.total > 0) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (tagNames.isNotEmpty()) {
                            Text(
                                tagNames.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (stats.total > 0) {
                            if (tagNames.isNotEmpty()) Spacer(Modifier.width(8.dp))
                            Text(
                                "😄 ${stats.correct}  😓 ${stats.wrong}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            // 提示文字：貼卡片左側；拉丁文字轉90度、CJK 直寫；有聲綠/靜音紅
            val hintText = if (soundOn) UiText.t(UiText.TAP_TO_SPEAK) else UiText.t(UiText.SILENT_MODE)
            val hintColor = if (soundOn) SoundOnGreen else MaterialTheme.colorScheme.error
            if (UiText.current.script == Script.LATIN) {
                // 拉丁文字（英/西…）：轉90度直放左緣（graphicsLayer 旋轉＋平移補正貼邊）
                Text(
                    hintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = hintColor,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            rotationZ = 90f
                            translationX = 10.dp.toPx() - size.width / 2f
                        }
                )
            } else {
                // CJK 文字（日/中…）：逐字直寫
                Text(
                    hintText.filter { !it.isWhitespace() }.toList().joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = hintColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                )
            }
        }
    }
}

/** 單字本體（顏色突出）＋發音（KK音標/假名/注音/拼音）放下方、字體較小。 */
@Composable
private fun WordBlock(
    word: Word,
    lang: Lang,
    showReading: Boolean = true,
    mainStyle: TextStyle = MaterialTheme.typography.displayMedium,
    readingStyle: TextStyle = MaterialTheme.typography.headlineSmall
) {
    val main = word.mainText(lang)
    val reading = word.reading(lang)
    // 長單字（如西班牙文）自動縮小字級，避免觸底裁切
    val scale = when {
        main.length > 18 -> 0.55f
        main.length > 12 -> 0.72f
        else -> 1f
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            main,
            style = mainStyle.copy(fontSize = mainStyle.fontSize * scale),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (showReading && reading.isNotBlank()) {
            Text(
                reading,
                style = readingStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
