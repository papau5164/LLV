package com.llv.app.platform

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.llv.app.data.Lang
import kotlinx.coroutines.CompletableDeferred

@Composable
actual fun rememberSpeechInput(): SpeechInput {
    val context = LocalContext.current.applicationContext
    val input = remember { AndroidSpeechInput(context) }
    input.permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        input.onPermission(it)
    }
    DisposableEffect(input) { onDispose { input.cancel() } }
    return input
}

/**
 * Android 13 以上優先用裝置端辨識（語音不離開手機）；該語言沒有裝置端模型時改用系統預設服務。
 */
internal class AndroidSpeechInput(private val context: Context) : SpeechInput {
    override var listening by mutableStateOf(false)
        private set
    override var partial by mutableStateOf("")
        private set

    var permissionLauncher: ManagedActivityResultLauncher<String, Boolean>? = null
    private var pendingPermission: CompletableDeferred<Boolean>? = null

    private var recognizer: SpeechRecognizer? = null

    /** 每次辨識的編號：忽略已取消或已換掉的辨識器送來的回呼。 */
    private var session = 0
    private var stopped = false
    private var transcript = SpeechTranscript(spaced = true)

    override fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override suspend fun requestPermission(): Boolean {
        if (hasPermission()) return true
        val launcher = permissionLauncher ?: return false
        val d = CompletableDeferred<Boolean>()
        pendingPermission = d
        launcher.launch(Manifest.permission.RECORD_AUDIO)
        return d.await()
    }

    fun onPermission(granted: Boolean) {
        pendingPermission?.complete(granted)
        pendingPermission = null
    }

    override fun start(lang: Lang, onText: (String) -> Unit, onError: (SpeechError) -> Unit) {
        cancel()
        if (!hasPermission()) return onError(SpeechError.NO_PERMISSION)
        val onDevice = lang !in noOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        if (!onDevice && !SpeechRecognizer.isRecognitionAvailable(context)) return onError(SpeechError.UNAVAILABLE)
        listening = true
        partial = ""
        stopped = false
        transcript = SpeechTranscript(lang.spaced)
        launch(lang, onDevice, onText, onError)
    }

    private fun launch(lang: Lang, onDevice: Boolean, onText: (String) -> Unit, onError: (SpeechError) -> Unit) {
        val id = ++session
        val r = if (onDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        recognizer = r
        val intent = recognizeIntent(lang)
        var startedAt = nowMillis()

        /** 停頓太久時系統會自行結束；還按著按鈕就接著聽。一開始就結束的不重試，避免不斷重來。 */
        fun resume(): Boolean {
            if (stopped || nowMillis() - startedAt < MIN_SESSION_MILLIS) return false
            transcript.endSession()
            startedAt = nowMillis()
            r.startListening(intent)
            return true
        }
        r.setRecognitionListener(object : RecognitionListener {
            override fun onPartialResults(b: Bundle?) {
                if (id == session) hear(b, final = false)
            }

            override fun onResults(b: Bundle?) {
                if (id != session) return
                // 有些服務最後結果是空的，會保留先前的部分內容
                hear(b, final = true)
                if (resume()) return
                val text = partial
                finish()
                if (text.isBlank()) onError(SpeechError.NO_SPEECH) else onText(text)
            }

            override fun onError(code: Int) {
                if (id != session) return
                if (onDevice && code in LANGUAGE_ERRORS) {
                    noOnDevice += lang
                    // 還按著按鈕就改用系統預設服務繼續聽
                    if (!stopped && SpeechRecognizer.isRecognitionAvailable(context)) {
                        r.destroy()
                        launch(lang, onDevice = false, onText, onError)
                        return
                    }
                }
                if (code in SILENCE_ERRORS && resume()) return
                val heard = partial
                finish()
                if (heard.isBlank() || code !in SILENCE_ERRORS) logError("LLV/Speech", "recognition error $code (onDevice=$onDevice, ${lang.ttsTag})")
                if (heard.isNotBlank()) return onText(heard) // 已聽到的內容不丟掉
                onError(
                    when (code) {
                        in LANGUAGE_ERRORS -> SpeechError.LANGUAGE
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        SpeechRecognizer.ERROR_CLIENT -> SpeechError.NO_SPEECH
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechError.NETWORK
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechError.NO_PERMISSION
                        else -> SpeechError.OTHER
                    }
                )
            }

            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        r.startListening(intent)
    }

    private fun hear(b: Bundle?, final: Boolean) {
        transcript.update(b.text().orEmpty(), nowMillis(), final)
        partial = transcript.text
    }

    private fun recognizeIntent(lang: Lang): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.ttsTag)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            // 按住期間停頓思考時不要太快結束（部分服務不支援，會忽略）
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)

    private fun Bundle?.text(): String? =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }

    override fun stop() {
        stopped = true
        if (listening) recognizer?.stopListening()
    }

    override fun cancel() {
        recognizer?.cancel()
        finish()
    }

    private fun finish() {
        session++
        recognizer?.destroy()
        recognizer = null
        listening = false
        partial = ""
    }

    private companion object {
        const val MIN_SESSION_MILLIS = 500L

        /** 沒聽到或聽不出內容，不是真的故障。 */
        val SILENCE_ERRORS = setOf(SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT)

        /** ERROR_LANGUAGE_NOT_SUPPORTED、ERROR_LANGUAGE_UNAVAILABLE、ERROR_CANNOT_CHECK_SUPPORT（API 31–33 加入）。 */
        val LANGUAGE_ERRORS = 12..14

        /** 已知沒有裝置端模型的語言，下次直接用系統預設服務。 */
        val noOnDevice = HashSet<Lang>()
    }
}
