package com.llv.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.llv.app.llm.ConnectionInfo
import com.llv.app.llm.DraftError
import com.llv.app.llm.DraftException
import com.llv.app.llm.LlmCatalog
import com.llv.app.llm.LlmException
import com.llv.app.llm.LlmModel
import com.llv.app.llm.LlmProvider
import com.llv.app.llm.LlmPurpose
import com.llv.app.llm.LlmRules
import com.llv.app.llm.LlmSettings
import com.llv.app.llm.ProviderDraft
import com.llv.app.platform.nowMillis
import com.llv.app.ui.LlmText
import com.llv.app.ui.SoundOnGreen
import com.llv.app.ui.UiText
import com.llv.app.ui.icons.Add
import com.llv.app.ui.icons.ArrowDropDown
import com.llv.app.ui.icons.Delete
import com.llv.app.ui.icons.Edit
import com.llv.app.ui.icons.Icons
import kotlinx.coroutines.launch

/** 測試結果：成功（綠）或失敗（紅）。 */
private data class TestResult(val ok: Boolean, val text: String)

private fun LlmException.toResult() =
    TestResult(false, UiText.t(LlmText.error(kind)) + if (detail.isBlank()) "" else "\n$detail")

/** 出現時自動捲到看得見的位置。 */
@Composable
private fun ResultText(r: TestResult) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(r) { requester.bringIntoView() }
    Text(
        (if (r.ok) "✓ " else "✗ ") + r.text,
        color = if (r.ok) SoundOnGreen else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.bringIntoViewRequester(requester)
    )
}

/** 平板上不要拉得太寬。 */
@Composable
private fun FormColumn(padding: PaddingValues, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) { content() }
    }
}

/** LLM 設定：兩種用途各用哪個模型，以及供應商與模型清單。 */
@Composable
fun LlmSettingsScreen(llm: LlmSettings, onBack: () -> Unit, onEdit: (Long?) -> Unit, onModels: (Long) -> Unit) {
    val config = llm.config
    Scaffold(topBar = { PhonicsTopBar(UiText.t(LlmText.TITLE), onBack) }) { padding ->
        FormColumn(padding) {
            Text(
                UiText.t(LlmText.PRIVACY),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (config.models.isNotEmpty()) {
                Text(UiText.t(LlmText.PURPOSES), style = MaterialTheme.typography.titleMedium)
                LlmPurpose.entries.forEach { PurposeRow(llm, it) }
            }
            Text(UiText.t(LlmText.PROVIDERS), style = MaterialTheme.typography.titleMedium)
            if (config.providers.isEmpty()) Text(UiText.t(LlmText.NO_PROVIDER))
            config.providers.forEach { ProviderCard(llm, it, { onEdit(it.id) }, { onModels(it.id) }) }
            Button(onClick = { onEdit(null) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(UiText.t(LlmText.ADD_PROVIDER))
            }
        }
    }
}

@Composable
private fun PurposeRow(llm: LlmSettings, purpose: LlmPurpose) {
    var expanded by remember { mutableStateOf(false) }
    val config = llm.config
    val selected = config.modelFor(purpose)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(UiText.t(LlmText.purpose(purpose)), Modifier.weight(1f))
        Box(Modifier.weight(2f)) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = config.usableModels.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(selected?.name ?: UiText.t(LlmText.NOT_SELECTED), Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                config.usableModels.forEach { m ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(m.name)
                                Text(config.provider(m.providerId)?.name.orEmpty(), style = MaterialTheme.typography.bodySmall)
                            }
                        },
                        onClick = {
                            llm.update { it.select(purpose, m.id) }
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderCard(llm: LlmSettings, p: LlmProvider, onEdit: () -> Unit, onModels: () -> Unit) {
    val scope = rememberCoroutineScope()
    // 模型 id → 測試結果；null＝測試中
    val results = remember { mutableStateMapOf<Long, TestResult?>() }

    fun test(m: LlmModel) {
        results[m.id] = null
        scope.launch {
            val start = nowMillis()
            results[m.id] = try {
                val answer = llm.testModel(m).trim().take(80)
                TestResult(true, UiText.t(LlmText.MODEL_OK, ((nowMillis() - start) / 100) / 10.0, answer))
            } catch (e: LlmException) {
                e.toResult()
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                    Text(p.baseUrl, style = MaterialTheme.typography.bodySmall)
                    Text(
                        if (p.hasKey) UiText.t(LlmText.KEY_SAVED, p.keyHint) else UiText.t(LlmText.NO_KEY),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = UiText.t(LlmText.EDIT_PROVIDER))
                }
                Switch(checked = p.enabled, onCheckedChange = { on -> llm.update { it.upsertProvider(p.copy(enabled = on)) } })
            }
            HorizontalDivider()
            val models = llm.config.modelsOf(p.id)
            if (models.isEmpty()) Text(UiText.t(LlmText.NO_MODEL), style = MaterialTheme.typography.bodyMedium)
            models.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { test(m) }, enabled = !(m.id in results && results[m.id] == null)) {
                        Text(UiText.t(LlmText.TEST))
                    }
                    IconButton(onClick = { llm.update { it.removeModel(m.id) } }) {
                        Icon(Icons.Default.Delete, contentDescription = UiText.t(UiText.DELETE))
                    }
                    Switch(
                        checked = m.enabled,
                        enabled = p.enabled,
                        onCheckedChange = { on -> llm.update { it.updateModel(m.copy(enabled = on)) } }
                    )
                }
                if (m.id in results) results[m.id]?.let { ResultText(it) } ?: Text(UiText.t(LlmText.TESTING))
            }
            OutlinedButton(onClick = onModels, modifier = Modifier.fillMaxWidth()) { Text(UiText.t(LlmText.ADD_MODEL)) }
        }
    }
}

