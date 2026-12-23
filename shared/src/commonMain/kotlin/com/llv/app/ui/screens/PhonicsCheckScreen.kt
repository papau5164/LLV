package com.llv.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.data.PhonicsCheck
import com.llv.app.data.PhonicsData
import com.llv.app.data.PhonicsItem
import com.llv.app.platform.deviceName
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText
import com.llv.app.ui.icons.ArrowBack
import com.llv.app.ui.icons.Icons

/**
 * 基礎音試聽（M1 開發用，只有繁體中文介面；M2 完成總覽表後移除）：
 * 逐一播放每個符號，標記唸得對不對，或改選唸得正確的候選字，最後產生報告。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Suppress("DEPRECATION") // LocalClipboardManager：新版 LocalClipboard 沒有跨平台的純文字寫法
@Composable
fun PhonicsCheckScreen(state: AppState, onBack: () -> Unit) {
    var lang by rememberSaveable { mutableStateOf(Lang.JA) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showReport by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val results = state.phonicsCheck
    val items = PhonicsData.of(lang)
    val selected = items.firstOrNull { it.id == selectedId }

    LaunchedEffect(Unit) { state.speaker.warmUp() }
    DisposableEffect(Unit) { onDispose { state.speaker.stop() } }

    fun play(item: PhonicsItem, candidate: Int) = state.speaker.speak(item.lang, item.speech[candidate])

    fun select(item: PhonicsItem) {
        selectedId = item.id
        play(item, results[item.id]?.takeIf { it in item.speech.indices } ?: 0)
    }

    /** 記錄結果，並自動播放下一個還沒聽過的符號。 */
    fun mark(item: PhonicsItem, result: Int) {
        state.setPhonicsCheck(item.id, result)
        val i = items.indexOf(item)
        val next = (items.drop(i + 1) + items.take(i)).firstOrNull { it.id !in results }
        if (next != null) select(next) else selectedId = null
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("基礎音試聽") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = UiText.t(UiText.BACK))
                    }
                },
                actions = { TextButton(onClick = { showReport = true }) { Text("報告") } }
            )
        },
        bottomBar = {
            if (selected != null) {
                CheckPanel(
                    item = selected,
                    result = results[selected.id],
                    onPlay = { play(selected, it) },
                    onMark = { mark(selected, it) }
                )
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Lang.entries.forEach { l ->
                    val list = PhonicsData.of(l)
                    TagChip(
                        "${UiText.langLabel(l)} ${list.count { it.id in results }}/${list.size}",
                        selected = l == lang
                    ) {
                        lang = l
                        selectedId = null
                    }
                }
            }
            if (lang in state.speaker.missing) {
                Text(
                    UiText.t(UiText.TTS_MISSING, UiText.langLabel(lang)),
                    color = MaterialTheme.colorScheme.error
                )
                if (!state.speaker.engineFailed && state.speaker.canInstallVoices) {
                    TextButton(onClick = { state.speaker.installVoices() }) { Text(UiText.t(UiText.TTS_INSTALL)) }
                }
            }
            Text(
                "點任一符號開始。聽完按「唸對了」會自動播放下一個；唸錯時先試聽其他候選字，選唸對的那個。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            items.groupBy { it.group }.forEach { (group, groupItems) ->
                Text(group.names.getValue(Lang.ZH), style = MaterialTheme.typography.titleMedium)
                if (groupItems.all { it.column >= 0 }) {
                    KanaTable(groupItems) { item, modifier ->
                        SymbolCell(item, results[item.id], item.id == selectedId, modifier) { select(item) }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        groupItems.forEach { item ->
                            SymbolCell(item, results[item.id], item.id == selectedId) { select(item) }
                        }
                    }
                }
            }
        }
    }

    if (showReport) {
        val report = PhonicsCheck.report(deviceName(), results)
        AlertDialog(
            onDismissRequest = { showReport = false },
            title = { Text("試聽報告") },
            text = {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) { Text(report) }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(report))
                    showReport = false
                }) { Text("複製") }
            },
            dismissButton = { TextButton(onClick = { showReport = false }) { Text("關閉") } }
        )
    }
}

/** 五十音表：每行一列，依母音對齊欄位（や行、わ行沒有的音留空格）。 */
@Composable
private fun KanaTable(items: List<PhonicsItem>, cell: @Composable (PhonicsItem, Modifier) -> Unit) {
    val columns = items.maxOf { it.column } + 1
    Column(
        // 平板上不要拉得太寬
        Modifier.widthIn(max = 560.dp).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.groupBy { it.row }.forEach { (row, rowItems) ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.width(48.dp)
                )
                repeat(columns) { c ->
                    val item = rowItems.firstOrNull { it.column == c }
                    if (item != null) cell(item, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** 符號格：未聽＝描邊、唸對＝主題色、改用候選＝第三色、全部唸錯＝紅色。 */
@Composable
private fun SymbolCell(item: PhonicsItem, result: Int?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.widthIn(min = 56.dp).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = when {
            result == null -> colors.surface
            result == PhonicsCheck.BAD -> colors.errorContainer
            result > 0 -> colors.tertiaryContainer
            else -> colors.primaryContainer
        },
        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant)
    ) {
        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(item.symbol, style = MaterialTheme.typography.titleLarge)
            Text(item.alt.ifEmpty { item.speech.first() }, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** 底部操作列：重播、逐一試聽候選字、標記結果。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckPanel(item: PhonicsItem, result: Int?, onPlay: (Int) -> Unit, onMark: (Int) -> Unit) {
    // 換符號時回到已記錄的候選（或第一個）
    var candidate by rememberSaveable(item.id) {
        mutableStateOf(result?.takeIf { it in item.speech.indices } ?: 0)
    }
    Surface(tonalElevation = 3.dp) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                listOf(item.symbol, item.alt, "[${item.reading}]").filter { it.isNotEmpty() }.joinToString("  "),
                style = MaterialTheme.typography.headlineSmall
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item.speech.forEachIndexed { i, text ->
                    TagChip("▶ $text", selected = i == candidate) {
                        candidate = i
                        onPlay(i)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onMark(candidate) }, modifier = Modifier.weight(1f)) {
                    Text("「${item.speech[candidate]}」唸對了")
                }
                OutlinedButton(onClick = { onMark(PhonicsCheck.BAD) }) { Text("全部唸錯") }
            }
        }
    }
}
