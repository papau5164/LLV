package com.llv.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText

/**
 * 「背單字」設定頁：題組多選＋常錯字篩選＋測驗數量，確認後進入作答頁。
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
    // 目前題庫（題組∩語言完整∩常錯字篩選），隨設定即時重算
    val pool = state.studyPool(promptLang, targetLang)
    // 隨機測驗數量：-1＝全部；實際上限＝題庫量
    val effectiveQuiz =
        if (state.quizCount < 0 || state.quizCount > pool.size) pool.size
        else state.quizCount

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
            // ---- 題組多選 ----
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
            Spacer(Modifier.height(20.dp))

            // ---- 常錯字篩選：錯 N 次以上＋勾選「包含總正確次數修正」 ----
            FilterSection(
                label = UiText.t(UiText.WRONG_FILTER),
                checked = state.frequentWrongOnly,
                onCheckedChange = { state.frequentWrongOnly = it },
                stepperContent = {
                    Text(
                        UiText.t(UiText.WRONG_MIN, state.wrongMin),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                onMinus = { if (state.wrongMin > 1) state.wrongMin-- },
                onPlus = { if (state.wrongMin < 99) state.wrongMin++ },
                checkboxLabel = UiText.t(UiText.WRONG_CORRECT_ADJ),
                checkboxChecked = state.wrongUseCorrectAdj,
                onCheckboxChange = { state.wrongUseCorrectAdj = it }
            )
            Spacer(Modifier.height(12.dp))

            // ---- 正確超過 X 次＋勾選「包含總錯誤次數修正」 ----
            FilterSection(
                label = UiText.t(UiText.CORRECT_FILTER),
                checked = state.correctOverOnly,
                onCheckedChange = { state.correctOverOnly = it },
                stepperContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${state.correctMin}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            UiText.t(UiText.TIMES_UNIT),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                onMinus = { if (state.correctMin > 0) state.correctMin-- },
                onPlus = { if (state.correctMin < 99) state.correctMin++ },
                checkboxLabel = UiText.t(UiText.CORRECT_WRONG_ADJ),
                checkboxChecked = state.correctUseWrongAdj,
                onCheckboxChange = { state.correctUseWrongAdj = it }
            )
            Spacer(Modifier.height(20.dp))

            // ---- 目前選擇的總單字量 ----
            Text(
                UiText.t(UiText.POOL_COUNT, pool.size),
                style = MaterialTheme.typography.titleMedium,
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

            // ---- 隨機測驗數量 ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (state.quizCount < 0) UiText.t(UiText.QUIZ_ALL)
                    else UiText.t(UiText.QUIZ_COUNT, effectiveQuiz),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                CounterStepper(
                    content = {
                        Text(
                            "$effectiveQuiz",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(48.dp)
                        )
                    },
                    onMinus = {
                        if (effectiveQuiz > 1) state.quizCount = effectiveQuiz - 1
                    },
                    onPlus = {
                        if (effectiveQuiz < pool.size) state.quizCount = effectiveQuiz + 1
                    }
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

/** 過濾項：開關＋增減器；展開時顯示「修正」勾選（勾選欄在增減器後面）。 */
@Composable
private fun FilterSection(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    stepperContent: @Composable () -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    checkboxLabel: String,
    checkboxChecked: Boolean,
    onCheckboxChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
    if (checked) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CounterStepper(content = stepperContent, onMinus = onMinus, onPlus = onPlus)
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onCheckboxChange(!checkboxChecked) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checkboxChecked,
                    onCheckedChange = onCheckboxChange
                )
                Text(
                    checkboxLabel,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** 增減器：[−] 內容 [+] */
@Composable
private fun CounterStepper(
    content: @Composable () -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMinus, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Remove,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
        content()
        IconButton(onClick = onPlus, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
