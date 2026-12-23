package com.llv.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.llv.app.data.Lang
import com.llv.app.i18n.LanguagePacks
import com.llv.app.platform.systemLocale

/** 啟用狀態的綠色（跨畫面共用）。 */
val SoundOnGreen = Color(0xFF43A047)

/** 圖示顏色：國旗模式用預設色、簡稱模式用主題 error 紅（與 🌐 狀態圖示的紅完全一致）。 */
@Composable
@ReadOnlyComposable
fun Lang.iconColor(showFlags: Boolean): Color =
    if (showFlags) Color.Unspecified else MaterialTheme.colorScheme.error

/** 依顯示模式回傳圖示：國旗或英文簡稱（全 App 共用）。 */
fun Lang.icon(showFlags: Boolean) = if (showFlags) flag else shortCode

/**
 * App 語系：預設跟隨系統語言，之後跟隨使用者選擇的「答案語言」動態切換。
 * 字串以 Map<UI語言, 字串> 表示；目前語系無翻譯時 fallback 到英文。
 */
object UiText {
    var current: Lang by mutableStateOf(systemLang())
        private set

    fun setFrom(lang: Lang) {
        current = lang
    }

    /** 系統語偵測：zh→CN/SG 簡中、其餘繁中；其他語言比對語言代碼；不支援的→英文。 */
    fun systemLang(): Lang {
        val (language, country) = systemLocale()
        if (language == "zh") return if (country.uppercase() in setOf("CN", "SG")) Lang.ZH_HANS else Lang.ZH
        return Lang.entries.firstOrNull { it.code == language } ?: Lang.EN
    }

    /** 取字串：目前 UI 語系 → 英文 fallback。 */
    /** 指定語言的文字：字串本身 → 語言檔 → null。 */
    private fun find(s: Map<Lang, String>, lang: Lang): String? =
        s[lang] ?: s[Lang.EN]?.let { LanguagePacks.find(lang, it) }

    private fun pick(s: Map<Lang, String>): String = find(s, current) ?: s[Lang.EN] ?: ""

    /** 補上語言檔的翻譯，得到所有語言的文字（要存進使用者資料時用）。 */
    fun allLanguages(s: Map<Lang, String>): Map<Lang, String> =
        Lang.entries.mapNotNull { l -> find(s, l)?.let { l to it } }.toMap()

    fun t(s: Map<Lang, String>) = pick(s)
    fun t(s: Map<Lang, String>, vararg args: Any) = format(pick(s), args)

    /** 代入 %1$s / %2$d 這類編號參數（文字表只用到這兩種；跨平台，不依賴 String.format）。 */
    private val placeholder = Regex("""%(\d+)\$[sd]""")

    internal fun format(template: String, args: Array<out Any>): String =
        if (args.isEmpty()) template
        else placeholder.replace(template) { m ->
            args.getOrNull(m.groupValues[1].toInt() - 1)?.toString() ?: m.value
        }

    /** 語言名稱也隨 App 語系顯示。 */
    fun langLabel(lang: Lang) = t(LANG_LABELS[lang] ?: emptyMap())

    /** 各語言讀音名稱（KK音標/假名/注音/拼音）。 */
    fun readingName(lang: Lang) = t(READING_NAMES[lang] ?: emptyMap())

    // ---- 語言名稱 ----
    val LANG_LABELS: Map<Lang, Map<Lang, String>> = mapOf(
        Lang.EN to mapOf(
            Lang.EN to "English", Lang.JA to "英語",
            Lang.ZH to "英文", Lang.ZH_HANS to "英文"
        ),
        Lang.JA to mapOf(
            Lang.EN to "Japanese", Lang.JA to "日本語",
            Lang.ZH to "日文", Lang.ZH_HANS to "日文"
        ),
        Lang.ZH to mapOf(
            Lang.EN to "Chinese (Traditional)", Lang.JA to "中国語（繁體）",
            Lang.ZH to "中文(繁)", Lang.ZH_HANS to "中文(繁)"
        ),
        Lang.ZH_HANS to mapOf(
            Lang.EN to "Chinese (Simplified)", Lang.JA to "中国語（簡体字）",
            Lang.ZH to "中文(簡)", Lang.ZH_HANS to "中文(简)"
        ),
        Lang.KO to mapOf(
            Lang.EN to "Korean", Lang.JA to "韓国語",
            Lang.ZH to "韓文", Lang.ZH_HANS to "韩文"
        )
    )

