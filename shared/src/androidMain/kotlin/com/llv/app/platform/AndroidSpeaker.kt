package com.llv.app.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.llv.app.data.Lang

/**
 * Android 朗讀：全 App 共用的單一 TextToSpeech（由 ViewModel 持有，畫面切換不重建）。
 * - 初始化完成前的朗讀請求先排隊，完成後依序念出。
 * - 初始化時檢查每種語言的語音是否已安裝；缺少的語言不念（不再用英文語音硬念日文/中文），
 *   並透過 [missing] 讓畫面提示使用者下載語音。
 */
internal class AndroidSpeaker(context: Context) : Speaker, TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = ArrayList<Triple<Lang, String, Boolean>>()
    private var utterance = 0

    override var missing: Set<Lang> by mutableStateOf(emptySet())
        private set

    override var engineFailed: Boolean by mutableStateOf(false)
        private set

    override val canInstallVoices: Boolean get() = true

    /** 開啟系統的「安裝語音資料」畫面。 */
    override fun installVoices() {
        try {
            appContext.startActivity(
                Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: ActivityNotFoundException) {
            // 裝置沒有可處理的語音安裝畫面：忽略
        }
    }

    override fun warmUp() {
        if (tts == null) tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            engineFailed = true
            missing = Lang.entries.toSet()
            pending.clear()
            return
        }
        missing = Lang.entries.filterTo(HashSet()) { lang ->
            runCatching { t.isLanguageAvailable(lang.locale) < TextToSpeech.LANG_AVAILABLE }
                .getOrDefault(true)
        }
        ready = true
        pending.forEach { (lang, text, flush) -> speakNow(t, lang, text, flush) }
        pending.clear()
    }

    override fun speak(lang: Lang, text: String, flush: Boolean) {
        if (text.isBlank()) return
        warmUp()
        val t = tts
        if (!ready || t == null) {
            if (flush) pending.clear()
            pending += Triple(lang, text, flush)
            return
        }
        speakNow(t, lang, text, flush)
    }

    private fun speakNow(t: TextToSpeech, lang: Lang, text: String, flush: Boolean) {
        if (lang in missing) {
            if (flush) t.stop()
            return
        }
        t.language = lang.locale
        t.speak(
            text,
            if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
            null,
            "llv-${utterance++}"
        )
    }

    override fun stop() {
        pending.clear()
        tts?.stop()
    }

    override fun shutdown() {
        pending.clear()
        tts?.shutdown()
        tts = null
        ready = false
    }
}

private val Lang.locale: Locale get() = Locale.forLanguageTag(ttsTag)
