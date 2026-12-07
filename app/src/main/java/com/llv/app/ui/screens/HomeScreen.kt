package com.llv.app.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.llv.app.data.Lang
import com.llv.app.ui.AppState
import com.llv.app.ui.SoundOnGreen
import com.llv.app.ui.UiText
import com.llv.app.ui.icon
import com.llv.app.ui.iconColor
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: AppState,
    onStudy: (Lang, Lang) -> Unit,
    onList: () -> Unit,
    onManageTags: () -> Unit
) {
    // 語言設定存在 AppState（含持久化），不再用畫面在地狀態
    val prompt = state.promptLang
    val target = state.targetLang

    // TTS：開關開啟時用「測驗語言」讀問候語回饋
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(prompt) {
        var t: TextToSpeech? = null
        t = TextToSpeech(context) { status ->
            val inst = t
            if (inst != null && status == TextToSpeech.SUCCESS) {
                val result = inst.setLanguage(prompt.ttsLocale)
                // 裝置缺少該語言語音時 fallback 到英文
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    inst.setLanguage(Locale.US)
                }
                tts = inst
            }
        }
        onDispose { t.shutdown() }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            // 軟體名稱：漸層色彩 + 特粗字體 + 字距特效（品牌固定，不隨語系切換）
            Text(
                "LLV",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.15.em,
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                )
            )
            // 品牌副標：永遠顯示英文，等寬字體 + 不同顏色
            Text(
                "Learning Language Vocabulary",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.08.em,
                    color = MaterialTheme.colorScheme.secondary
                )
            )
            Spacer(Modifier.height(24.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    // 圖示模式切換：國旗 ↔ 語系英文簡稱（系統為簡中時強制簡稱、隱藏按鈕）
                    if (!state.forceCodeMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(onClick = { state.showFlags = !state.showFlags }) {
                                Icon(
                                    Icons.Default.Language,
                                    contentDescription = null,
                                    tint = if (state.showFlags) SoundOnGreen else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    UiText.t(UiText.TOGGLE_ICON_MODE),
                                    color = if (state.showFlags) SoundOnGreen else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // 答案語言先選（下拉選單，四種語言都可選）
                    LangDropdown(
                        label = UiText.t(UiText.TARGET_LABEL),
                        selected = target,
                        showFlags = state.effectiveShowFlags,
                        isSelectable = { true },
                        onSelect = { lang ->
                            state.targetLang = lang
                            // 題目語言不能與答案相同，相同時自動換掉
                            if (state.promptLang == lang) {
                                state.promptLang = Lang.entries.first { it != lang }
                            }
                        }
                    )
                    Spacer(Modifier.height(12.dp))

                    // 題目語言：與答案相同的選項反灰不可選（下拉選單）
                    LangDropdown(
                        label = UiText.t(UiText.PROMPT_LABEL),
                        selected = prompt,
                        showFlags = state.effectiveShowFlags,
                        isSelectable = { it != target },
                        onSelect = { state.promptLang = it }
                    )

                    Spacer(Modifier.height(12.dp))

                    Spacer(Modifier.height(16.dp))

                    // 題組選擇（多選 chips；空選＝全部單字）
                    if (state.tags.isNotEmpty()) {
                        TagSelectRow(state)
                        Spacer(Modifier.height(16.dp))
                    }

                    // 語音朗讀開關（預設關閉）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            UiText.t(UiText.SOUND_READ),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        // 與作答頁一致的喇叭 Icon 按鈕
                        IconButton(
                            onClick = {
                                val enabled = !state.soundEnabled
                                state.soundEnabled = enabled
                                if (enabled) {
                                    // 反饋：用當下測驗語言讀問候語（取自 Lang 中繼資料），提醒已開啟並確認音量
                                    tts?.speak(
                                        prompt.hello,
                                        TextToSpeech.QUEUE_FLUSH,
                                        null,
                                        "llv_hello"
                                    )
                                }
                            }
                        ) {
                            Icon(
                                if (state.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = UiText.t(UiText.SOUND_READ),
                                tint = if (state.soundEnabled) {
                                    SoundOnGreen
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { onStudy(prompt, target) },
                        enabled = state.words.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            UiText.t(
                                UiText.START_STUDY,
                                UiText.langLabel(prompt),
                                UiText.langLabel(target)
                            )
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onList, modifier = Modifier.fillMaxWidth()) {
                        Text(UiText.t(UiText.WORD_LIST))
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onManageTags, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            Icons.Default.Label,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(UiText.t(UiText.TAG_MANAGE))
                    }
                }
            }
        }
    }
}

/** 題組多選：全部單字 ＋ 各標籤 chips（可復選；選「全部」＝清空選擇）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagSelectRow(state: AppState) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            UiText.t(UiText.SELECT_TAGS),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TagChip(
                label = UiText.t(UiText.ALL_WORDS),
                selected = state.studyTags.isEmpty(),
                onClick = { state.studyTags = emptySet() }
            )
            state.tags.forEach { tag ->
                TagChip(
                    label = tag.name(UiText.current),
                    selected = tag.id in state.studyTags,
                    onClick = {
                        state.studyTags =
                            if (tag.id in state.studyTags) state.studyTags - tag.id
                            else state.studyTags + tag.id
                    }
                )
            }
        }
    }
}

/** 題組 chip：選中＝主題色底、未選＝描邊。（Home/Edit 共用） */
@Composable
internal fun TagChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

/** 語言下拉選單：圖示（國旗/簡稱）＋語言名稱；不可選項目反灰。 */
@Composable
private fun LangDropdown(
    label: String,
    selected: Lang,
    showFlags: Boolean,
    isSelectable: (Lang) -> Boolean,
    onSelect: (Lang) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
        )
        Box(Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true },
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val selectedIconColor = selected.iconColor(showFlags)
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = selectedIconColor)) {
                                append(selected.icon(showFlags))
                            }
                            append(" ${UiText.langLabel(selected)}")
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                Lang.entries.forEach { lang ->
                    val selectable = isSelectable(lang)
                    DropdownMenuItem(
                        text = {
                            val itemIconColor = lang.iconColor(showFlags)
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = itemIconColor)) {
                                        append(lang.icon(showFlags))
                                    }
                                    append(" ${UiText.langLabel(lang)}")
                                }
                            )
                        },
                        onClick = {
                            if (selectable) {
                                onSelect(lang)
                                expanded = false
                            }
                        },
                        enabled = selectable,
                        trailingIcon = if (selected == lang) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null
                    )
                }
            }
        }
    }
}
