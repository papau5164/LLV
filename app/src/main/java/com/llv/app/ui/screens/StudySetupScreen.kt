package com.llv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.llv.app.data.Lang
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText

/**
 * 「背單字」設定頁：
 * 標籤下拉選單 → 出題條件（必定加入未測驗＋挑出常錯字＋剔除熟悉字）→ 此次測驗數量。
 * 未選標籤＝0 個單字，開始測驗按鈕反灰。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudySetupScreen(
    state: AppState,
    promptLang: Lang,
    targetLang: Lang,
    onBack: () -> Unit,
    onStudy: () -> Unit
) {
    // 目前題庫（標籤∩語言完整∩過濾條件）：derivedStateOf 只在相依狀態改變時重算
    val pool by remember(promptLang, targetLang) {
        derivedStateOf { state.studyPool(promptLang, targetLang) }
    }
    // 此次測驗數量：-1＝全部；實際顯示值＝clamp 到題庫量
    val effectiveQuiz =
        if (state.quizCount < 0 || state.quizCount > pool.size) pool.size
        else state.quizCount
    val allTagsSelected =
        state.tags.isNotEmpty() && state.tags.all { it.id in state.studyTags }

    // 次數上限來源：標籤挑選（語言完整）單字中的最大統計值
    val baseWords by remember(promptLang, targetLang) {
        derivedStateOf { state.baseWords(promptLang, targetLang) }
    }
    val wrongMax by remember(promptLang, targetLang) {
        derivedStateOf { baseWords.maxOfOrNull { state.statsOf(it.id, promptLang, targetLang).wrong } ?: 0 }
    }
    val correctMax by remember(promptLang, targetLang) {
        derivedStateOf { baseWords.maxOfOrNull { state.statsOf(it.id, promptLang, targetLang).correct } ?: 0 }
    }
    val dueCount by remember(promptLang, targetLang) {
        derivedStateOf {
            val now = System.currentTimeMillis()
            baseWords.count { state.statsOf(it.id, promptLang, targetLang).isDue(now) }
        }
    }
    // 選取範圍內錯/對次數全為 0（如新單字尚未測驗）→ 對應篩選無意義，反灰不能選
    val wrongAvailable = wrongMax > 0
    val correctAvailable = correctMax > 0
    val wrongRange = 1..maxOf(1, wrongMax)
    val correctRange = 1..maxOf(1, correctMax)

    // 每次開啟頁面重設「未測驗過單字必定加入」為勾選
    // （rememberSaveable：旋轉螢幕不會再次重設使用者剛改的選項）
    var neverTestedReset by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!neverTestedReset) {
            state.includeNeverTested = true
            neverTestedReset = true
        }
    }

    // 上限縮小時自動收斂已設值
    LaunchedEffect(wrongRange) { state.wrongMin = state.wrongMin.coerceIn(wrongRange) }
    LaunchedEffect(correctRange) {
        state.correctMin = state.correctMin.coerceIn(correctRange)
    }

    // 篩選不可用時自動取消勾選（避免背景計算與 UI 不一致）
    LaunchedEffect(wrongAvailable) { if (!wrongAvailable) state.frequentWrongOnly = false }
    LaunchedEffect(correctAvailable) { if (!correctAvailable) state.correctOverOnly = false }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(UiText.t(UiText.SETUP_TITLE)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = UiText.t(UiText.BACK)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // ---- 卡片1：選擇標籤（下拉勾選選單，過長可滾動） ----
            TagDropdownCard(
                state = state,
                allTagsSelected = allTagsSelected,
                onToggleAll = {
                    state.studyTags =
                        if (allTagsSelected) emptySet()
                        else state.tags.map { it.id }.toSet()
                }
            )
            Spacer(Modifier.height(12.dp))

            // ---- 卡片2：篩選條件（可縮闔，每次進入預設縮闔）----
            var filterExpanded by rememberSaveable { mutableStateOf(false) }
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { filterExpanded = !filterExpanded },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        UiText.t(UiText.FILTER_CONDITIONS),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (filterExpanded) Icons.Filled.ArrowDropUp
                        else Icons.Filled.ArrowDropDown,
                        contentDescription = null
                    )
                }
                if (filterExpanded) {
                    Spacer(Modifier.height(8.dp))
                    // 未測驗過單字必定加入（每次開啟預設勾選）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                state.includeNeverTested = !state.includeNeverTested
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.includeNeverTested,
                            onCheckedChange = { state.includeNeverTested = it }
                        )
                        Column {
                            Text(
                                UiText.t(UiText.INCLUDE_UNTESTED),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                UiText.t(UiText.UNTESTED_HINT),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    // 間隔複習：只出到期的單字
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { state.dueOnly = !state.dueOnly },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.dueOnly,
                            onCheckedChange = { state.dueOnly = it }
                        )
                        Column {
                            Text(
                                UiText.t(UiText.DUE_FILTER) + "  ·  " + UiText.t(UiText.DUE_COUNT, dueCount),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                UiText.t(UiText.DUE_HINT),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // 挑出常錯字（選出）：只挑出錯 N 次以上的單字
                    FilterBlock(
                        name = UiText.t(UiText.WRONG_FILTER),
                        checked = state.frequentWrongOnly,
                        onCheckedChange = { state.frequentWrongOnly = it },
                        prefix = UiText.t(UiText.WRONG_PREFIX),
                        value = state.wrongMin,
                        range = wrongRange,
                        onValueChange = { state.wrongMin = it },
                        correctionChecked = state.wrongUseCorrectAdj,
                        onCorrectionChange = { state.wrongUseCorrectAdj = it },
                        correctionLabel = UiText.t(UiText.WRONG_CORRECT_ADJ),
                        enabled = wrongAvailable,
                        unavailableHint = if (!wrongAvailable && baseWords.isNotEmpty())
                            UiText.t(UiText.NO_WRONG_YET) else null
                    )
                    Spacer(Modifier.height(10.dp))
                    // 剔除熟悉字（剔除）：對 N 次以上的熟悉字不出現（與挑出常錯字可並存）
                    FilterBlock(
                        name = UiText.t(UiText.CORRECT_FILTER),
                        checked = state.correctOverOnly,
                        onCheckedChange = { state.correctOverOnly = it },
                        prefix = UiText.t(UiText.CORRECT_PREFIX),
                        value = state.correctMin,
                        range = correctRange,
                        onValueChange = { state.correctMin = it },
                        correctionChecked = state.correctUseWrongAdj,
                        onCorrectionChange = { state.correctUseWrongAdj = it },
                        correctionLabel = UiText.t(UiText.CORRECT_WRONG_ADJ),
                        enabled = correctAvailable,
                        unavailableHint = if (!correctAvailable && baseWords.isNotEmpty())
                            UiText.t(UiText.NO_CORRECT_YET) else null
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            // ---- 卡片3：總篩選量＋此次選出量 ----
            SectionCard {
                Text(
                    UiText.t(UiText.POOL_COUNT, pool.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (pool.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        UiText.t(
                            when {
                                state.studyTags.isEmpty() -> UiText.SELECT_TAGS_FIRST
                                state.words.none { w -> w.tags.any { it in state.studyTags } } ->
                                    UiText.NO_TAG_WORDS
                                else -> UiText.NO_COMPLETE_WORDS
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        UiText.t(UiText.QUIZ_PREFIX),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.width(8.dp))
                    SwipeNumberInput(
                        value = effectiveQuiz,
                        range = 1..maxOf(1, pool.size),
                        onValueChange = { state.quizCount = it },
                        enabled = pool.isNotEmpty()
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        UiText.t(UiText.QUIZ_UNIT),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            // ---- 開始測驗（無單字時反灰）----
            Button(
                onClick = onStudy,
                enabled = pool.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(UiText.t(UiText.START_QUIZ))
            }
        }
    }
}

/** 区块卡片：淡色圆角容器。 */
@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Surface(
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

/**
 * 標籤下拉選單卡片：標題列點擊展開/收合；內容為勾選清單（全選＋各標籤），
 * 標籤過多時內部滾動（最高 220dp）。
 */
@Composable
private fun TagDropdownCard(
    state: AppState,
    allTagsSelected: Boolean,
    onToggleAll: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var tagQuery by remember { mutableStateOf("") }
    Surface(
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // 標題列：名稱＋已選摘要＋箭頭
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = !expanded
                        // 展開時清除上次搜尋
                        if (expanded) tagQuery = ""
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        UiText.t(UiText.SELECT_TAGS),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (state.studyTags.isEmpty()) UiText.t(UiText.NO_TAG_SELECTED)
                        else UiText.t(UiText.SELECTED_TAG_COUNT, state.studyTags.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.studyTags.isEmpty()) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ArrowDropUp
                    else Icons.Filled.ArrowDropDown,
                    contentDescription = null
                )
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                // 搜尋框（比對所有語言的標籤名）
                OutlinedTextField(
                    value = tagQuery,
                    onValueChange = { tagQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            UiText.t(UiText.SEARCH_TAG),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val tagScrollState = rememberScrollState()
                Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(tagScrollState)
                ) {
                    val filtered = state.tags.filter { tag ->
                        tagQuery.isBlank() || tag.names.values.any {
                            it.contains(tagQuery.trim(), ignoreCase = true)
                        }
                    }
                    // 全選：點擊全選、再點全部清除
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleAll),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = allTagsSelected,
                            onCheckedChange = { onToggleAll() }
                        )
                        Text(
                            UiText.t(UiText.SELECT_ALL),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    if (filtered.isEmpty()) {
                        Text(
                            UiText.t(UiText.NO_TAG_MATCH),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    filtered.forEach { tag ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    state.studyTags =
                                        if (tag.id in state.studyTags) state.studyTags - tag.id
                                        else state.studyTags + tag.id
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = tag.id in state.studyTags,
                                onCheckedChange = {
                                    state.studyTags =
                                        if (tag.id in state.studyTags) state.studyTags - tag.id
                                        else state.studyTags + tag.id
                                }
                            )
                            Text(
                                tag.name(UiText.current),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                // 自製滾動條：內容超過視口(220dp)時顯示，thumb 位置隨捲動
                val tagMax = tagScrollState.maxValue
                if (tagMax > 0) {
                    val td = LocalDensity.current
                    val vp = with(td) { 220.dp.toPx() }
                    val th = vp * vp / (vp + tagMax)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            // 捲動位置在 layout 階段才讀取：捲動時只移動 thumb，不觸發整張卡片重組
                            .offset {
                                val prog = tagScrollState.value.toFloat() / tagMax
                                IntOffset(0, ((vp - th) * prog).roundToInt())
                            }
                            .padding(end = 1.dp)
                            .width(3.dp)
                            .height(with(td) { th.toDp() })
                            .background(
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                RoundedCornerShape(2.dp)
                            )
                    )
                }
                }
            }
        }
    }
}

