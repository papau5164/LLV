package com.llv.app.ui

import com.llv.app.data.Lang
import com.llv.app.data.Mastery
import com.llv.app.data.PhonicsMode

/** 基礎音頁面的字串（用 [UiText.t] 取得目前語系）。 */
object PhonicsText {
    private fun s(en: String, ja: String, zh: String, hans: String) =
        mapOf(Lang.EN to en, Lang.JA to ja, Lang.ZH to zh, Lang.ZH_HANS to hans)

    val TITLE = s("Letters & sounds", "文字と発音の基礎", "基礎音", "基础音")
    val PRACTICE = s("Practice", "練習する", "練習", "练习")
    val TAP_HINT = s("Tap a symbol to hear it.", "文字をタップすると発音が聞けます。", "點符號聽發音。", "点符号听发音。")
    val EXAMPLE = s("Example", "例", "例詞", "例词")
    val SOUNDS_LIKE = s("Sounds like", "代表字", "代表字", "代表字")

    fun script(lang: Lang, alt: Boolean): Map<Lang, String> = when {
        lang == Lang.JA && !alt -> s("Hiragana", "ひらがな", "平假名", "平假名")
        lang == Lang.JA -> s("Katakana", "カタカナ", "片假名", "片假名")
        !alt -> s("Uppercase", "大文字", "大寫", "大写")
        else -> s("Lowercase", "小文字", "小寫", "小写")
    }

    fun mastery(m: Mastery): Map<Lang, String> = when (m) {
        Mastery.NEW -> s("New", "未学習", "沒學過", "没学过")
        Mastery.LEARNING -> s("Learning", "学習中", "還在學", "还在学")
        Mastery.MASTERED -> s("Mastered", "習得済み", "已熟練", "已熟练")
    }

    fun mode(m: PhonicsMode, lang: Lang): Map<Lang, String> = when (m) {
        PhonicsMode.READING -> s("Symbol → reading", "文字を見て読みを選ぶ", "看符號選讀音", "看符号选读音")
        PhonicsMode.LISTENING -> s("Listen → symbol", "音を聞いて文字を選ぶ", "聽讀音選符號", "听读音选符号")
        PhonicsMode.SWAP ->
            if (lang == Lang.JA) s("Hiragana ↔ Katakana", "ひらがな ↔ カタカナ", "平假名 ↔ 片假名", "平假名 ↔ 片假名")
            else s("Uppercase ↔ lowercase", "大文字 ↔ 小文字", "大寫 ↔ 小寫", "大写 ↔ 小写")
    }

    val MODE = s("Practice type", "練習方法", "練習方式", "练习方式")
    val SCRIPT = s("Script", "文字", "寫法", "写法")
    val RANGE = s("Range", "範囲", "範圍", "范围")
    val COUNT = s("Number of questions", "問題数", "題數", "题数")
    val ALL = s("All", "すべて", "全部", "全部")
    val WEAK_ONLY = s("Weak spots only (%1\$d)", "苦手のみ（%1\$d）", "只練弱點（%1\$d 個）", "只练弱点（%1\$d 个）")
    val WEAK_HINT = s(
        "Symbols you got wrong and haven't yet answered correctly 3 times in a row. They always come first.",
        "間違えた後、まだ3回連続で正解していない文字です。常に優先して出題されます。",
        "答錯過、還沒重新連續答對 3 次的符號。出題時一律優先。",
        "答错过、还没重新连续答对 3 次的符号。出题时一律优先。"
    )
    val START = s("Start (%1\$d)", "開始（%1\$d 問）", "開始練習（%1\$d 題）", "开始练习（%1\$d 题）")

    val ASK_READING = s("Which reading?", "読み方はどれ？", "怎麼唸？", "怎么念？")
    val ASK_LISTENING = s("Which symbol did you hear?", "聞こえた文字はどれ？", "聽到的是哪一個？", "听到的是哪一个？")
    val ASK_SWAP = s("Which one matches?", "対応する文字はどれ？", "對應的是哪一個？", "对应的是哪一个？")
    val SUBTITLE = s("Show reading", "読みを表示", "顯示字幕（讀音）", "显示字幕（读音）")
    val REPLAY = s("Play sound", "音声を再生", "播放發音", "播放发音")
    val NEXT = s("Next", "次へ", "下一題", "下一题")
    val SEE_RESULT = s("See results", "結果を見る", "看結果", "看结果")
    val WRONG_LIST = s("Needs more practice:", "復習が必要な文字：", "需要加強：", "需要加强：")
    val RETRY_WRONG = s("Practice mistakes again", "間違えた文字をもう一度", "再練答錯的", "再练答错的")
    val RETRY_ALL = s("Practice all again", "もう一度すべて練習", "全部再練一次", "全部再练一次")
    val CHANGE_RANGE = s("Change settings", "設定を変える", "重新選範圍", "重新选范围")
}