/** 新增或編輯供應商；儲存後新的供應商會接著選模型。 */
@Composable
fun LlmProviderScreen(llm: LlmSettings, id: Long?, onBack: () -> Unit, onSaved: (Long) -> Unit) {
    val old = id?.let(llm.config::provider)
    var name by rememberSaveable { mutableStateOf(old?.name.orEmpty()) }
    var url by rememberSaveable { mutableStateOf(old?.baseUrl.orEmpty()) }
    var removeKey by rememberSaveable { mutableStateOf(false) }
    // 金鑰刻意不用 rememberSaveable：不讓明文進入系統保存的畫面狀態
    var key by remember { mutableStateOf("") }
    var catalogOpen by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TestResult?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val draft = ProviderDraft(id, name, url, key, removeKey)

    fun fail(e: DraftError) { result = TestResult(false, UiText.t(LlmText.error(e))) }

    fun test() {
        focus.clearFocus() // 收起鍵盤，否則結果會被擋住
        llm.check(draft, requireName = false)?.let { return fail(it) }
        testing = true
        result = null
        scope.launch {
            result = try {
                val info: ConnectionInfo = llm.testConnection(draft)
                val keyNote = when (info.keyVerified) {
                    true -> "\n" + UiText.t(LlmText.KEY_OK)
                    false -> "\n" + UiText.t(LlmText.KEY_UNVERIFIED)
                    null -> ""
                }
                TestResult(true, UiText.t(LlmText.CONNECTED, info.models.size) + keyNote)
            } catch (e: LlmException) {
                e.toResult()
            } finally {
                testing = false
            }
        }
    }

    Scaffold(
        topBar = {
            PhonicsTopBar(UiText.t(if (old == null) LlmText.ADD_PROVIDER else LlmText.EDIT_PROVIDER), onBack) {
                if (old != null) IconButton(onClick = { deleting = true }) {
                    Icon(Icons.Default.Delete, contentDescription = UiText.t(LlmText.DELETE_PROVIDER))
                }
            }
        }
    ) { padding ->
        FormColumn(padding) {
            Box {
                OutlinedButton(onClick = { catalogOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(UiText.t(LlmText.COMMON_SERVICES), Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(catalogOpen, onDismissRequest = { catalogOpen = false }) {
                    LlmCatalog.entries.forEach { e ->
                        DropdownMenuItem(text = { Text(e.name) }, onClick = {
                            name = e.name
                            url = e.url
                            result = null
                            catalogOpen = false
                        })
                    }
                }
            }
            OutlinedTextField(
                name, { name = it }, Modifier.fillMaxWidth(),
                label = { Text(UiText.t(LlmText.NAME)) }, singleLine = true
            )
            val normalized = LlmRules.normalizeUrl(url)
            OutlinedTextField(
                url, { url = it; result = null }, Modifier.fillMaxWidth(),
                label = { Text(UiText.t(LlmText.URL)) },
                // 補上協定或 /v1 時，先讓使用者看到實際會連的位址
                supportingText = {
                    Text(if (normalized != null && normalized != url.trim()) "→ $normalized" else UiText.t(LlmText.URL_HINT))
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                singleLine = true
            )
            if (normalized != null && LlmRules.isInsecure(normalized)) {
                Text(
                    "⚠ " + UiText.t(LlmText.INSECURE),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedTextField(
                key, { key = it; result = null }, Modifier.fillMaxWidth(),
                label = { Text(UiText.t(LlmText.KEY)) },
                supportingText = {
                    Text(
                        if (old?.hasKey == true && !removeKey) UiText.t(LlmText.KEY_KEEP, old.keyHint)
                        else UiText.t(LlmText.KEY_OPTIONAL)
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                singleLine = true
            )
            if (old?.hasKey == true && key.isBlank()) {
                Row(
                    Modifier.fillMaxWidth().clickable { removeKey = !removeKey; result = null },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = removeKey, onCheckedChange = { removeKey = it; result = null })
                    Text(UiText.t(LlmText.REMOVE_KEY))
                }
            }
            OutlinedButton(onClick = ::test, enabled = !testing, modifier = Modifier.fillMaxWidth()) {
                Text(UiText.t(if (testing) LlmText.TESTING else LlmText.TEST_CONNECTION))
            }
            result?.let { ResultText(it) }
            Button(
                onClick = {
                    focus.clearFocus()
                    llm.saveProvider(draft)
                        .onSuccess(onSaved)
                        .onFailure { fail((it as? DraftException)?.error ?: throw it) }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(UiText.t(UiText.SAVE)) }
        }
    }

    if (deleting && old != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(UiText.t(LlmText.DELETE_PROVIDER)) },
            text = { Text(UiText.t(LlmText.DELETE_PROVIDER_MSG, old.name)) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = false
                    llm.deleteProvider(old.id)
                    onBack()
                }) { Text(UiText.t(UiText.DELETE)) }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text(UiText.t(UiText.CANCEL)) } }
        )
    }
}

/** 從供應商的模型清單勾選；清單讀不到或沒列出時，也可以直接輸入名稱。 */
@Composable
fun LlmModelsScreen(llm: LlmSettings, providerId: Long, onBack: () -> Unit) {
    val provider = llm.config.provider(providerId)
    if (provider == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var available by remember { mutableStateOf<List<String>?>(null) }
    var error by remember { mutableStateOf<TestResult?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(providerId) {
        try {
            available = llm.listModels(provider)
        } catch (e: LlmException) {
            error = e.toResult()
        }
    }
    val added = llm.config.modelsOf(providerId)
    val typed = query.trim()
    val names = (added.map { it.name } + available.orEmpty()).distinct()
    val shown = names.filter { it.contains(typed, ignoreCase = true) }

    fun toggle(n: String) = llm.update { c ->
        val m = c.modelsOf(providerId).firstOrNull { it.name == n }
        if (m == null) c.addModel(providerId, n) else c.removeModel(m.id)
    }

    Scaffold(topBar = {
        PhonicsTopBar(provider.name, onBack) { TextButton(onClick = onBack) { Text(UiText.t(LlmText.DONE)) } }
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(),
                label = { Text(UiText.t(LlmText.SEARCH_MODEL)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                singleLine = true
            )
            error?.let { ResultText(it) }
            if (available == null && error == null) Text(UiText.t(LlmText.LOADING))
            if (typed.isNotEmpty() && typed !in names) {
                OutlinedButton(onClick = { toggle(typed); query = "" }) { Text(UiText.t(LlmText.ADD_TYPED, typed)) }
            }
            LazyColumn(Modifier.weight(1f)) {
                items(shown, key = { it }) { n ->
                    Row(
                        Modifier.fillMaxWidth().clickable { toggle(n) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = added.any { it.name == n }, onCheckedChange = { toggle(n) })
                        Text(n)
                    }
                }
            }
        }
    }
}
