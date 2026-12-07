package com.llv.app.data

/**
 * Starter vocabulary (JLPT N5 附近程度的常用單字)。
 * 每种语言一个 WordForm(文字, 讀音)：英文附 KK 音標、日文附假名、繁中附注音、簡中附拼音。
 */
object SeedWords {
    fun list(): List<Word> = listOf(
        Word(1, mapOf(
            Lang.EN to WordForm("water", "ˈwɑtɚ"),
            Lang.JA to WordForm("水", "みず"),
            Lang.ZH to WordForm("水", "ㄕㄨㄟˇ"),
            Lang.ZH_HANS to WordForm("水", "shuǐ")
        )),
        Word(2, mapOf(
            Lang.EN to WordForm("fire", "ˈfaɪɚ"),
            Lang.JA to WordForm("火", "ひ"),
            Lang.ZH to WordForm("火", "ㄏㄨㄛˇ"),
            Lang.ZH_HANS to WordForm("火", "huǒ")
        )),
        Word(3, mapOf(
            Lang.EN to WordForm("dog", "dɔɡ"),
            Lang.JA to WordForm("犬", "いぬ"),
            Lang.ZH to WordForm("狗", "ㄍㄡˇ"),
            Lang.ZH_HANS to WordForm("狗", "gǒu")
        )),
        Word(4, mapOf(
            Lang.EN to WordForm("cat", "kæt"),
            Lang.JA to WordForm("猫", "ねこ"),
            Lang.ZH to WordForm("貓", "ㄇㄠ"),
            Lang.ZH_HANS to WordForm("猫", "māo")
        )),
        Word(5, mapOf(
            Lang.EN to WordForm("eat", "it"),
            Lang.JA to WordForm("食べる", "たべる"),
            Lang.ZH to WordForm("吃", "ㄔ"),
            Lang.ZH_HANS to WordForm("吃", "chī")
        )),
        Word(6, mapOf(
            Lang.EN to WordForm("drink", "drɪŋk"),
            Lang.JA to WordForm("飲む", "のむ"),
            Lang.ZH to WordForm("喝", "ㄏㄜ"),
            Lang.ZH_HANS to WordForm("喝", "hē")
        )),
        Word(7, mapOf(
            Lang.EN to WordForm("sleep", "slip"),
            Lang.JA to WordForm("寝る", "ねる"),
            Lang.ZH to WordForm("睡", "ㄕㄨㄟˋ"),
            Lang.ZH_HANS to WordForm("睡", "shuì")
        )),
        Word(8, mapOf(
            Lang.EN to WordForm("see / watch", "si"),
            Lang.JA to WordForm("見る", "みる"),
            Lang.ZH to WordForm("看", "ㄎㄢˋ"),
            Lang.ZH_HANS to WordForm("看", "kàn")
        )),
        Word(9, mapOf(
            Lang.EN to WordForm("listen", "ˈlɪsən"),
            Lang.JA to WordForm("聞く", "きく"),
            Lang.ZH to WordForm("聽", "ㄊㄧㄥ"),
            Lang.ZH_HANS to WordForm("听", "tīng")
        )),
        Word(10, mapOf(
            Lang.EN to WordForm("buy", "baɪ"),
            Lang.JA to WordForm("買う", "かう"),
            Lang.ZH to WordForm("買", "ㄇㄞˇ"),
            Lang.ZH_HANS to WordForm("买", "mǎi")
        )),
        Word(11, mapOf(
            Lang.EN to WordForm("today", "təˈdeɪ"),
            Lang.JA to WordForm("今日", "きょう"),
            Lang.ZH to WordForm("今天", "ㄐㄧㄣ ㄊㄧㄢ"),
            Lang.ZH_HANS to WordForm("今天", "jīntiān")
        )),
        Word(12, mapOf(
            Lang.EN to WordForm("tomorrow", "təˈmɑroʊ"),
            Lang.JA to WordForm("明日", "あした"),
            Lang.ZH to WordForm("明天", "ㄇㄧㄥˊ ㄊㄧㄢ"),
            Lang.ZH_HANS to WordForm("明天", "míngtiān")
        )),
        Word(13, mapOf(
            Lang.EN to WordForm("yesterday", "ˈjɛstɚdeɪ"),
            Lang.JA to WordForm("昨日", "きのう"),
            Lang.ZH to WordForm("昨天", "ㄗㄨㄛˊ ㄊㄧㄢ"),
            Lang.ZH_HANS to WordForm("昨天", "zuótiān")
        )),
        Word(14, mapOf(
            Lang.EN to WordForm("morning", "ˈmɔrnɪŋ"),
            Lang.JA to WordForm("朝", "あさ"),
            Lang.ZH to WordForm("早上", "ㄗㄠˇ ㄕㄤ"),
            Lang.ZH_HANS to WordForm("早上", "zǎoshang")
        )),
        Word(15, mapOf(
            Lang.EN to WordForm("night", "naɪt"),
            Lang.JA to WordForm("夜", "よる"),
            Lang.ZH to WordForm("夜晚", "ㄧㄝˋ ㄨㄢˇ"),
            Lang.ZH_HANS to WordForm("夜晚", "yèwǎn")
        )),
        Word(16, mapOf(
            Lang.EN to WordForm("friend", "frɛnd"),
            Lang.JA to WordForm("友達", "ともだち"),
            Lang.ZH to WordForm("朋友", "ㄆㄥˊ ㄧㄡ"),
            Lang.ZH_HANS to WordForm("朋友", "péngyou")
        )),
        Word(17, mapOf(
            Lang.EN to WordForm("family", "ˈfæməli"),
            Lang.JA to WordForm("家族", "かぞく"),
            Lang.ZH to WordForm("家庭", "ㄐㄧㄚ ㄊㄧㄥˊ"),
            Lang.ZH_HANS to WordForm("家庭", "jiātíng")
        )),
        Word(18, mapOf(
            Lang.EN to WordForm("school", "skul"),
            Lang.JA to WordForm("学校", "がっこう"),
            Lang.ZH to WordForm("學校", "ㄒㄩㄝˊ ㄒㄧㄠˋ"),
            Lang.ZH_HANS to WordForm("学校", "xuéxiào")
        )),
        Word(19, mapOf(
            Lang.EN to WordForm("teacher", "ˈtitʃɚ"),
            Lang.JA to WordForm("先生", "せんせい"),
            Lang.ZH to WordForm("老師", "ㄌㄠˇ ㄕ"),
            Lang.ZH_HANS to WordForm("老师", "lǎoshī")
        )),
        Word(20, mapOf(
            Lang.EN to WordForm("student", "ˈstudnt"),
            Lang.JA to WordForm("学生", "がくせい"),
            Lang.ZH to WordForm("學生", "ㄒㄩㄝˊ ㄕㄥ"),
            Lang.ZH_HANS to WordForm("学生", "xuésheng")
        )),
        Word(21, mapOf(
            Lang.EN to WordForm("big", "bɪɡ"),
            Lang.JA to WordForm("大きい", "おおきい"),
            Lang.ZH to WordForm("大", "ㄉㄚˋ"),
            Lang.ZH_HANS to WordForm("大", "dà")
        )),
        Word(22, mapOf(
            Lang.EN to WordForm("small", "smɔl"),
            Lang.JA to WordForm("小さい", "ちいさい"),
            Lang.ZH to WordForm("小", "ㄒㄧㄠˇ"),
            Lang.ZH_HANS to WordForm("小", "xiǎo")
        )),
        Word(23, mapOf(
            Lang.EN to WordForm("new", "nu"),
            Lang.JA to WordForm("新しい", "あたらしい"),
            Lang.ZH to WordForm("新的", "ㄒㄧㄣ ㄉㄜ"),
            Lang.ZH_HANS to WordForm("新的", "xīn de")
        )),
        Word(24, mapOf(
            Lang.EN to WordForm("old (used long)", "oʊld"),
            Lang.JA to WordForm("古い", "ふるい"),
            Lang.ZH to WordForm("舊的", "ㄐㄧㄡˋ ㄉㄜ"),
            Lang.ZH_HANS to WordForm("旧的", "jiù de")
        )),
        Word(25, mapOf(
            Lang.EN to WordForm("tasty", "ˈteɪsti"),
            Lang.JA to WordForm("おいしい", "おいしい"),
            Lang.ZH to WordForm("好吃", "ㄏㄠˇ ㄔ"),
            Lang.ZH_HANS to WordForm("好吃", "hǎochī")
        )),
        Word(26, mapOf(
            Lang.EN to WordForm("easy", "ˈizi"),
            Lang.JA to WordForm("易しい", "やさしい"),
            Lang.ZH to WordForm("容易的", "ㄖㄨㄥˊ ㄧˋ ㄉㄜ"),
            Lang.ZH_HANS to WordForm("容易的", "róngyì de")
        )),
        Word(27, mapOf(
            Lang.EN to WordForm("difficult", "ˈdɪfɪkəlt"),
            Lang.JA to WordForm("難しい", "むずかしい"),
            Lang.ZH to WordForm("困難的", "ㄎㄨㄣˋ ㄋㄢˊ ㄉㄜ"),
            Lang.ZH_HANS to WordForm("困难的", "kùnnan de")
        )),
        Word(28, mapOf(
            Lang.EN to WordForm("happy", "ˈhæpi"),
            Lang.JA to WordForm("嬉しい", "うれしい"),
            Lang.ZH to WordForm("高興", "ㄍㄠ ㄒㄧㄥˋ"),
            Lang.ZH_HANS to WordForm("高兴", "gāoxìng")
        )),
        Word(29, mapOf(
            Lang.EN to WordForm("sad", "sæd"),
            Lang.JA to WordForm("悲しい", "かなしい"),
            Lang.ZH to WordForm("悲傷", "ㄅㄟ ㄕㄤ"),
            Lang.ZH_HANS to WordForm("悲伤", "bēishāng")
        )),
        Word(30, mapOf(
            Lang.EN to WordForm("to go", "ɡoʊ"),
            Lang.JA to WordForm("行く", "いく"),
            Lang.ZH to WordForm("去", "ㄑㄩˋ"),
            Lang.ZH_HANS to WordForm("去", "qù")
        )),
        Word(31, mapOf(
            Lang.EN to WordForm("to come", "kʌm"),
            Lang.JA to WordForm("来る", "くる"),
            Lang.ZH to WordForm("來", "ㄌㄞˊ"),
            Lang.ZH_HANS to WordForm("来", "lái")
        )),
        Word(32, mapOf(
            Lang.EN to WordForm("to return home", "hoʊm"),
            Lang.JA to WordForm("帰る", "かえる"),
            Lang.ZH to WordForm("回家", "ㄏㄨㄟˊ ㄐㄧㄚ"),
            Lang.ZH_HANS to WordForm("回家", "huí jiā")
        )),
        Word(33, mapOf(
            Lang.EN to WordForm("to give", "ɡɪv"),
            Lang.JA to WordForm("上げる", "あげる"),
            Lang.ZH to WordForm("給", "ㄍㄟˇ"),
            Lang.ZH_HANS to WordForm("给", "gěi")
        )),
        Word(34, mapOf(
            Lang.EN to WordForm("money", "ˈmʌni"),
            Lang.JA to WordForm("お金", "おかね"),
            Lang.ZH to WordForm("錢", "ㄑㄧㄢˊ"),
            Lang.ZH_HANS to WordForm("钱", "qián")
        )),
        Word(35, mapOf(
            Lang.EN to WordForm("time", "taɪm"),
            Lang.JA to WordForm("時間", "じかん"),
            Lang.ZH to WordForm("時間", "ㄕˊ ㄐㄧㄢ"),
            Lang.ZH_HANS to WordForm("时间", "shíjiān")
        )),
        Word(36, mapOf(
            Lang.EN to WordForm("book", "bʊk"),
            Lang.JA to WordForm("本", "ほん"),
            Lang.ZH to WordForm("書", "ㄕㄨ"),
            Lang.ZH_HANS to WordForm("书", "shū")
        )),
        Word(37, mapOf(
            Lang.EN to WordForm("car", "kɑr"),
            Lang.JA to WordForm("車", "くるま"),
            Lang.ZH to WordForm("車", "ㄔㄜ"),
            Lang.ZH_HANS to WordForm("车", "chē")
        )),
        Word(38, mapOf(
            Lang.EN to WordForm("station", "ˈsteɪʃən"),
            Lang.JA to WordForm("駅", "えき"),
            Lang.ZH to WordForm("車站", "ㄔㄜ ㄓㄢˋ"),
            Lang.ZH_HANS to WordForm("车站", "chēzhàn")
        )),
        Word(39, mapOf(
            Lang.EN to WordForm("mountain", "ˈmaʊntən"),
            Lang.JA to WordForm("山", "やま"),
            Lang.ZH to WordForm("山", "ㄕㄢ"),
            Lang.ZH_HANS to WordForm("山", "shān")
        )),
        Word(40, mapOf(
            Lang.EN to WordForm("rain", "reɪn"),
            Lang.JA to WordForm("雨", "あめ"),
            Lang.ZH to WordForm("雨", "ㄩˇ"),
            Lang.ZH_HANS to WordForm("雨", "yǔ")
        ))
    )
}
