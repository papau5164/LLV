package com.llv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText

/**
 * 「背單字」設定頁：題組多選（含全選）＋從未測驗＋常錯字/熟悉字過濾＋此次測驗數量。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudySetupScreen(
    state: AppState,
    promptLang: Lang,
    targetLang: Lang,
    onBack: () -> Unit,
    onStudy: () -> Unit
) {
    // 目前題庫（題組∩語言完整∩過濾條件），隨設定即時重算
    val pool = state.studyPool(promptLang, targetLang)
    // 此次測驗數量：-1＝全部；實際顯示值＝clamp 到題庫量
    val effectiveQuiz =
        if (state.quizCount < 0 || state.quizCount > pool.size) pool.size
        else state.quizCount
    val allTagsSelected =
        state.tags.isNotEmpty() && state.tags.all { it.id in state.studyTags }

    // 次數上限來源：標籤挑選（語言完整）單字中的最大統計值
    val baseWords = state.words.filter { w ->
        (state.studyTags.isEmpty() || w.tags.any { it in state.studyTags }) &&
            w.isCompleteFor(promptLang, targetLang)
    }
    val wrongRange =
        1..maxOf(1, baseWords.maxOfOrNull { state.statsOf(it.id).wrong } ?: 1)
    val correctRange =
        1..maxOf(1, baseWords.maxOfOrNull { state.statsOf(it.id).correct } ?: 1)

    // 上限縮小時自動收斂已設值
    LaunchedEffect(wrongRange) { state.wrongMin = state.wrongMin.coerceIn(wrongRange) }
    LaunchedEffect(correctRange) {
        state.correctMin = state.correctMin.coerceIn(correctRange)
    }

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
            // ---- 題組選擇（全選按鈕＋各標籤 chips）----
            if (state.tags.isNotEmpty()) {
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
                    // 全選：點擊全選標籤、再點全部清除（清除＝無選中＝全部單字）
                    TagChip(
                        label = UiText.t(UiText.SELECT_ALL),
                        selected = allTagsSelected,
                        onClick = {
                            state.studyTags =
                                if (allTagsSelected) emptySet()
                                else state.tags.map { it.id }.toSet()
                        }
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
                Spacer(Modifier.height(4.dp))

                // 必定加入從未測驗過的單字（不受常錯字/熟悉字過濾影響）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { state.includeNeverTested = !state.includeNeverTested },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.includeNeverTested,
                        onCheckedChange = { state.includeNeverTested = it }
                    )
                    Text(
                        UiText.t(UiText.INCLUDE_UNTESTED),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // ---- 挑出常錯字（選出）：只挑出錯 N 次以上的單字 ----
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
                correctionLabel = UiText.t(UiText.WRONG_CORRECT_ADJ)
            )
            Spacer(Modifier.height(8.dp))

            // ---- 剔除熟悉字（剔除）：對 N 次以上的熟悉字不出現（與挑出常錯字可並存） ----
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
                correctionLabel = UiText.t(UiText.CORRECT_WRONG_ADJ)
            )
            Spacer(Modifier.height(20.dp))

            // ---- 目前選擇的總單字量（字體放大）----
            Text(
                UiText.t(UiText.POOL_COUNT, pool.size),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (pool.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    UiText.t(
                        when {
                            state.words.isEmpty() -> UiText.NO_WORDS
                            state.studyTags.isNotEmpty() &&
                                state.words.none { w -> w.tags.any { it in state.studyTags } } ->
                                UiText.NO_TAG_WORDS
                            else -> UiText.NO_COMPLETE_WORDS
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(20.dp))

            // ---- 此次測驗選出 X 個（滑動＋打字輸入）----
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
            Spacer(Modifier.height(24.dp))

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

/**
 * 過濾項區塊：
 * 第1列＝過濾勾選＋名稱＋（啟用時）修正勾選；第2列＝前綴＋滑動數字＋輸入框＋「次以上」。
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
    correctionLabel: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f)
        )
        if (checked) {
            Row(
                modifier = Modifier.clickable { onCorrectionChange(!correctionChecked) },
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
        }
    }
    if (checked) {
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
                        onValueChange(v)
                    }
                    while (accumulated <= -stepPx) {
                        accumulated += stepPx
                        v = (v - 1).coerceIn(range)
                        onValueChange(v)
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