    val READING_NAMES: Map<Lang, Map<Lang, String>> = mapOf(
        Lang.EN to mapOf(
            Lang.EN to "KK phonetic", Lang.JA to "KK發音記號",
            Lang.ZH to "KK音標", Lang.ZH_HANS to "KK音标"
        ),
        Lang.JA to mapOf(
            Lang.EN to "Reading (kana)", Lang.JA to "読み方（かな）",
            Lang.ZH to "讀音（かな）", Lang.ZH_HANS to "读音（かな）"
        ),
        Lang.ZH to mapOf(
            Lang.EN to "Bopomofo (zhuyin)", Lang.JA to "注記（ボポモフォ）",
            Lang.ZH to "注音", Lang.ZH_HANS to "注音"
        ),
        Lang.ZH_HANS to mapOf(
            Lang.EN to "Pinyin", Lang.JA to "ピンイン",
            Lang.ZH to "拼音", Lang.ZH_HANS to "拼音"
        ),
        Lang.KO to mapOf(
            Lang.EN to "Romanization", Lang.JA to "ローマ字表記",
            Lang.ZH to "羅馬拼音", Lang.ZH_HANS to "罗马拼音"
        )
    )

    // ---- Home ----
    val TOGGLE_ICON_MODE = mapOf(
        Lang.EN to "Icon style", Lang.JA to "アイコン表示切替",
        Lang.ZH to "切換圖示樣式", Lang.ZH_HANS to "切换图示样式"
    )
    val PROMPT_LABEL = mapOf(
        Lang.EN to "Test language (language being learned)",
        Lang.JA to "テストの言語（学習中の言語）",
        Lang.ZH to "測驗語言（學習的語言）",
        Lang.ZH_HANS to "测验语言（学习的语言）"
    )
    val TARGET_LABEL = mapOf(
        Lang.EN to "Answer language (your native / system language)",
        Lang.JA to "解答の言語（母語/システム言語）",
        Lang.ZH to "答案語言（您的母語/系統語言）",
        Lang.ZH_HANS to "答案语言（您的母语/系统语言）"
    )
    val START_STUDY = mapOf(
        Lang.EN to "Start studying (%1\$s → %2\$s)",
        Lang.JA to "単語を覚える（%1\$s → %2\$s）",
        Lang.ZH to "開始背單字（%1\$s → %2\$s）",
        Lang.ZH_HANS to "开始背单词（%1\$s → %2\$s）"
    )
    val WORD_LIST = mapOf(
        Lang.EN to "Word list / edit", Lang.JA to "単語一覧 / 編集",
        Lang.ZH to "單字列表 / 編輯", Lang.ZH_HANS to "单字列表 / 编辑"
    )

