package com.llv.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.data.Mastery
import com.llv.app.data.PhonicsData
import com.llv.app.data.PhonicsItem
import com.llv.app.data.PhonicsMode
import com.llv.app.data.PhonicsQuiz
import com.llv.app.ui.AppState
import com.llv.app.ui.PhonicsText
import com.llv.app.ui.UiText
import com.llv.app.ui.icons.ArrowBack
import com.llv.app.ui.icons.Icons
import com.llv.app.ui.icons.VolumeUp

/** 播放符號的代表音（使用者主動點的，不受靜音模式影響）。 */
internal fun AppState.speakPhonics(item: PhonicsItem) = speaker.speak(item.lang, item.speech.first())

/** 基礎音總覽：五十音表／注音表／拼音表／字母表，點符號聽發音，依熟練度上色。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PhonicsScreen(state: AppState, onBack: () -> Unit, onPractice: () -> Unit) {
    val lang = state.phonicsLang
    val items = PhonicsData.of(lang)
    val alt = state.phonicsAlt && hasTwoScripts(lang)
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = items.firstOrNull { it.id == selectedId }
    val mastery = items.associate { it.id to PhonicsQuiz.mastery(it.id, alt, state.phonicsStats) }

    LaunchedEffect(Unit) { state.speaker.warmUp() }
    DisposableEffect(Unit) { onDispose { state.speaker.stop() } }

    Scaffold(
        topBar = { PhonicsTopBar(UiText.t(PhonicsText.TITLE), onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selected != null) ItemDetail(state, selected, alt)
                    Button(onClick = onPractice, modifier = Modifier.fillMaxWidth()) {
                        Text(UiText.t(PhonicsText.PRACTICE))
                    }
                }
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
            ChipRow {
                Lang.entries.forEach { l ->
                    TagChip(UiText.langLabel(l), selected = l == lang) {
                        state.phonicsLang = l
                        selectedId = null
                    }
                }
            }
            if (hasTwoScripts(lang)) ScriptChips(state, lang)
            MissingVoice(state, lang)
            // 圖例＋各熟練度的數量
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Mastery.entries.forEach { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            Modifier.size(14.dp),
                            shape = MaterialTheme.shapes.extraSmall,
                            color = m.color(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {}
                        Text(
                            " ${UiText.t(PhonicsText.mastery(m))} ${mastery.values.count { it == m }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Text(
                UiText.t(PhonicsText.TAP_HINT),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            items.groupBy { it.group }.forEach { (group, groupItems) ->
                Text(group.names.getValue(UiText.current), style = MaterialTheme.typography.titleMedium)
                SymbolTable(groupItems) { item, modifier ->
                    SymbolCell(item, alt, mastery.getValue(item.id), item.id == selectedId, modifier) {
                        selectedId = item.id
                        state.speakPhonics(item)
                    }
                }
            }
        }
    }
}

internal fun hasTwoScripts(lang: Lang) = PhonicsMode.SWAP in PhonicsMode.of(lang)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhonicsTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    CenterAlignedTopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = UiText.t(UiText.BACK))
            }
        },
        actions = actions
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

/** 平假名／片假名、大寫／小寫切換。 */
@Composable
internal fun ScriptChips(state: AppState, lang: Lang) {
    ChipRow {
        listOf(false, true).forEach { a ->
            TagChip(UiText.t(PhonicsText.script(lang, a)), selected = state.phonicsAlt == a) { state.phonicsAlt = a }
        }
    }
}

/** 裝置缺少這個語言的語音時的提示。 */
@Composable
internal fun MissingVoice(state: AppState, lang: Lang) {
    if (lang !in state.speaker.missing) return
    Text(UiText.t(UiText.TTS_MISSING, UiText.langLabel(lang)), color = MaterialTheme.colorScheme.error)
    if (!state.speaker.engineFailed && state.speaker.canInstallVoices) {
        TextButton(onClick = { state.speaker.installVoices() }) { Text(UiText.t(UiText.TTS_INSTALL)) }
    }
}

@Composable
private fun Mastery.color(): Color = when (this) {
    Mastery.NEW -> MaterialTheme.colorScheme.surface
    Mastery.LEARNING -> MaterialTheme.colorScheme.tertiaryContainer
    Mastery.MASTERED -> MaterialTheme.colorScheme.primaryContainer
}

/**
 * 有固定欄位的（五十音）每行一列、依母音對齊，沒有的音留空格；
 * 其他依序排成多欄。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SymbolTable(items: List<PhonicsItem>, cell: @Composable (PhonicsItem, Modifier) -> Unit) {
    if (items.any { it.column < 0 }) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) { items.forEach { cell(it, Modifier.widthIn(min = 56.dp)) } }
        return
    }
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

@Composable
private fun SymbolCell(
    item: PhonicsItem, alt: Boolean, mastery: Mastery, selected: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = mastery.color(),
        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant)
    ) {
        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(item.text(alt), style = MaterialTheme.typography.titleLarge)
            Text(item.reading, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** 選取的符號：兩種寫法、讀音、例詞（點例詞可聽），以及答題紀錄。 */
@Composable
private fun ItemDetail(state: AppState, item: PhonicsItem, alt: Boolean) {
    val stats = PhonicsMode.entries.mapNotNull { m ->
        state.phonicsStats.entries.firstOrNull { it.key.itemId == item.id && it.key.mode == m && it.key.alt == alt }?.value
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            listOf(item.text(alt), if (item.alt.isEmpty()) "" else item.text(!alt), "[${item.reading}]")
                .filter { it.isNotEmpty() }.joinToString("  "),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f)
        )
        if (stats.isNotEmpty()) {
            Text(
                "✓ ${stats.sumOf { it.correct }}  ✗ ${stats.sumOf { it.wrong }}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
        IconButton(onClick = { state.speakPhonics(item) }) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = UiText.t(PhonicsText.REPLAY))
        }
    }
    PhonicsExampleLine(state, item)
}

/** 例詞一行；點一下唸出來。沒有例詞（注音、拼音）時顯示代表字。 */
@Composable
internal fun PhonicsExampleLine(state: AppState, item: PhonicsItem) {
    val ex = item.example
    val text = if (ex == null) item.speech.first() else buildString {
        append(ex.text)
        if (ex.reading.isNotEmpty() && ex.reading != ex.text) append("（${ex.reading}）")
        ex.meanings.getValue(UiText.current).takeIf { it != ex.text }?.let { append("  $it") }
    }
    Text(
        "${UiText.t(if (ex == null) PhonicsText.SOUNDS_LIKE else PhonicsText.EXAMPLE)}：$text",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth()
            .clickable { state.speaker.speak(item.lang, ex?.text ?: item.speech.first()) }
            .padding(vertical = 8.dp)
    )
}
