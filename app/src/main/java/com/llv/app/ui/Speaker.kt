package com.llv.app.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.llv.app.data.Lang

/**
 * 全 App 共用的單一 TextToSpeech（由 ViewModel 持有，畫面切換不重建）。
 * - 初始化完成前的朗讀請求先排隊，完成後依序念出。
 * - 初始化時檢查每種語言的語音是否已安裝；缺少的語言不念（不再用英文語音硬念日文/中文），
 *   並透過 [missing] 讓畫面提示使用者下載語音。
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = ArrayList<Triple<Lang, String, Boolean>>()
    private var utterance = 0

    /** 裝置缺少語音資料的語言（初始化完成後才有值）。 */
    var missing: Set<Lang> by mutableStateOf(emptySet())
        private set

    /** TTS 引擎整個無法使用。 */
    var engineFailed: Boolean by mutableStateOf(false)
        private set

    /** 預先初始化（例如開啟音效時），讓第一次朗讀不延遲。 */
    fun warmUp() {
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
            runCatching { t.isLanguageAvailable(lang.ttsLocale) < TextToSpeech.LANG_AVAILABLE }
                .getOrDefault(true)
        }
        ready = true
        pending.forEach { (lang, text, flush) -> speakNow(t, lang, text, flush) }
        pending.clear()
    }

    /** @param flush true＝打斷目前朗讀；false＝排在後面。 */
    fun speak(lang: Lang, text: String, flush: Boolean = true) {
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
        t.language = lang.ttsLocale
        t.speak(
            text,
            if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
            null,
            "llv-${utterance++}"
        )
    }

    fun stop() {
        pending.clear()
        tts?.stop()
    }

    fun shutdown() {
        pending.clear()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
