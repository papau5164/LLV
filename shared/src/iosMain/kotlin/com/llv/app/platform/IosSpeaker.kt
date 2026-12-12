@file:OptIn(ExperimentalForeignApi::class)

package com.llv.app.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.llv.app.data.Lang
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance

/**
 * iOS 朗讀：AVSpeechSynthesizer（系統內建，日文 / 英文 / 中文語音一般都有）。
 * 缺少某語言語音時不念，並透過 [missing] 讓畫面提示（iOS 沒有可直接開啟的下載畫面，
 * 使用者需到「設定 → 輔助使用 → 朗讀內容 → 聲音」下載）。
 */
internal class IosSpeaker : Speaker {
    private var synth: AVSpeechSynthesizer? = null

    override var missing: Set<Lang> by mutableStateOf(emptySet())
        private set

    override val engineFailed: Boolean get() = false
    override val canInstallVoices: Boolean get() = false
    override fun installVoices() {}

    override fun warmUp() {
        if (synth != null) return
        // 播放類別：靜音開關打開時也會念（背單字時聽發音是主要功能）
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, error = null)
        synth = AVSpeechSynthesizer()
        missing = Lang.entries.filterTo(HashSet()) { AVSpeechSynthesisVoice.voiceWithLanguage(it.ttsTag) == null }
    }

    override fun speak(lang: Lang, text: String, flush: Boolean) {
        if (text.isBlank()) return
        warmUp()
        val s = synth ?: return
        if (flush) s.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        val voice = AVSpeechSynthesisVoice.voiceWithLanguage(lang.ttsTag) ?: return
        val u = AVSpeechUtterance(string = text)
        u.voice = voice
        s.speakUtterance(u)
    }

    override fun stop() {
        synth?.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }

    override fun shutdown() {
        stop()
        synth = null
    }
}