/**
 * 過濾項區塊（3列）：
 * 第1列＝勾選＋名稱（enabled=false 時反灰＋粉紅提示）；第2列＝修正勾選；第3列＝前綴＋滑動數字＋輸入框＋「次以上」。
 * 第2/3列僅在勾選且可用時顯示。
 */
@Composable
private fun FilterBlock(
    name: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    prefix: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    correctionChecked: Boolean,
    onCorrectionChange: (Boolean) -> Unit,
    correctionLabel: String,
    enabled: Boolean = true,
    unavailableHint: String? = null
) {
    // 第1列：過濾勾選＋名稱（整列可點；不可用時禁止切換＋粉紅小字提醒）
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (enabled) onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
        if (unavailableHint != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                unavailableHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
    if (checked && enabled) {
        // 第2列：修正勾選（放在門檻填入物件上面）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCorrectionChange(!correctionChecked) }
                .padding(start = 16.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = correctionChecked,
                onCheckedChange = onCorrectionChange
            )
            Text(
                correctionLabel,
                style = MaterialTheme.typography.bodySmall
            )
        }
        // 第3列：門檻（滑動數字＋打字輸入）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prefix.isNotBlank()) {
                Text(
                    prefix,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            SwipeNumberInput(
                value = value,
                range = range,
                onValueChange = onValueChange
            )
            Text(
                UiText.t(UiText.OR_MORE),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/** 數字輸入列：滑動數字＋數字打字框（clamp 到 range）。 */
@Composable
private fun SwipeNumberInput(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SwipeNumber(
            value = value.coerceIn(range),
            range = range,
            onValueChange = onValueChange,
            enabled = enabled
        )
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            enabled = enabled,
            value = "$value",
            onValueChange = { s ->
                // 只接受數字；輸入中清空則維持原值
                val n = s.filter { it.isDigit() }.toIntOrNull()
                if (n != null) onValueChange(n.coerceIn(range))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
            modifier = Modifier.width(64.dp)
        )
    }
}

/** 滑動數字控制：上滑增、下滑減（類似時間 APP 的轉盤）。 */
@Composable
private fun SwipeNumber(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val currentValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    // 滑動距離累積：每移動 8dp 增減 1
    var accumulated by remember { mutableFloatStateOf(0f) }
    val dimColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(
                color = if (enabled) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp)
            )
            .pointerInput(range, enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = { accumulated = 0f },
                    onDragCancel = { accumulated = 0f }
                ) { change, dragAmount ->
                    change.consume()
                    // 上滑（負 delta）→ 正向累積 → 增加
                    accumulated += -dragAmount
                    val stepPx = with(density) { 8.dp.toPx() }
                    var v = currentValue
                    while (accumulated >= stepPx) {
                        accumulated -= stepPx
                        v = (v + 1).coerceIn(range)
                        latestOnChange(v)
                    }
                    while (accumulated <= -stepPx) {
                        accumulated += stepPx
                        v = (v - 1).coerceIn(range)
                        latestOnChange(v)
                    }
                }
            }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text("▲", style = MaterialTheme.typography.labelSmall, color = dimColor)
        Text(
            "$value",
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else dimColor
        )
        Text("▼", style = MaterialTheme.typography.labelSmall, color = dimColor)
    }
}
