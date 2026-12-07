package com.llv.app.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.data.Word
import com.llv.app.ui.AppState
import com.llv.app.ui.SoundOnGreen
import com.llv.app.ui.UiText
import com.llv.app.ui.icon
import com.llv.app.ui.iconColor
import java.util.Locale

private class SessionResult(val word: Word, val correct: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(
    state: AppState,
    promptLang: Lang,
    targetLang: Lang,
    onBack: () -> Unit
) {
    // Build a shuffled deck once per composition of this screen
    var deck by remember(promptLang, targetLang) {
        mutableStateOf(state.words.shuffled())
    }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(listOf<SessionResult>()) }
    val finished = index >= deck.size

    // 語音合成（TTS）：語言跟隨題目語言
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var pendingSpeak by remember { mutableStateOf<String?>(null) }
    DisposableEffect(promptLang) {
        var t: TextToSpeech? = null
        t = TextToSpeech(context) { status ->
            val inst = t
            if (inst != null && status == TextToSpeech.SUCCESS) {
                inst.setLanguage(
                    when (promptLang) {
                        Lang.EN -> Locale.US
                        Lang.JA -> Locale.JAPAN
                        Lang.ZH -> Locale.TRADITIONAL_CHINESE
                        Lang.ZH_HANS -> Locale.SIMPLIFIED_CHINESE
                    }
                )
                tts = inst
            }
        }
        onDispose { t.shutdown() }
    }

    fun speak(text: String) {
        if (!state.soundEnabled) return
        val t = tts
        if (t != null) {
            t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "llv")
        } else {
            // TTS 還在初始化，先記下來，初始化完成后再讀
            pendingSpeak = text
        }
    }

    LaunchedEffect(tts) {
        val t = tts
        val p = pendingSpeak
        if (t != null && p != null) {
            t.speak(p, TextToSpeech.QUEUE_FLUSH, null, "llv")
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
                Text(UiText.t(UiText.NO_WORDS))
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
                                index = 0
                                revealed = false
                                results = emptyList()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(UiText.t(UiText.PRACTICE_WRONG))
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            deck = state.words.shuffled()
                            index = 0
                            revealed = false
                            results = emptyList()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(UiText.t(UiText.RESTART_ALL))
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

            // 新題目出現時自動讀一次題目（答案不另外發音：使用者本來就會母語）
            LaunchedEffect(index, deck) {
                if (state.soundEnabled) speak(word.speechText(promptLang))
            }

            // 點「看答案」顯示答案時，再朗讀一次題目（靜音模式除外）
            LaunchedEffect(revealed) {
                if (revealed && state.soundEnabled) speak(word.speechText(promptLang))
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
                    // 🌐 圖示模式切換（與首頁同一設定：國旗綠/簡稱紅）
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

            FlashCard(
                word = word,
                promptLang = promptLang,
                targetLang = targetLang,
                revealed = revealed,
                soundOn = state.soundEnabled,
                showReading = state.showReading,
                showFlags = state.showFlags
            ) {
                // 點擊卡片：一律用題目語言發音（答案不額外發音）
                speak(word.speechText(promptLang))
            }

            Spacer(Modifier.height(24.dp))
            if (!revealed) {
                Button(
                    onClick = { revealed = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(UiText.t(UiText.SHOW_ANSWER))
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            results = results + SessionResult(word, true)
                            revealed = false
                            index++
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Text(UiText.t(UiText.ANSWER_CORRECT))
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = {
                            results = results + SessionResult(word, false)
                            revealed = false
                            index++
                        },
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

@Composable
private fun FlashCard(
    word: Word,
    promptLang: Lang,
    targetLang: Lang,
    revealed: Boolean,
    soundOn: Boolean,
    showReading: Boolean,
    showFlags: Boolean,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(if (revealed) 180f else 0f, label = "flip")
    val frontVisible = rotation <= 90f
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
                        rotationY = rotation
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
            // 背面：上面放答案語言，下面放題目語言（字體適中，避免底部被裁切）
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(12.dp)
                    .graphicsLayer {
                        rotationY = rotation - 180f
                        cameraDistance = 16f * density
                        alpha = if (frontVisible) 0f else 1f
                    }
            ) {
                Text(
                    targetLang.icon(showFlags),
                    color = targetLang.iconColor(showFlags),
                    style = MaterialTheme.typography.titleMedium
                )
                WordBlock(
                    word, targetLang, showReading,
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
            }
            // 提示文字：貼卡片左側；中日文直寫、英文轉90度；有聲綠/靜音紅
            val hintText = if (soundOn) UiText.t(UiText.TAP_TO_SPEAK) else UiText.t(UiText.SILENT_MODE)
            val hintColor = if (soundOn) SoundOnGreen else MaterialTheme.colorScheme.error
            if (UiText.current == Lang.EN) {
                // 英文：轉90度直放左緣（graphicsLayer 旋轉＋平移補正貼邊）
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
                // 中日文：逐字直寫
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
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            main,
            style = mainStyle,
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
