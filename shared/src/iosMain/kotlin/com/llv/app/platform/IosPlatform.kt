@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.llv.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import com.llv.app.llm.llmDefaults
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CompletableDeferred
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.preferredLanguages
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject

/** iOS 平台實作。 */
fun iosPlatform(): Platform = Platform(
    files = IosFileStorage(),
    settings = IosSettings(),
    createSpeaker = { IosSpeaker() },
    secrets = IosSecrets(),
    createHttpClient = { HttpClient(Darwin) { llmDefaults() } }
)

/** App 私有的 Application Support 目錄（不會出現在「檔案」App；會隨 iCloud / iTunes 備份）。 */
private class IosFileStorage : FileStorage {
    private val fm = NSFileManager.defaultManager

    private val dir: String by lazy {
        val url = fm.URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask).first() as NSURL
        val path = requireNotNull(url.path) { "no Application Support directory" }
        fm.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = null)
        path
    }

    private fun path(name: String) = "$dir/$name"

    override fun read(name: String): String? {
        val p = path(name)
        if (!fm.fileExistsAtPath(p)) return null
        return NSString.stringWithContentsOfFile(p, encoding = NSUTF8StringEncoding, error = null)
            ?: throw IllegalStateException("cannot read $name")
    }

    override fun write(name: String, text: String) {
        // atomically = true：先寫暫存檔再替換（與 Android AtomicFile 相同保證）
        @Suppress("CAST_NEVER_SUCCEEDS")
        val ok = (text as NSString).writeToFile(path(name), atomically = true, encoding = NSUTF8StringEncoding, error = null)
        check(ok) { "write $name failed" }
    }

    override fun backupCorrupt(name: String) {
        fm.copyItemAtPath(path(name), toPath = path("$name.corrupt-${nowMillis()}"), error = null)
    }

    override fun readSeed(): String {
        val p = requireNotNull(NSBundle.mainBundle.pathForResource("seed", ofType = "json")) { "seed.json not in app bundle" }
        return requireNotNull(NSString.stringWithContentsOfFile(p, encoding = NSUTF8StringEncoding, error = null)) {
            "cannot read seed.json"
        }
    }
}

private class IosSettings : Settings {
    private val defaults = NSUserDefaults.standardUserDefaults
    override fun getString(key: String): String? = defaults.stringForKey(key)
    override fun putString(key: String, value: String) = defaults.setObject(value, forKey = key)
    override fun getBoolean(key: String, default: Boolean): Boolean =
        if (defaults.objectForKey(key) == null) default else defaults.boolForKey(key)

    override fun putBoolean(key: String, value: Boolean) = defaults.setBool(value, forKey = key)
}

// ---------------------------------------------------------------- 備份檔（UIDocumentPicker）

@Composable
actual fun rememberBackupFiles(): BackupFiles {
    val host = LocalUIViewController.current
    return remember(host) { IosBackupFiles(host) }
}

private class IosBackupFiles(private val host: UIViewController) : BackupFiles {
    /** UIDocumentPicker 的 delegate 是 weak 參照：必須自己保留，否則選完檔案收不到回呼。 */
    private var delegate: PickerDelegate? = null

    private suspend fun pick(picker: UIDocumentPickerViewController): List<NSURL>? {
        val result = CompletableDeferred<List<NSURL>?>()
        val d = PickerDelegate { urls -> result.complete(urls) }
        delegate = d
        picker.delegate = d
        host.presentViewController(picker, animated = true, completion = null)
        return try {
            result.await()
        } finally {
            delegate = null
        }
    }

    override suspend fun export(suggestedName: String, text: String): Boolean? {
        // 先寫到暫存檔，再讓使用者選擇存放位置（「檔案」App、iCloud Drive…）
        val tmp = NSTemporaryDirectory() + suggestedName
        @Suppress("CAST_NEVER_SUCCEEDS")
        val written = (text as NSString).writeToFile(tmp, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        if (!written) return false
        val picker = UIDocumentPickerViewController(forExportingURLs = listOf(NSURL.fileURLWithPath(tmp)), asCopy = true)
        val urls = pick(picker)
        NSFileManager.defaultManager.removeItemAtPath(tmp, error = null)
        return if (urls == null) null else urls.isNotEmpty()
    }

    override suspend fun import(): String? {
        // asCopy = true：系統把檔案複製進 App 沙盒，不需要 security-scoped 存取
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText), asCopy = true)
        picker.allowsMultipleSelection = false
        val url = pick(picker)?.firstOrNull() ?: return null
        return NSString.stringWithContentsOfURL(url, encoding = NSUTF8StringEncoding, error = null)
    }
}

private class PickerDelegate(private val onDone: (List<NSURL>?) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        onDone(didPickDocumentsAtURLs.filterIsInstance<NSURL>())
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onDone(null)
    }
}

// ---------------------------------------------------------------- 時間 / 語系 / 記錄

actual fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun todayStamp(): String {
    val f = NSDateFormatter()
    f.dateFormat = "yyyyMMdd"
    f.locale = NSLocale(localeIdentifier = "en_US_POSIX")
    return f.stringFromDate(NSDate())
}

/**
 * iOS 的偏好語言是 "zh-Hant-TW"、"zh-Hans-CN"、"ja-JP"、"en-US" 這類標籤，地區可能省略（"zh-Hans"）。
 * 回傳與 Android Locale 相同的 (語言, 地區)；中文沒有地區時依文字系統推定（Hans → CN、Hant → TW）。
 */
actual fun systemLocale(): Pair<String, String> {
    val tag = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"
    val parts = tag.split('-', '_')
    val language = parts.first().lowercase()
    var region = parts.drop(1).lastOrNull { it.length == 2 && it.all(Char::isLetter) }?.uppercase().orEmpty()
    if (language == "zh") {
        val script = parts.drop(1).firstOrNull { it.length == 4 }
        if (script.equals("Hans", ignoreCase = true) && region !in setOf("CN", "SG")) region = "CN"
        if (script.equals("Hant", ignoreCase = true) && region in setOf("CN", "SG")) region = "TW"
    }
    return language to region
}

actual fun logError(tag: String, message: String, error: Throwable?) {
    println("[$tag] $message" + (error?.let { "\n${it.stackTraceToString()}" } ?: ""))
}
