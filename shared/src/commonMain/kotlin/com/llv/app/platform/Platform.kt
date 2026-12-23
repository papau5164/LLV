package com.llv.app.platform

import androidx.compose.runtime.Composable
import com.llv.app.data.Lang
import io.ktor.client.HttpClient

/**
 * 平台相關功能的介面：共用程式（資料邏輯、畫面）只依賴這裡，
 * Android（androidMain）與 iOS（iosMain）各自實作。
 */
class Platform(
    val files: FileStorage,
    val settings: Settings,
    /** 朗讀引擎（由 ViewModel 持有；第一次用到才建立）。 */
    val createSpeaker: () -> Speaker,
    /** 加密儲存（API 金鑰）。 */
    val secrets: SecretStore,
    /** 網路連線（Android：OkHttp；iOS：NSURLSession）；只用來連使用者設定的 LLM。 */
    val createHttpClient: () -> HttpClient
)

/** App 私有目錄裡的 JSON 檔（words / tags / stats）＋內建種子。 */
interface FileStorage {
    /** 讀取檔案；不存在時回傳 null。 */
    fun read(name: String): String?

    /** 原子寫入：先寫暫存檔再替換，寫到一半當機也不會毀損原檔。 */
    fun write(name: String, text: String)

    /** 把讀不懂的檔案另存為 name.corrupt-時間戳（保留給使用者 / 除錯）。 */
    fun backupCorrupt(name: String)

    /** 內建種子 seed.json（Android：assets；iOS：App bundle）。 */
    fun readSeed(): String
}

/** 機密資料的加密儲存（Android：Keystore；iOS：Keychain）。 */
interface SecretStore {
    /** 沒有或無法解密時回傳 null。 */
    fun get(name: String): String?

    /** 儲存失敗時回傳 false（不可改存明文）。 */
    fun put(name: String, value: String): Boolean
    fun remove(name: String)
}

/** 使用者設定（Android：SharedPreferences；iOS：NSUserDefaults）。 */
interface Settings {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
}

/**
 * 朗讀（Android：TextToSpeech；iOS：AVSpeechSynthesizer）。
 * [missing] / [engineFailed] 必須是 Compose 可觀察的狀態（mutableStateOf）。
 */
interface Speaker {
    /** 裝置缺少語音資料的語言（初始化完成後才有值）。 */
    val missing: Set<Lang>

    /** 朗讀引擎整個無法使用。 */
    val engineFailed: Boolean

    /** 是否有「下載語音」的系統畫面可以開（iOS 沒有，只能顯示說明）。 */
    val canInstallVoices: Boolean

    fun installVoices()

    /** 預先初始化，讓第一次朗讀不延遲。 */
    fun warmUp()

    /** @param flush true＝打斷目前朗讀；false＝排在後面。 */
    fun speak(lang: Lang, text: String, flush: Boolean = true)

    fun stop()
    fun shutdown()
}

/** 備份檔的匯出 / 匯入（系統的檔案選擇畫面）。 */
interface BackupFiles {
    /** 讓使用者選位置存檔。true＝成功、false＝失敗、null＝使用者取消。 */
    suspend fun export(suggestedName: String, text: String): Boolean?

    /** 讓使用者選檔案讀入；取消或讀取失敗回傳 null。 */
    suspend fun import(): String?
}

/** 取得目前畫面可用的備份檔選擇器。 */
@Composable
expect fun rememberBackupFiles(): BackupFiles

/** 現在時間（epoch 毫秒）。 */
expect fun nowMillis(): Long

/** 今天日期 yyyyMMdd（本地時區；備份檔名用）。 */
expect fun todayStamp(): String

/** 系統語言（ISO 639，例如 "zh"）與地區（例如 "TW"；可能是空字串）。 */
expect fun systemLocale(): Pair<String, String>

/** 錯誤記錄（Android：Logcat；iOS：主控台）。 */
expect fun logError(tag: String, message: String, error: Throwable? = null)
