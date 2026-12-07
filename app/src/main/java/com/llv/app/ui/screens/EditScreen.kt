package com.llv.app.ui.screens

import androidx.compose.foundation.layout.Column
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
import com.llv.app.data.Word
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    state: AppState,
    wordId: Long,
    onBack: () -> Unit
) {
    val existing = state.words.find { it.id == wordId }
    val isNew = existing == null

    var en by remember { mutableStateOf(existing?.en ?: "") }
    var phonetic by remember { mutableStateOf(existing?.phonetic ?: "") }
    var ja by remember { mutableStateOf(existing?.ja ?: "") }
    var jaKana by remember { mutableStateOf(existing?.jaKana ?: "") }
    var zh by remember { mutableStateOf(existing?.zh ?: "") }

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
            OutlinedTextField(
                value = en,
                onValueChange = { en = it },
                label = { Text(UiText.t(UiText.LABEL_EN)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = phonetic,
                onValueChange = { phonetic = it },
                label = { Text(UiText.t(UiText.LABEL_PHONETIC)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = ja,
                onValueChange = { ja = it },
                label = { Text(UiText.t(UiText.LABEL_JA)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = jaKana,
                onValueChange = { jaKana = it },
                label = { Text(UiText.t(UiText.LABEL_KANA)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = zh,
                onValueChange = { zh = it },
                label = { Text(UiText.t(UiText.LABEL_ZH)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (en.isNotBlank() && ja.isNotBlank() && zh.isNotBlank()) {
                        state.upsert(
                            Word(
                                id = if (isNew) state.nextId() else wordId,
                                en = en.trim(),
                                phonetic = phonetic.trim(),
                                ja = ja.trim(),
                                jaKana = jaKana.trim(),
                                zh = zh.trim()
                            )
                        )
                        onBack()
                    }
                },
                enabled = en.isNotBlank() && ja.isNotBlank() && zh.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(UiText.t(UiText.SAVE))
            }
        }
    }
}
