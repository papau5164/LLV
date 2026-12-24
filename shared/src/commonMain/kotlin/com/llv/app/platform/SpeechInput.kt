package com.llv.app.platform

import androidx.compose.runtime.Composable
import com.llv.app.data.Lang

enum class SpeechError {
    NO_PERMISSION,

    /** 裝置沒有語音辨識功能。 */
    UNAVAILABLE,

    /** 這個語言無法辨識。 */
    LANGUAGE,

    /** 沒聽到說話。 */
    NO_SPEECH, NETWORK, OTHER
}

/**
 * 手機內建的語音辨識（Android：SpeechRecognizer；iOS：SFSpeechRecognizer）。
 * 所有方法都要在主執行緒呼叫；[listening] / [partial] 是 Compose 可觀察的狀態。
 */
interface SpeechInput {
    /** 正在聽，或已放開按鈕但還在等結果。 */
    val listening: Boolean

    /** 這次按住期間目前聽到的全部內容（含停頓前的句子）。 */
    val partial: String

    fun hasPermission(): Boolean
    suspend fun requestPermission(): Boolean

    /** 開始聽，中途停頓也會繼續聽到 [stop] 為止；結束時 [onText] 與 [onError] 恰好呼叫其中一個（[cancel] 後都不呼叫）。 */
    fun start(lang: Lang, onText: (String) -> Unit, onError: (SpeechError) -> Unit)

    /** 說完了：停止收音並等待結果。 */
    fun stop()
    fun cancel()
}

/** 取得目前畫面用的語音辨識；離開畫面時自動釋放。 */
@Composable
expect fun rememberSpeechInput(): SpeechInput