    // ---- Study ----
    val STUDY_TITLE = mapOf(
        Lang.EN to "Studying: %1\$s → %2\$s",
        Lang.JA to "単語学習：%1\$s → %2\$s",
        Lang.ZH to "背單字：%1\$s → %2\$s",
        Lang.ZH_HANS to "背单词：%1\$s → %2\$s"
    )
    val BACK = mapOf(
        Lang.EN to "Back", Lang.JA to "戻る",
        Lang.ZH to "返回", Lang.ZH_HANS to "返回"
    )
    val NO_WORDS = mapOf(
        Lang.EN to "No words yet. Add some in the word list.",
        Lang.JA to "単語がありません。単語一覧から追加してください。",
        Lang.ZH to "沒有單字，請先到單字列表新增。",
        Lang.ZH_HANS to "没有单词，请先到单字列表新增。"
    )
    val NO_COMPLETE_WORDS = mapOf(
        Lang.EN to "No complete words for this language pair. Add words that contain both languages.",
        Lang.JA to "この言語の組み合わせに完全な単語がありません。両方の言語を含む単語を追加してください。",
        Lang.ZH to "此語言組合沒有完整的單字，請新增同時含有這兩種語言的單字。",
        Lang.ZH_HANS to "此语言组合没有完整的单词，请添加同时含有这两种语言的单词。"
    )
    val FINISHED = mapOf(
        Lang.EN to "🎉 Done!", Lang.JA to "🎉 完了！",
        Lang.ZH to "🎉 完成！", Lang.ZH_HANS to "🎉 完成！"
    )
    val SCORE = mapOf(
        Lang.EN to "Correct: %1\$d / %2\$d",
        Lang.JA to "正解：%1\$d / %2\$d",
        Lang.ZH to "答對 %1\$d / %2\$d",
        Lang.ZH_HANS to "答对 %1\$d / %2\$d"
    )
    val NEED_REVIEW = mapOf(
        Lang.EN to "Words to review:", Lang.JA to "復習が必要な単語：",
        Lang.ZH to "需要加強的單字：", Lang.ZH_HANS to "需要加强单字："
    )
    val PRACTICE_WRONG = mapOf(
        Lang.EN to "Retest wrong words", Lang.JA to "誤答単語を再テスト",
        Lang.ZH to "錯誤單字再次測驗", Lang.ZH_HANS to "错误单词再次测验"
    )
    val RESTART_ALL = mapOf(
        Lang.EN to "Retest all", Lang.JA to "すべて再テスト",
        Lang.ZH to "全部再次測驗", Lang.ZH_HANS to "全部再次测验"
    )
    val RESELECT_FILTER = mapOf(
        Lang.EN to "Reselect quiz words",
        Lang.JA to "テスト単語を再選択",
        Lang.ZH to "重新篩選測驗單字",
        Lang.ZH_HANS to "重新筛选测验单词"
    )
    val ANSWER_LANG = mapOf(
        Lang.EN to "Answer lang:",
        Lang.JA to "解答言語：",
        Lang.ZH to "答案語言：",
        Lang.ZH_HANS to "答案语言："
    )
    val CLEAR_WORD_RECORD = mapOf(
        Lang.EN to "Clear this word's test record",
        Lang.JA to "この単語のテスト記録を消去",
        Lang.ZH to "清除此單字測驗紀錄",
        Lang.ZH_HANS to "清除此单词测验纪录"
    )
    val SHOW_ANSWER = mapOf(
        Lang.EN to "Show answer", Lang.JA to "解答を見る",
        Lang.ZH to "看答案", Lang.ZH_HANS to "看答案"
    )
    val ANSWER_CORRECT = mapOf(
        Lang.EN to "😄 Correct", Lang.JA to "😄 正解",
        Lang.ZH to "😄 答對", Lang.ZH_HANS to "😄 答对"
    )
    val ANSWER_WRONG = mapOf(
        Lang.EN to "😓 Wrong", Lang.JA to "😓 不正解",
        Lang.ZH to "😓 答錯", Lang.ZH_HANS to "😓 答错"
    )
    val TAP_TO_REVEAL = mapOf(
        Lang.EN to "Tap card to reveal", Lang.JA to "カードをタップして解答を見る",
        Lang.ZH to "點擊卡片看答案", Lang.ZH_HANS to "点击卡片看答案"
    )
    val TAP_TO_SPEAK = mapOf(
        Lang.EN to "Tap the card to hear pronunciation",
        Lang.JA to "カードをタップして発音を聞く",
        Lang.ZH to "點擊卡片聽發音",
        Lang.ZH_HANS to "点击卡片听发音"
    )
    val SILENT_MODE = mapOf(
        Lang.EN to "Silent mode is on", Lang.JA to "サイレントモード中です",
        Lang.ZH to "已開啟靜音模式", Lang.ZH_HANS to "已开启静音模式"
    )
    val SOUND_READ = mapOf(
        Lang.EN to "Read questions aloud (sound)",
        Lang.JA to "問題読み上げ（音声）",
        Lang.ZH to "語音朗讀題目（聲音）",
        Lang.ZH_HANS to "语音朗读题目（声音）"
    )
    val SHOW_READING = mapOf(
        Lang.EN to "Show/hide reading (phonetic / kana)",
        Lang.JA to "読み表示の切り替え（発音記号/かな）",
        Lang.ZH to "顯示/隱藏發音（音標/假名）",
        Lang.ZH_HANS to "显示/隐藏读音（音标/假名）"
    )

