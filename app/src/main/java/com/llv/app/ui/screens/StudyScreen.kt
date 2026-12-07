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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.llv.app.ui.UiText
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
                // 聲音開關小圖示（與首頁開關同步）
                actions = {
                    IconButton(onClick = { state.soundEnabled = !state.soundEnabled }) {
                        Icon(
                            if (state.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = UiText.t(UiText.SOUND_READ)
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
            Text(
                "${index + 1} / ${deck.size}",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
            Spacer(Modifier.height(16.dp))

            FlashCard(
                word = word,
                promptLang = promptLang,
                targetLang = targetLang,
                revealed = revealed,
                soundOn = state.soundEnabled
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
                Text(promptLang.flag(), style = MaterialTheme.typography.headlineSmall)
                WordBlock(word, promptLang)
            }
            // 背面：上面放答案語言，下面放題目語言
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(16.dp)
                    .graphicsLayer {
                        rotationY = rotation - 180f
                        cameraDistance = 16f * density
                        alpha = if (frontVisible) 0f else 1f
                    }
            ) {
                Text(targetLang.flag(), style = MaterialTheme.typography.headlineSmall)
                WordBlock(word, targetLang)
                Spacer(Modifier.height(16.dp))
                Text(promptLang.flag(), style = MaterialTheme.typography.titleLarge)
                WordBlock(word, promptLang, mainStyle = MaterialTheme.typography.headlineSmall, readingStyle = MaterialTheme.typography.bodyMedium)
            }
            // 提示文字：固定於卡片下緣（不隨翻轉旋轉）；有聲綠色/靜音紅色
            Text(
                if (soundOn) UiText.t(UiText.TAP_TO_SPEAK) else UiText.t(UiText.SILENT_MODE),
                style = MaterialTheme.typography.bodyMedium,
                color = if (soundOn) {
                    SoundOnGreen
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

/** 語言國旗圖示（與單字列表一致）。 */
private fun Lang.flag() = when (this) {
    Lang.EN -> "🇬🇧"
    Lang.JA -> "🇯🇵"
    Lang.ZH -> "🇹🇼"
}

/** 有聲提示的綠色（與單字的主色藍區隔）。 */
private val SoundOnGreen = Color(0xFF43A047)

/** 單字本體（顏色突出）＋發音（KK音標/假名）放下方、字體較小。 */
@Composable
private fun WordBlock(
    word: Word,
    lang: Lang,
    mainStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    readingStyle: TextStyle = MaterialTheme.typography.titleMedium
) {
    val main = when (lang) {
        Lang.EN -> word.en
        Lang.JA -> word.ja
        Lang.ZH -> word.zh
    }
    val reading = when (lang) {
        Lang.EN -> word.phonetic
        Lang.JA -> word.jaKana
        Lang.ZH -> ""
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            main,
            style = mainStyle,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (reading.isNotBlank()) {
            Text(
                reading,
                style = readingStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
