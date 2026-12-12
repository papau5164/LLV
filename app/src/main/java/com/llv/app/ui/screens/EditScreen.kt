package com.llv.app.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.data.Word
import com.llv.app.data.WordForm
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(
    state: AppState,
    wordId: Long,
    onBack: () -> Unit
) {
    val existing = state.wordById(wordId)
    val isNew = existing == null

    // 動態欄位：每個語言自動產生一組「單字＋讀音」（由 Lang 中繼資料驅動，新增語言不必改這裡）
    val textStates = remember { Lang.entries.associateWith { mutableStateOf(existing?.text(it) ?: "") } }
    val readingStates = remember { Lang.entries.associateWith { mutableStateOf(existing?.reading(it) ?: "") } }
    // 標籤多選（題組歸屬）
    val tagSel = remember { mutableStateOf(existing?.tags ?: emptySet<Long>()) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(UiText.t(if (isNew) UiText.ADD_WORD else UiText.EDIT_WORD)) },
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
        ) {
            Lang.entries.forEach { lang ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = textStates.getValue(lang).value,
                        onValueChange = { textStates.getValue(lang).value = it },
                        label = { Text(UiText.langLabel(lang)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = readingStates.getValue(lang).value,
                        onValueChange = { readingStates.getValue(lang).value = it },
                        label = { Text(UiText.readingName(lang)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // 標籤多選（有標籤時才顯示）
            if (state.tags.isNotEmpty()) {
                Text(
                    UiText.t(UiText.TAGS),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.tags.forEach { tag ->
                        TagChip(
                            label = tag.name(UiText.current),
                            selected = tag.id in tagSel.value,
                            onClick = {
                                tagSel.value =
                                    if (tag.id in tagSel.value) tagSel.value - tag.id
                                    else tagSel.value + tag.id
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            // 沒有標籤的單字不會進題庫：提醒（不阻擋儲存）
            if (tagSel.value.isEmpty()) {
                Text(
                    UiText.t(UiText.UNTAGGED_WARNING),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    // 只存入有內容的語言表單
                    val forms = Lang.entries
                        .map { it to WordForm(textStates.getValue(it).value.trim(), readingStates.getValue(it).value.trim()) }
                        .filter { it.second.text.isNotBlank() || it.second.reading.isNotBlank() }
                        .toMap()
                    state.upsert(
                        Word(
                            id = if (isNew) state.nextId() else wordId,
                            forms = forms,
                            tags = tagSel.value
                        )
                    )
                    onBack()
                },
                enabled = Lang.entries.any { textStates.getValue(it).value.isNotBlank() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(UiText.t(UiText.SAVE))
            }
        }
    }
}