    val LISTENING_MODE = mapOf(
        Lang.EN to "Listening mode (hide question)",
        Lang.JA to "リスニングモード（問題非表示）",
        Lang.ZH to "聽力模式（題目遮蔽）",
        Lang.ZH_HANS to "听力模式（题目遮蔽）"
    )
    val SOUND_OFF = mapOf(
        Lang.EN to "Turn off sound",
        Lang.JA to "音效をオフ",
        Lang.ZH to "關閉音效",
        Lang.ZH_HANS to "关闭音效"
    )
    val ENABLE_SOUND_FOR_LISTENING = mapOf(
        Lang.EN to "Sound will be enabled to read the question aloud. Enable?",
        Lang.JA to "音效を有効にして題目を読み上げます。有効にしますか？",
        Lang.ZH to "將會啟用音效朗讀題目，是否啟用？",
        Lang.ZH_HANS to "将会启用音效朗读题目，是否启用？"
    )
    val SHOW_QUESTION_WHEN_MUTE = mapOf(
        Lang.EN to "You're in listening mode (question hidden). Turning off sound will show the question on the card. Turn off?",
        Lang.JA to "リスニングモード中（題目は非表示）。音效を切ると単字カードに題目を表示します。切りますか？",
        Lang.ZH to "將會於單字卡顯示題目，是否關閉音效？",
        Lang.ZH_HANS to "将会于单词卡显示题目，是否关闭音效？"
    )

    // ---- List ----
    val LIST_TITLE = mapOf(
        Lang.EN to "Words (%1\$d)",
        Lang.JA to "単語一覧（%1\$d）",
        Lang.ZH to "單字列表（%1\$d）",
        Lang.ZH_HANS to "单字列表（%1\$d）"
    )
    val SEARCH_HINT = mapOf(
        Lang.EN to "Search in any language…", Lang.JA to "言語を問わず検索…",
        Lang.ZH to "搜尋各語言單字…", Lang.ZH_HANS to "搜索各语言单词…"
    )
    val SEARCH = mapOf(
        Lang.EN to "Search", Lang.JA to "検索",
        Lang.ZH to "搜尋", Lang.ZH_HANS to "搜索"
    )
    val ADD = mapOf(
        Lang.EN to "Add", Lang.JA to "追加",
        Lang.ZH to "新增", Lang.ZH_HANS to "新增"
    )
    val EDIT = mapOf(
        Lang.EN to "Edit", Lang.JA to "編集",
        Lang.ZH to "編輯", Lang.ZH_HANS to "编辑"
    )
    val DELETE = mapOf(
        Lang.EN to "Delete", Lang.JA to "削除",
        Lang.ZH to "刪除", Lang.ZH_HANS to "删除"
    )
    val CONFIRM_DELETE = mapOf(
        Lang.EN to "Delete this word?", Lang.JA to "この単語を削除しますか？",
        Lang.ZH to "確定刪除？", Lang.ZH_HANS to "确定删除？"
    )
    val CANCEL = mapOf(
        Lang.EN to "Cancel", Lang.JA to "キャンセル",
        Lang.ZH to "取消", Lang.ZH_HANS to "取消"
    )
    val CONFIRM = mapOf(
        Lang.EN to "OK", Lang.JA to "OK",
        Lang.ZH to "確定", Lang.ZH_HANS to "确定"
    )
    val CLEAR_RECORD_TITLE = mapOf(
        Lang.EN to "Clear test record",
        Lang.JA to "テスト記録を消去",
        Lang.ZH to "清除測驗紀錄",
        Lang.ZH_HANS to "清除测验纪录"
    )
    val CLEAR_RECORD_MSG = mapOf(
        Lang.EN to "Reset this word's test record to zero?\n(This affects the \"familiar\" and \"frequently-wrong\" filters)",
        Lang.JA to "この単語のテスト記録をゼロにリセットしますか？\n(「習得単語」「頻出ミス」フィルターに影響します)",
        Lang.ZH to "是否將目前單字的測驗紀錄歸零\n(將影響「熟悉字」與「常錯字」篩選)",
        Lang.ZH_HANS to "是否将目前单词的测验纪录归零\n(将影响「熟悉字」与「常错字」筛选)"
    )

