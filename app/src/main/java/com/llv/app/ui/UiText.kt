package com.llv.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.llv.app.data.Lang
import java.util.Locale

/** 三語文字（英/日/中-繁體）。 */
data class Tri(val en: String, val ja: String, val zh: String) {
    fun of(lang: Lang) = when (lang) {
        Lang.EN -> en
        Lang.JA -> ja
        Lang.ZH -> zh
    }
}

/**
 * App 語系：預設跟隨系統語言，之後跟隨使用者點擊選擇的「答案語言」動態切換。
 * 注意：日文漢字不受繁體中文轉換影響。
 */
object UiText {
    var current: Lang by mutableStateOf(systemLang())
        private set

    fun setFrom(lang: Lang) {
        current = lang
    }

    /** 系統語偵測：ja → 日文、zh → 繁中、其餘 → 英文。 */
    fun systemLang(): Lang = when (Locale.getDefault().language) {
        "ja" -> Lang.JA
        "zh" -> Lang.ZH
        else -> Lang.EN
    }

    fun t(tri: Tri) = tri.of(current)
    fun t(tri: Tri, vararg args: Any) = String.format(t(tri), *args)

    /** 語言名稱也隨 App 語系顯示。 */
    fun langLabel(lang: Lang) = when (lang) {
        Lang.EN -> t(LANG_EN)
        Lang.JA -> t(LANG_JA)
        Lang.ZH -> t(LANG_ZH)
    }

    // ---- 語言名稱 ----
    val LANG_EN = Tri("English", "英語", "英文")
    val LANG_JA = Tri("Japanese", "日本語", "日文")
    val LANG_ZH = Tri("Chinese", "中国語", "中文")

    // ---- Home ----
    val WORD_COUNT = Tri("%1\$d words", "%1\$d語", "目前單字數：%1\$d 個")
    val PROMPT_LABEL = Tri("Test language (language being learned)", "テストの言語（学習中の言語）", "測驗語言（學習的語言）")
    val TARGET_LABEL = Tri("Answer language (your native / system language)", "解答の言語（母語/システム言語）", "答案語言（您的母語/系統語言）")
    val START_STUDY = Tri("Start studying (%1\$s → %2\$s)", "単語を覚える（%1\$s → %2\$s）", "開始背單字（%1\$s → %2\$s）")
    val WORD_LIST = Tri("Word list / edit", "単語一覧 / 編集", "單字列表 / 編輯")

    // ---- Study ----
    val STUDY_TITLE = Tri("Studying: %1\$s → %2\$s", "単語学習：%1\$s → %2\$s", "背單字：%1\$s → %2\$s")
    val BACK = Tri("Back", "戻る", "返回")
    val NO_WORDS = Tri("No words yet. Add some in the word list.", "単語がありません。単語一覧から追加してください。", "沒有單字，請先到單字列表新增。")
    val FINISHED = Tri("🎉 Done!", "🎉 完了！", "🎉 完成！")
    val SCORE = Tri("Correct: %1\$d / %2\$d", "正解：%1\$d / %2\$d", "答對 %1\$d / %2\$d")
    val NEED_REVIEW = Tri("Words to review:", "復習が必要な単語：", "需要加強的單字：")
    val PRACTICE_WRONG = Tri("Practice wrong words only", "間違った単語だけ練習", "只練錯的單字")
    val RESTART_ALL = Tri("Restart all", "最初からやり直す", "全部重新來過")
    val SHOW_ANSWER = Tri("Show answer", "解答を見る", "看答案")
    val ANSWER_CORRECT = Tri("😄 Correct", "😄 正解", "😄 答對")
    val ANSWER_WRONG = Tri("😓 Wrong", "😓 不正解", "😓 答錯")
    val TAP_TO_REVEAL = Tri("Tap card to reveal", "カードをタップして解答を見る", "點擊卡片看答案")
    val TAP_TO_SPEAK = Tri("Tap the card to hear pronunciation", "カードをタップして発音を聞く", "點擊卡片聽發音")
    val SILENT_MODE = Tri("Silent mode is on", "サイレントモード中です", "已開啟靜音模式")
    val SOUND_READ = Tri("Read questions aloud (sound)", "問題読み上げ（音声）", "語音朗讀題目（聲音）")

    // ---- List ----
    val LIST_TITLE = Tri("Words (%1\$d)", "単語一覧（%1\$d）", "單字列表（%1\$d）")
    val SEARCH_HINT = Tri("Search in 中・日・英…", "中・日・英で検索…", "搜尋中・日・英單字…")
    val SEARCH = Tri("Search", "検索", "搜尋")
    val ADD = Tri("Add", "追加", "新增")
    val EDIT = Tri("Edit", "編集", "編輯")
    val DELETE = Tri("Delete", "削除", "刪除")
    val CONFIRM_DELETE = Tri("Delete this word?", "この単語を削除しますか？", "確定刪除？")
    val CANCEL = Tri("Cancel", "キャンセル", "取消")

    // ---- Edit ----
    val ADD_WORD = Tri("Add word", "単語を追加", "新增單字")
    val EDIT_WORD = Tri("Edit word", "単語を編集", "編輯單字")
    val LABEL_EN = Tri("English", "英語", "英文")
    val LABEL_PHONETIC = Tri("KK phonetic", "KK發音記號", "KK音標")
    val LABEL_JA = Tri("Japanese (kanji)", "日本語（漢字）", "日文（漢字）")
    val LABEL_KANA = Tri("Reading (kana)", "読み方（かな）", "讀音（かな）")
    val LABEL_ZH = Tri("Chinese", "中国語（繁體）", "中文（繁體）")
    val SAVE = Tri("Save", "保存", "儲存")
}
