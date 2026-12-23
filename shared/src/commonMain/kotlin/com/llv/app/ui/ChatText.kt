package com.llv.app.ui

import com.llv.app.chat.PhraseStyle
import com.llv.app.data.Lang
import com.llv.app.platform.SpeechError

/** 對話訓練的字串（用 [UiText.t] 取得目前語系）。 */
object ChatText {
    private fun s(en: String, ja: String, zh: String, hans: String) =
        mapOf(Lang.EN to en, Lang.JA to ja, Lang.ZH to zh, Lang.ZH_HANS to hans)

    val TITLE = s("Conversation practice", "会話練習", "對話訓練", "对话训练")

    /** 收藏的句子使用的標籤名稱。 */
    val FAVORITE_TAG = s("Saved phrases", "会話のお気に入り", "對話收藏", "对话收藏")

    val PRIVACY = s(
        "Your conversation is sent to the AI service you set up. History is kept only on this device. The AI can make mistakes in its explanations.",
        "会話の内容は設定した AI サービスに送信されます。履歴はこの端末にだけ保存されます。AI の説明は間違っていることがあります。",
        "對話內容會送到你設定的 AI 服務；對話紀錄只存在這台裝置。AI 的評分與說明可能有錯，僅供參考。",
        "对话内容会发送到你设置的 AI 服务；对话记录只存在这台设备。AI 的评分与说明可能有错，仅供参考。"
    )
    val NEED_MODEL = s(
        "Choose a model for both conversation and scoring first.", "先に会話用と採点用のモデルを選んでください。",
        "請先設定「對話」和「評分」使用的模型。", "请先设置「对话」和「评分」使用的模型。"
    )
    val OPEN_SETTINGS = s("Open AI model settings", "AI モデル設定を開く", "前往 AI 模型設定", "前往 AI 模型设置")
    val LANGUAGE = s("Language to practise", "練習する言語", "練習的語言", "练习的语言")
    val LEVEL = s("Level", "レベル", "程度", "程度")
    val SCENARIO = s("Situation", "場面", "情境", "情境")
    val START = s("Start conversation", "会話を始める", "開始對話", "开始对话")
    val HISTORY = s("Recent conversations", "最近の会話", "最近的對話", "最近的对话")
    val AVERAGE = s("Average %1\$d", "平均 %1\$d 点", "平均 %1\$d 分", "平均 %1\$d 分")
    val DELETE_CHAT_MSG = s("Delete this conversation?", "この会話を削除しますか？", "確定刪除這段對話？", "确定删除这段对话？")

    val SPEAK_LINES = s("Read the AI's lines aloud", "AI のセリフを読み上げる", "朗讀 AI 的句子", "朗读 AI 的句子")
    val SUBTITLE = s("Show the AI's lines", "AI のセリフを表示", "顯示 AI 的字幕", "显示 AI 的字幕")
    val TAP_TO_SHOW = s("•••  Tap to show", "•••  タップして表示", "•••  點一下顯示文字", "•••  点一下显示文字")
    val PLAY = s("Play", "再生", "播放", "播放")
    val TRANSLATE = s("Translate", "翻訳", "翻譯", "翻译")
    val SAVE_PHRASE = s("☆ Save", "☆ 保存", "☆ 收藏", "☆ 收藏")
    val SAVED = s("★ Saved", "★ 保存済み", "★ 已收藏", "★ 已收藏")
    val WAITING = s("Thinking…", "考え中…", "思考中…", "思考中…")
    val RETRY = s("Try again", "もう一度", "重試", "重试")

    val INPUT_HINT = s("Type your reply", "返事を入力", "輸入你的回答", "输入你的回答")
    val SEND = s("Send", "送信", "送出", "发送")
    val HOLD_TO_TALK = s("🎤 Hold to talk", "🎤 押しながら話す", "🎤 按住說話", "🎤 按住说话")
    val LISTENING = s("Listening… release when done", "聞いています… 終わったら離す", "正在聽… 說完放開", "正在听… 说完放开")

    val GRADING = s("Scoring…", "採点中…", "評分中…", "评分中…")
    val SCORE = s("Score %1\$d", "%1\$d 点", "%1\$d 分", "%1\$d 分")
    val SCORE_PARTS = s(
        "Content %1\$d · Grammar %2\$d · Naturalness %3\$d", "内容 %1\$d・文法 %2\$d・自然さ %3\$d",
        "內容 %1\$d・文法 %2\$d・自然度 %3\$d", "内容 %1\$d・语法 %2\$d・自然度 %3\$d"
    )
    val NO_MISTAKES = s("No mistakes", "間違いはありません", "沒有錯誤", "没有错误")
    val BETTER = s("Other ways to say it", "ほかの言い方", "更好的說法", "更好的说法")
    val BAD_GRADE = s(
        "The score came back in the wrong format. You can try again.", "採点の形式が正しくありません。もう一度お試しください。",
        "評分格式錯誤，可以重試。", "评分格式错误，可以重试。"
    )

    fun style(p: PhraseStyle) = when (p) {
        PhraseStyle.PLAIN -> s("Simple", "普通", "一般", "一般")
        PhraseStyle.NATURAL -> s("Natural", "自然", "道地", "地道")
        PhraseStyle.FORMAL -> s("Formal", "丁寧", "正式", "正式")
    }

    fun speech(e: SpeechError) = when (e) {
        SpeechError.NO_PERMISSION -> s(
            "Microphone access is off. Allow it in the system settings, or type instead.",
            "マイクが許可されていません。システム設定で許可するか、文字で入力してください。",
            "沒有麥克風權限。請到系統設定開啟，或改用打字。", "没有麦克风权限。请到系统设置开启，或改用打字。"
        )
        SpeechError.UNAVAILABLE -> s(
            "Speech recognition isn't available on this device. Please type instead.", "この端末では音声認識を使えません。文字で入力してください。",
            "這台裝置無法使用語音辨識，請改用打字。", "这台设备无法使用语音识别，请改用打字。"
        )
        SpeechError.LANGUAGE -> s(
            "This device can't recognize this language. Please type instead.", "この端末ではこの言語を認識できません。文字で入力してください。",
            "這台裝置無法辨識這個語言，請改用打字。", "这台设备无法识别这个语言，请改用打字。"
        )
        SpeechError.NO_SPEECH -> s(
            "Nothing was heard. Hold the button while you speak.", "聞き取れませんでした。ボタンを押したまま話してください。",
            "沒有聽到聲音，請按住按鈕再說話。", "没有听到声音，请按住按钮再说话。"
        )
        SpeechError.NETWORK -> s(
            "Speech recognition needs a network connection.", "音声認識にはネットワーク接続が必要です。",
            "語音辨識需要網路連線。", "语音识别需要网络连接。"
        )
        SpeechError.OTHER -> s(
            "Speech recognition failed. Try again, or type instead.", "音声認識に失敗しました。もう一度試すか、文字で入力してください。",
            "語音辨識失敗，請再試一次，或改用打字。", "语音识别失败，请再试一次，或改用打字。"
        )
    }
}