    // ---- Edit ----
    val ADD_WORD = mapOf(
        Lang.EN to "Add word", Lang.JA to "単語を追加",
        Lang.ZH to "新增單字", Lang.ZH_HANS to "新增单词"
    )
    val EDIT_WORD = mapOf(
        Lang.EN to "Edit word", Lang.JA to "単語を編集",
        Lang.ZH to "編輯單字", Lang.ZH_HANS to "编辑单词"
    )
    val SAVE = mapOf(
        Lang.EN to "Save", Lang.JA to "保存",
        Lang.ZH to "儲存", Lang.ZH_HANS to "保存"
    )

    // ---- Tags（標籤題組）----
    val TAG_MANAGE = mapOf(
        Lang.EN to "Manage tags", Lang.JA to "タグ管理",
        Lang.ZH to "標籤管理", Lang.ZH_HANS to "标签管理"
    )
    val TAGS = mapOf(
        Lang.EN to "Tags", Lang.JA to "タグ",
        Lang.ZH to "標籤", Lang.ZH_HANS to "标签"
    )
    val ALL_WORDS = mapOf(
        Lang.EN to "All words", Lang.JA to "全単語",
        Lang.ZH to "全部單字", Lang.ZH_HANS to "全部单词"
    )
    val SELECT_TAGS = mapOf(
        Lang.EN to "Select tag word groups", Lang.JA to "タグ単語組を選択",
        Lang.ZH to "選擇標籤單字組", Lang.ZH_HANS to "选择标签单词组"
    )
    val NO_WRONG_YET = mapOf(
        Lang.EN to "No wrong answers yet", Lang.JA to "誤答はまだありません",
        Lang.ZH to "未有錯字", Lang.ZH_HANS to "未有错字"
    )
    val NO_CORRECT_YET = mapOf(
        Lang.EN to "No correct answers yet", Lang.JA to "正解はまだありません",
        Lang.ZH to "未有對字", Lang.ZH_HANS to "未有对字"
    )
    val NO_TAG_SELECTED = mapOf(
        Lang.EN to "None selected", Lang.JA to "未選択",
        Lang.ZH to "尚未選擇", Lang.ZH_HANS to "尚未选择"
    )
    val SELECTED_TAG_COUNT = mapOf(
        Lang.EN to "%1\$d tags selected",
        Lang.JA to "%1\$d 個のタグを選択中",
        Lang.ZH to "已選 %1\$d 個標籤",
        Lang.ZH_HANS to "已选 %1\$d 个标签"
    )
    val SELECT_TAGS_FIRST = mapOf(
        Lang.EN to "Please select at least one tag.",
        Lang.JA to "タグを1つ以上選択してください。",
        Lang.ZH to "請先選擇標籤。",
        Lang.ZH_HANS to "请先选择标签。"
    )
    val ADD_TAG = mapOf(
        Lang.EN to "New tag", Lang.JA to "タグを追加",
        Lang.ZH to "新增標籤", Lang.ZH_HANS to "新增标签"
    )
    val EDIT_TAG = mapOf(
        Lang.EN to "Edit tag", Lang.JA to "タグを編集",
        Lang.ZH to "編輯標籤", Lang.ZH_HANS to "编辑标签"
    )
    val TAG_NAME = mapOf(
        Lang.EN to "Tag name", Lang.JA to "タグ名",
        Lang.ZH to "標籤名稱", Lang.ZH_HANS to "标签名称"
    )
    val DELETE_TAG = mapOf(
        Lang.EN to "Delete this tag?", Lang.JA to "このタグを削除しますか？",
        Lang.ZH to "確定刪除標籤？", Lang.ZH_HANS to "确定删除标签？"
    )
    val TAG_UNLINK = mapOf(
        Lang.EN to "It will be unlinked from %1\$d word(s); the words themselves are kept.",
        Lang.JA to "単語 %1\$d 件との紐付けを外します（単語自体は残ります）。",
        Lang.ZH to "將從 %1\$d 個單字解除關聯，單字本身保留。",
        Lang.ZH_HANS to "将从 %1\$d 个单词解除关联，单词本身保留。"
    )
    val TAG_EMPTY = mapOf(
        Lang.EN to "No tags yet. Tap the button below to add one.",
        Lang.JA to "タグがありません。下のボタンで追加してください。",
        Lang.ZH to "還沒有標籤，點下方按鈕新增。",
        Lang.ZH_HANS to "还没有标签，点下方按钮新增。"
    )
    val NO_TAG_WORDS = mapOf(
        Lang.EN to "No complete words in this tag.",
        Lang.JA to "このタグに完全な単語がありません。",
        Lang.ZH to "此標籤沒有完整的單字。",
        Lang.ZH_HANS to "此标签没有完整的单词。"
    )

