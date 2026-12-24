@file:OptIn(ExperimentalForeignApi::class)

package com.llv.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.llv.app.data.Lang
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CompletableDeferred
import kotlin.concurrent.Volatile
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDefaultToSpeaker
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.AVFAudio.setActive
import platform.Foundation.NSLocale
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberSpeechInput(): SpeechInput {
    val input = remember { IosSpeechInput() }
    DisposableEffect(input) { onDispose { input.cancel() } }
    return input
}

/** iOS 內建語音辨識；語言支援時只在裝置上辨識，否則由 Apple 的服務處理。 */
internal class IosSpeechInput : SpeechInput {
    override var listening by mutableStateOf(false)
        private set
    override var partial by mutableStateOf("")
        private set

    private var engine: AVAudioEngine? = null

    /** 錄音執行緒會讀取：停頓後換成新的辨識時，聲音改送到新的 request。 */
    @Volatile
    private var request: SFSpeechAudioBufferRecognitionRequest? = null
    private var task: SFSpeechRecognitionTask? = null

    /** 每次辨識的編號：忽略已取消的辨識送來的回呼。 */
    private var session = 0
    private var stopped = false
    private var transcript = SpeechTranscript(spaced = true)

    override fun hasPermission(): Boolean =
        SFSpeechRecognizer.authorizationStatus() == SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized &&
            AVAudioSession.sharedInstance().recordPermission == AVAudioSessionRecordPermissionGranted

    override suspend fun requestPermission(): Boolean {
        // 兩個回呼都可能在背景執行緒，CompletableDeferred 可安全跨執行緒完成
        val speech = CompletableDeferred<Boolean>()
        SFSpeechRecognizer.requestAuthorization {
            speech.complete(it == SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized)
        }
        if (!speech.await()) return false
        val mic = CompletableDeferred<Boolean>()
        AVAudioSession.sharedInstance().requestRecordPermission { mic.complete(it) }
        return mic.await()
    }

    override fun start(lang: Lang, onText: (String) -> Unit, onError: (SpeechError) -> Unit) {
        cancel()
        if (!hasPermission()) return onError(SpeechError.NO_PERMISSION)
        // 不支援的語言：Objective-C 的 init 回傳 nil，Kotlin/Native 會丟出例外
        val recognizer = runCatching { SFSpeechRecognizer(locale = NSLocale(localeIdentifier = lang.ttsTag)) }.getOrNull()
            ?: return onError(SpeechError.LANGUAGE)
        if (!recognizer.available) return onError(SpeechError.UNAVAILABLE)

        val audio = AVAudioSession.sharedInstance()
        audio.setCategory(
            AVAudioSessionCategoryPlayAndRecord,
            withOptions = AVAudioSessionCategoryOptionDefaultToSpeaker,
            error = null
        )
        audio.setActive(true, error = null)

        val eng = AVAudioEngine()
        val input = eng.inputNode
        val format = input.outputFormatForBus(0u)
        // 沒有可用的麥克風（例如模擬器）時取樣率為 0，installTap 會直接當掉
        if (format.sampleRate <= 0.0) {
            restorePlayback()
            return onError(SpeechError.UNAVAILABLE)
        }
        input.installTapOnBus(0u, bufferSize = 1024u, format = format) { buffer, _ ->
            buffer?.let { request?.appendAudioPCMBuffer(it) }
        }
        engine = eng
        listening = true
        partial = ""
        stopped = false
        transcript = SpeechTranscript(lang.spaced)
        recognize(recognizer, lang, onText, onError)
        eng.prepare()
        if (!eng.startAndReturnError(null)) {
            cancel()
            onError(SpeechError.OTHER)
        }
    }

    private fun recognize(recognizer: SFSpeechRecognizer, lang: Lang, onText: (String) -> Unit, onError: (SpeechError) -> Unit) {
        val req = SFSpeechAudioBufferRecognitionRequest()
        req.shouldReportPartialResults = true
        if (recognizer.supportsOnDeviceRecognition) req.requiresOnDeviceRecognition = true
        request = req
        val startedAt = nowMillis()
        val id = ++session
        task = recognizer.recognitionTaskWithRequest(req) { result, error ->
            val text = result?.bestTranscription?.formattedString.orEmpty()
            val final = result?.isFinal() == true
            // 有這項資料表示辨識器認為一句話說完了，之後的結果可能從頭開始
            val ended = result?.speechRecognitionMetadata != null
            val code = error?.code
            dispatch_async(dispatch_get_main_queue()) {
                if (id != session) return@dispatch_async
                transcript.update(text, nowMillis(), final)
                if (ended) transcript.endUtterance()
                partial = transcript.text
                if (!final && error == null) return@dispatch_async
                // 停頓太久時系統會自行結束；還按著按鈕就接著聽。一開始就結束的不重試，避免不斷重來
                if (!stopped && nowMillis() - startedAt >= MIN_SESSION_MILLIS) {
                    transcript.endSession()
                    return@dispatch_async recognize(recognizer, lang, onText, onError)
                }
                val heard = partial
                finish()
                if (heard.isNotBlank()) return@dispatch_async onText(heard)
                if (code != null) logError("LLV/Speech", "recognition error ${error.domain} $code (${lang.ttsTag})")
                onError(SpeechError.NO_SPEECH)
            }
        }
    }

    override fun stop() {
        if (!listening) return
        stopped = true
        stopAudio()
        request?.endAudio()
    }

    override fun cancel() {
        task?.cancel()
        finish()
    }

    private fun stopAudio() {
        val e = engine ?: return
        engine = null
        e.inputNode.removeTapOnBus(0u)
        e.stop()
        restorePlayback()
    }

    /** 恢復播放模式，朗讀才會用正常音量從喇叭出聲。 */
    private fun restorePlayback() {
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, error = null)
    }

    private fun finish() {
        session++
        stopAudio()
        request = null
        task = null
        listening = false
        partial = ""
    }

    private companion object {
        const val MIN_SESSION_MILLIS = 500L
    }
}
