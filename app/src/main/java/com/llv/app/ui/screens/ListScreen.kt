package com.llv.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.llv.app.data.Lang
import com.llv.app.data.StoreState
import com.llv.app.data.Word
import com.llv.app.data.WordStats
import com.llv.app.ui.AppState
import com.llv.app.ui.UiText
import com.llv.app.ui.icon
import com.llv.app.ui.iconColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    state: AppState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onManageTags: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Word?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<StoreState?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // 動態搜尋：遍歷所有語言的文字、讀音＋標籤名稱（所有語系版本）
    // derivedStateOf：只有 query / 單字 / 標籤變動時才重算，其他重繪不重跑
    val filtered by remember {
        derivedStateOf {
            val q = query.trim()
            if (q.isEmpty()) state.words.toList()
            else state.words.filter { w ->
                Lang.entries.any { l ->
                    w.text(l).contains(q, ignoreCase = true) ||
                        w.reading(l).contains(q, ignoreCase = true)
                } || w.tags.any { id ->
                    state.tag(id)?.names.orEmpty().values.any { it.contains(q, ignoreCase = true) }
                }
            }
        }
    }

    // 備份：匯出（建立檔案）／匯入（開啟檔案 → 確認 → 取代）
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            val ok = state.exportBackup(uri)
            snackbar.showSnackbar(UiText.t(if (ok) UiText.EXPORT_DONE else UiText.EXPORT_FAILED))
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            val parsed = state.readBackup(uri)
            if (parsed == null) snackbar.showSnackbar(UiText.t(UiText.IMPORT_FAILED))
            else pendingImport = parsed
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(UiText.t(UiText.LIST_TITLE, filtered.size)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = UiText.t(UiText.BACK)
                        )
                    }
                },
                actions = {
                    // 標籤管理入口（與首頁一致）
                    IconButton(onClick = onManageTags) {
                        Icon(
                            Icons.AutoMirrored.Filled.Label,
                            contentDescription = UiText.t(UiText.TAG_MANAGE)
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = UiText.t(UiText.MORE))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(UiText.t(UiText.EXPORT_BACKUP)) },
                                leadingIcon = { Icon(Icons.Default.Upload, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    val date = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                    exportLauncher.launch("llv-backup-$date.json")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(UiText.t(UiText.IMPORT_BACKUP)) },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = UiText.t(UiText.ADD))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = UiText.t(UiText.SEARCH)) },
                placeholder = { Text(UiText.t(UiText.SEARCH_HINT)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { word ->
                    WordCard(
                        word = word,
                        showFlags = state.effectiveShowFlags,
                        tagNames = state.tagNamesOf(word),
                        stats = state.totalStatsOf(word.id),
                        onEdit = { onEdit(word.id) },
                        onDelete = { deleting = word }
                    )
                }
            }
        }
    }

    pendingImport?.let { imp ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(UiText.t(UiText.IMPORT_CONFIRM_TITLE)) },
            text = {
                Text(UiText.t(UiText.IMPORT_CONFIRM_MSG, imp.words.words.size, imp.tags.tags.size))
            },
            confirmButton = {
                TextButton(onClick = {
                    state.applyBackup(imp)
                    pendingImport = null
                    scope.launch { snackbar.showSnackbar(UiText.t(UiText.IMPORT_DONE)) }
                }) { Text(UiText.t(UiText.CONFIRM)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text(UiText.t(UiText.CANCEL)) }
            }
        )
    }

    deleting?.let { word ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(UiText.t(UiText.CONFIRM_DELETE)) },
            text = {
                Text(
                    Lang.entries.filter { word.hasText(it) }
                        .joinToString(" / ") { word.display(it) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.delete(word.id)
                    deleting = null
                }) { Text(UiText.t(UiText.DELETE)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(UiText.t(UiText.CANCEL)) }
            }
        )
    }
}

@Composable
private fun WordCard(
    word: Word,
    showFlags: Boolean,
    tagNames: List<String>,
    stats: WordStats,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    // 動態列：每個有資料的語言顯示一行（第一行較粗）
    val langs = Lang.entries.filter { word.hasText(it) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                langs.forEachIndexed { i, lang ->
                    Text(
                        iconLabel(lang, showFlags, word.display(lang)),
                        style = if (i == 0) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.bodyMedium
                        }
                    )
                }
                // 所屬標籤＋答題統計（小字）
                if (tagNames.isNotEmpty() || stats.total > 0) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (tagNames.isNotEmpty()) {
                            Text(
                                tagNames.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (stats.total > 0) {
                            if (tagNames.isNotEmpty()) Spacer(Modifier.width(8.dp))
                            Text(
                                "😄 ${stats.correct}  😓 ${stats.wrong}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = UiText.t(UiText.EDIT))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = UiText.t(UiText.DELETE))
            }
        }
    }
}

/** 圖示＋文字：圖示部分依模式 coloring（簡稱模式用主題 error 紅）。 */
@Composable
private fun iconLabel(lang: Lang, showFlags: Boolean, rest: String): AnnotatedString {
    val color = lang.iconColor(showFlags)
    return buildAnnotatedString {
        withStyle(SpanStyle(color = color)) {
            append("${lang.icon(showFlags)} ")
        }
        append(rest)
    }
}