    // ---- 首頁／背單字設定頁 ----
    val WORD_TAG_MANAGE = mapOf(
        Lang.EN to "Words & tags", Lang.JA to "単語・タグ管理",
        Lang.ZH to "單字標籤管理", Lang.ZH_HANS to "单词标签管理"
    )
    val STUDY_BTN = mapOf(
        Lang.EN to "Study words\n%1\$s -> %2\$s",
        Lang.JA to "単語を覚える\n%1\$s → %2\$s",
        Lang.ZH to "背單字\n%1\$s -> %2\$s",
        Lang.ZH_HANS to "背单词\n%1\$s -> %2\$s"
    )
    val MUTE_LABEL = mapOf(
        Lang.EN to "Muted", Lang.JA to "サイレントモード",
        Lang.ZH to "靜音模式", Lang.ZH_HANS to "静音模式"
    )
    val SETUP_TITLE = mapOf(
        Lang.EN to "Study setup", Lang.JA to "学習設定",
        Lang.ZH to "背單字", Lang.ZH_HANS to "背单词"
    )
    val POOL_COUNT = mapOf(
        Lang.EN to "Total: %1\$d words",
        Lang.JA to "合計 %1\$d 語",
        Lang.ZH to "總篩選 %1\$d 個單字",
        Lang.ZH_HANS to "总筛选 %1\$d 个单词"
    )
    val WRONG_FILTER = mapOf(
        Lang.EN to "Pick frequently-wrong words",
        Lang.JA to "頻出ミスを抽出",
        Lang.ZH to "挑出常錯字",
        Lang.ZH_HANS to "挑出常错字"
    )
    val WRONG_PREFIX = mapOf(
        Lang.EN to "", Lang.JA to "", Lang.ZH to "錯", Lang.ZH_HANS to "错"
    )
    val CORRECT_PREFIX = mapOf(
        Lang.EN to "", Lang.JA to "", Lang.ZH to "對", Lang.ZH_HANS to "对"
    )
    val OR_MORE = mapOf(
        Lang.EN to "times or more",
        Lang.JA to "回以上",
        Lang.ZH to "次以上",
        Lang.ZH_HANS to "次以上"
    )
    val SELECT_ALL = mapOf(
        Lang.EN to "All", Lang.JA to "すべて",
        Lang.ZH to "全選", Lang.ZH_HANS to "全选"
    )
    val INCLUDE_UNTESTED = mapOf(
        Lang.EN to "Always include never-tested words",
        Lang.JA to "未テストの単語を必ず含める",
        Lang.ZH to "未測驗過單字必定加入",
        Lang.ZH_HANS to "未测验过单词必定加入"
    )
    val UNTESTED_HINT = mapOf(
        Lang.EN to "(unaffected by the wrong-count filter)",
        Lang.JA to "(誤答回数フィルターの効果を受けません)",
        Lang.ZH to "(不受常錯字篩選影響)",
        Lang.ZH_HANS to "(不受常错字筛选影响)"
    )
    val CORRECT_FILTER = mapOf(
        Lang.EN to "Exclude familiar words",
        Lang.JA to "習得単語を除外",
        Lang.ZH to "剔除熟悉字",
        Lang.ZH_HANS to "剔除熟悉字"
    )
    val WRONG_CORRECT_ADJ = mapOf(
        Lang.EN to "Adjust by total correct",
        Lang.JA to "総正解回数で補正",
        Lang.ZH to "包含總正確次數修正",
        Lang.ZH_HANS to "包含总正确次数修正"
    )
    val CORRECT_WRONG_ADJ = mapOf(
        Lang.EN to "Adjust by total wrong",
        Lang.JA to "総誤答回数で補正",
        Lang.ZH to "包含總錯誤次數修正",
        Lang.ZH_HANS to "包含总错误次数修正"
    )
    val QUIZ_PREFIX = mapOf(
        Lang.EN to "Pick",
        Lang.JA to "今回",
        Lang.ZH to "選出",
        Lang.ZH_HANS to "选出"
    )
    val QUIZ_UNIT = mapOf(
        Lang.EN to "words for the quiz",
        Lang.JA to "語をテスト",
        Lang.ZH to "個單字測驗",
        Lang.ZH_HANS to "个单词测验"
    )
    val FILTER_CONDITIONS = mapOf(
        Lang.EN to "Filter conditions",
        Lang.JA to "フィルター条件",
        Lang.ZH to "篩選條件",
        Lang.ZH_HANS to "筛选条件"
    )
    val SEARCH_TAG = mapOf(
        Lang.EN to "Search tags…",
        Lang.JA to "タグを検索…",
        Lang.ZH to "搜尋標籤…",
        Lang.ZH_HANS to "搜索标签…"
    )
    val NO_TAG_MATCH = mapOf(
        Lang.EN to "No matching tags",
        Lang.JA to "一致するタグがありません",
        Lang.ZH to "無相符的標籤",
        Lang.ZH_HANS to "无匹配的标签"
    )
    val START_QUIZ = mapOf(
        Lang.EN to "Start quiz", Lang.JA to "テスト開始",
        Lang.ZH to "開始測驗", Lang.ZH_HANS to "开始测验"
    )

