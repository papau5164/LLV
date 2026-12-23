package com.llv.app.platform

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.llv.app.llm.llmDefaults
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Android 平台實作（請傳 applicationContext 或任何 Context，內部只保留 applicationContext）。 */
fun androidPlatform(context: Context): Platform {
    val app = context.applicationContext
    return Platform(
        files = AndroidFileStorage(app),
        settings = AndroidSettings(app),
        createSpeaker = { AndroidSpeaker(app) },
        secrets = AndroidSecrets(app),
        createHttpClient = { HttpClient(OkHttp) { llmDefaults() } }
    )
}

/** 內部儲存（filesDir）：AtomicFile 先寫暫存檔再替換。 */
private class AndroidFileStorage(private val app: Context) : FileStorage {
    private val dir = app.filesDir

    private fun atomic(name: String) = AtomicFile(File(dir, name))

    override fun read(name: String): String? {
        val f = atomic(name)
        if (!f.baseFile.exists()) return null
        return f.readFully().toString(Charsets.UTF_8)
    }

    override fun write(name: String, text: String) {
        val f = atomic(name)
        val out = f.startWrite()
        try {
            out.write(text.toByteArray(Charsets.UTF_8))
            f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out)
            throw e
        }
    }

    override fun backupCorrupt(name: String) {
        File(dir, name).copyTo(File(dir, "$name.corrupt-${System.currentTimeMillis()}"))
    }

    override fun readSeed(): String =
        app.assets.open("seed.json").use { it.readBytes().toString(Charsets.UTF_8) }
}

private class AndroidSettings(app: Context) : Settings {
    private val prefs = app.getSharedPreferences("llv_settings", Context.MODE_PRIVATE)
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    override fun getBoolean(key: String, default: Boolean) = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
}

/** 備份檔：Storage Access Framework（建立檔案 / 開啟檔案）。 */
@Composable
actual fun rememberBackupFiles(): BackupFiles {
    val context = LocalContext.current.applicationContext
    val files = remember { AndroidBackupFiles(context) }
    files.exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> files.pendingExport?.complete(uri) }
    files.importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> files.pendingImport?.complete(uri) }
    return files
}

private class AndroidBackupFiles(private val app: Context) : BackupFiles {
    lateinit var exportLauncher: androidx.activity.result.ActivityResultLauncher<String>
    lateinit var importLauncher: androidx.activity.result.ActivityResultLauncher<Array<String>>
    var pendingExport: CompletableDeferred<android.net.Uri?>? = null
    var pendingImport: CompletableDeferred<android.net.Uri?>? = null

    override suspend fun export(suggestedName: String, text: String): Boolean? {
        val wait = CompletableDeferred<android.net.Uri?>().also { pendingExport = it }
        exportLauncher.launch(suggestedName)
        val uri = wait.await() ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }.isSuccess
        }
    }

    override suspend fun import(): String? {
        val wait = CompletableDeferred<android.net.Uri?>().also { pendingImport = it }
        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        val uri = wait.await() ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
            }.getOrNull()
        }
    }
}

actual fun nowMillis(): Long = System.currentTimeMillis()

actual fun todayStamp(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

actual fun systemLocale(): Pair<String, String> {
    val loc = Locale.getDefault()
    return loc.language to loc.country
}

actual fun logError(tag: String, message: String, error: Throwable?) {
    Log.e(tag, message, error)
}
