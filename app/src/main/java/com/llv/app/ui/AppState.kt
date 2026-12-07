package com.llv.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.platform.LocalContext
import com.llv.app.data.Lang
import com.llv.app.data.Word
import com.llv.app.data.WordRepository

/** Holds the vocabulary list in memory; every mutation is persisted to JSON. */
class AppState(context: Context) {
    private val repo = WordRepository(context)
    val words = repo.load().toMutableStateList()

    // ---- 使用者設定（SharedPreferences 持久化）----
    private val prefs = context.getSharedPreferences("llv_settings", Context.MODE_PRIVATE)

    private fun loadLang(key: String, default: Lang): Lang =
        runCatching { Lang.valueOf(prefs.getString(key, default.name)!!) }.getOrDefault(default)

    /** 首次預設：答案語言跟隨系統語言；若預設答案為英文，題目語言預設日文（避免題目未選狀態）。 */
    private val defaultTarget = UiText.systemLang()
    private val defaultPrompt = if (defaultTarget == Lang.EN) Lang.JA else Lang.EN

    /** 題目語言（預設：答案為英文時用日文，否則用英文）。 */
    private val _promptLang = mutableStateOf(loadLang("prompt_lang", defaultPrompt))
    var promptLang: Lang
        get() = _promptLang.value
        set(value) {
            _promptLang.value = value
            prefs.edit().putString("prompt_lang", value.name).apply()
        }

    /** 答案語言（首次預設跟隨系統語言，非英/日/中則英文）。 */
    private val _targetLang = mutableStateOf(loadLang("target_lang", defaultTarget))
    var targetLang: Lang
        get() = _targetLang.value
        set(value) {
            _targetLang.value = value
            prefs.edit().putString("target_lang", value.name).apply()
            // App 語系跟隨「答案語言」動態切換
            UiText.setFrom(value)
        }

    /** 語音朗讀開關（預設關閉）。 */
    private val _soundEnabled = mutableStateOf(prefs.getBoolean("sound_enabled", false))
    var soundEnabled: Boolean
        get() = _soundEnabled.value
        set(value) {
            _soundEnabled.value = value
            prefs.edit().putBoolean("sound_enabled", value).apply()
        }

    /** 是否顯示發音（KK音標/假名），預設顯示。 */
    private val _showReading = mutableStateOf(prefs.getBoolean("show_reading", true))
    var showReading: Boolean
        get() = _showReading.value
        set(value) {
            _showReading.value = value
            prefs.edit().putBoolean("show_reading", value).apply()
        }

    /** 語言圖示模式：true＝國旗圖示、false＝語系英文簡稱（避免部分地區國旗敏感問題）。 */
    private val _showFlags = mutableStateOf(prefs.getBoolean("show_flags", true))
    var showFlags: Boolean
        get() = _showFlags.value
        set(value) {
            _showFlags.value = value
            prefs.edit().putBoolean("show_flags", value).apply()
        }

    /** 系統語言為簡中（如中國/新加坡用戶）：強制使用簡稱、隱藏切換按鈕（避免國旗政治敏感爭議）。 */
    val forceCodeMode: Boolean = UiText.systemLang() == Lang.ZH_HANS

    /** 實際圖示顯示：forceCodeMode 時永遠用簡稱。 */
    val effectiveShowFlags: Boolean
        get() = _showFlags.value && !forceCodeMode

    init {
        // 啟動時讓 App 語系與已儲存的答案語言同步
        UiText.setFrom(targetLang)
    }

    fun upsert(word: Word) {
        val idx = words.indexOfFirst { it.id == word.id }
        if (idx >= 0) words[idx] = word else words.add(word)
        repo.save(words)
    }

    fun delete(id: Long) {
        words.removeAll { it.id == id }
        repo.save(words)
    }

    fun nextId(): Long = (words.maxOfOrNull { it.id } ?: 0L) + 1L
}

@Composable
fun rememberAppState(): AppState {
    val context = LocalContext.current
    return remember { AppState(context) }
}