    // ---- 間隔複習 ----
    val DUE_FILTER = mapOf(
        Lang.EN to "Due for review only",
        Lang.JA to "復習期限の単語のみ",
        Lang.ZH to "只出到期該複習的單字",
        Lang.ZH_HANS to "只出到期该复习的单词"
    )
    val DUE_HINT = mapOf(
        Lang.EN to "Each correct answer pushes the next review back (1→3→7→14→30→60 days); a wrong answer makes it due again",
        Lang.JA to "正解ごとに次回の復習を延期（1→3→7→14→30→60日）、不正解ですぐ復習対象に戻ります",
        Lang.ZH to "答對一次就延後下次複習（1→3→7→14→30→60 天），答錯立即重新到期",
        Lang.ZH_HANS to "答对一次就延后下次复习（1→3→7→14→30→60 天），答错立即重新到期"
    )
    val DUE_COUNT = mapOf(
        Lang.EN to "%1\$d due now",
        Lang.JA to "復習期限 %1\$d 語",
        Lang.ZH to "目前到期 %1\$d 個",
        Lang.ZH_HANS to "目前到期 %1\$d 个"
    )

    // ---- 語音 ----
    val TTS_MISSING = mapOf(
        Lang.EN to "%1\$s voice isn't installed on this device",
        Lang.JA to "この端末に%1\$sの音声がありません",
        Lang.ZH to "此裝置未安裝%1\$s語音",
        Lang.ZH_HANS to "此设备未安装%1\$s语音"
    )
    val TTS_INSTALL = mapOf(
        Lang.EN to "Install", Lang.JA to "インストール",
        Lang.ZH to "安裝", Lang.ZH_HANS to "安装"
    )

