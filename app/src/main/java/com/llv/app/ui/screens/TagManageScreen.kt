package com.llv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.data.Tag
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText

/** 標籤管理：新增/編輯/刪除標籤（多語系名稱）。刪除只解除關聯，單字保留。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagManageScreen(
    state: AppState,
    onBack: () -> Unit
) {
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Tag?>(null) }
    var deleting by remember { mutableStateOf<Tag?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(UiText.t(UiText.TAG_MANAGE)) },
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
            if (state.tags.isEmpty()) {
                Text(
                    UiText.t(UiText.TAG_EMPTY),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(state.tags, key = { it.id }) { tag ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tag.name(UiText.current),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    // 其他語言名稱（小字）
                                    val others = Lang.entries
                                        .map { tag.names[it].orEmpty() }
                                        .filter { it.isNotBlank() }
                                        .distinct()
                                    if (others.size > 1) {
                                        Text(
                                            others.joinToString(" / "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { editing = tag }) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = UiText.t(UiText.EDIT_TAG)
                                    )
                                }
                                IconButton(onClick = { deleting = tag }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = UiText.t(UiText.DELETE)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { adding = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(UiText.t(UiText.ADD_TAG))
            }
        }
    }

    // 新增/編輯对话框：各語言名稱欄位（動態生成）
    if (adding || editing != null) {
        TagEditDialog(
            tag = editing,
            onDismiss = { adding = false; editing = null },
            onSave = { names ->
                val id = editing?.id ?: state.nextTagId()
                state.upsertTag(Tag(id, names, editing?.builtIn ?: false))
                adding = false
                editing = null
            }
        )
    }

    // 刪除確認：顯示將影響幾個單字
    deleting?.let { tag ->
        val affected = state.words.count { tag.id in it.tags }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(UiText.t(UiText.DELETE_TAG)) },
            text = {
                Text(
                    "${tag.name(UiText.current)}\n" + UiText.t(UiText.TAG_UNLINK, affected)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.deleteTag(tag.id)
                    deleting = null
                }) { Text(UiText.t(UiText.DELETE)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(UiText.t(UiText.CANCEL))
                }
            }
        )
    }
}

/** 標籤編輯对话框：每個語言一個名稱欄位（至少填一種才可儲存）。 */
@Composable
private fun TagEditDialog(
    tag: Tag?,
    onDismiss: () -> Unit,
    onSave: (Map<Lang, String>) -> Unit
) {
    val nameStates = remember {
        Lang.entries.associateWith { mutableStateOf(tag?.names?.get(it).orEmpty()) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.t(if (tag == null) UiText.ADD_TAG else UiText.EDIT_TAG)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Lang.entries.forEach { lang ->
                    OutlinedTextField(
                        value = nameStates.getValue(lang).value,
                        onValueChange = { nameStates.getValue(lang).value = it },
                        label = { Text(UiText.langLabel(lang)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val names = Lang.entries
                    .map { it to nameStates.getValue(it).value.trim() }
                    .filter { it.second.isNotBlank() }
                    .toMap()
                if (names.isNotEmpty()) onSave(names)
            }) { Text(UiText.t(UiText.SAVE)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.t(UiText.CANCEL)) }
        }
    )
}