    // ---- 編輯 ----
    val UNTAGGED_WARNING = mapOf(
        Lang.EN to "Words without a tag won't appear in quizzes",
        Lang.JA to "タグのない単語はテストに出題されません",
        Lang.ZH to "未選標籤的單字不會出現在測驗中",
        Lang.ZH_HANS to "未选标签的单词不会出现在测验中"
    )

    // ---- 備份 ----
    val MORE = mapOf(
        Lang.EN to "More", Lang.JA to "その他",
        Lang.ZH to "更多", Lang.ZH_HANS to "更多"
    )
    val EXPORT_BACKUP = mapOf(
        Lang.EN to "Export backup", Lang.JA to "バックアップを書き出す",
        Lang.ZH to "匯出備份", Lang.ZH_HANS to "导出备份"
    )
    val IMPORT_BACKUP = mapOf(
        Lang.EN to "Import backup", Lang.JA to "バックアップを読み込む",
        Lang.ZH to "匯入備份", Lang.ZH_HANS to "导入备份"
    )
    val EXPORT_DONE = mapOf(
        Lang.EN to "Backup exported", Lang.JA to "バックアップを書き出しました",
        Lang.ZH to "已匯出備份", Lang.ZH_HANS to "已导出备份"
    )
    val EXPORT_FAILED = mapOf(
        Lang.EN to "Export failed", Lang.JA to "書き出しに失敗しました",
        Lang.ZH to "匯出失敗", Lang.ZH_HANS to "导出失败"
    )
    val IMPORT_DONE = mapOf(
        Lang.EN to "Backup restored", Lang.JA to "バックアップを復元しました",
        Lang.ZH to "已還原備份", Lang.ZH_HANS to "已还原备份"
    )
    val IMPORT_FAILED = mapOf(
        Lang.EN to "Not a valid LLV backup file", Lang.JA to "有効な LLV バックアップではありません",
        Lang.ZH to "不是有效的 LLV 備份檔", Lang.ZH_HANS to "不是有效的 LLV 备份文件"
    )
    val IMPORT_CONFIRM_TITLE = mapOf(
        Lang.EN to "Replace all data?", Lang.JA to "すべてのデータを置き換えますか？",
        Lang.ZH to "取代全部資料？", Lang.ZH_HANS to "替换全部数据？"
    )
    val IMPORT_CONFIRM_MSG = mapOf(
        Lang.EN to "The backup contains %1\$d words and %2\$d tags. Your current words, tags and test records will be replaced.",
        Lang.JA to "バックアップには %1\$d 語・%2\$d タグが含まれます。現在の単語・タグ・テスト記録はすべて置き換えられます。",
        Lang.ZH to "備份內含 %1\$d 個單字、%2\$d 個標籤。目前的單字、標籤與測驗紀錄將全部被取代。",
        Lang.ZH_HANS to "备份内含 %1\$d 个单词、%2\$d 个标签。目前的单词、标签与测验纪录将全部被替换。"
    )
}
