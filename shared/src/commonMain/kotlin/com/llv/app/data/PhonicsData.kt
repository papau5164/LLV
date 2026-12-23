package com.llv.app.data

/** 各語言的基礎音內容。每行一個符號，欄位以 | 分隔；格式由 PhonicsDataTest 檢查。 */
object PhonicsData {
    // 大寫 小寫|KK 音標|例詞|日|繁|簡
    private const val LETTERS = """
A a|e|apple|りんご|蘋果|苹果
B b|bi|ball|ボール|球|球
C c|si|cat|猫|貓|猫
D d|di|dog|犬|狗|狗
E e|i|egg|卵|蛋|鸡蛋
F f|ɛf|fish|魚|魚|鱼
G g|dʒi|green|緑|綠色|绿色
H h|etʃ|hat|帽子|帽子|帽子
I i|aɪ|ice|氷|冰|冰
J j|dʒe|juice|ジュース|果汁|果汁
K k|ke|key|鍵|鑰匙|钥匙
L l|ɛl|lion|ライオン|獅子|狮子
M m|ɛm|moon|月|月亮|月亮
N n|ɛn|nose|鼻|鼻子|鼻子
O o|o|orange|オレンジ|柳橙|橙子
P p|pi|pen|ペン|筆|笔
Q q|kju|queen|女王|女王|女王
R r|ɑr|rain|雨|雨|雨
S s|ɛs|sun|太陽|太陽|太阳
T t|ti|tree|木|樹|树
U u|ju|umbrella|傘|雨傘|雨伞
V v|vi|violin|バイオリン|小提琴|小提琴
W w|ˋdʌb!ju|water|水|水|水
X x|ɛks|box|箱|箱子|箱子
Y y|waɪ|yellow|黄色|黃色|黄色
Z z|zi|zoo|動物園|動物園|动物园
"""

    // 平假名|羅馬字|例詞|例詞假名|英|繁|簡（片假名由平假名換算；@ 開頭為列名）
    private const val SEION = """
@あ行
あ|a|雨|あめ|rain|雨|雨
い|i|犬|いぬ|dog|狗|狗
う|u|海|うみ|sea|海|海
え|e|駅|えき|station|車站|车站
お|o|お茶|おちゃ|tea|茶|茶
@か行
か|ka|傘|かさ|umbrella|雨傘|雨伞
き|ki|木|き|tree|樹|树
く|ku|靴|くつ|shoes|鞋子|鞋子
け|ke|今朝|けさ|this morning|今天早上|今天早上
こ|ko|声|こえ|voice|聲音|声音
@さ行
さ|sa|魚|さかな|fish|魚|鱼
し|shi|塩|しお|salt|鹽|盐
す|su|寿司|すし|sushi|壽司|寿司
せ|se|先生|せんせい|teacher|老師|老师
そ|so|空|そら|sky|天空|天空
@た行
た|ta|卵|たまご|egg|蛋|鸡蛋
ち|chi|地図|ちず|map|地圖|地图
つ|tsu|月|つき|moon|月亮|月亮
て|te|手|て|hand|手|手
と|to|鳥|とり|bird|鳥|鸟
@な行
な|na|夏|なつ|summer|夏天|夏天
に|ni|肉|にく|meat|肉|肉
ぬ|nu|布|ぬの|cloth|布|布
ね|ne|猫|ねこ|cat|貓|猫
の|no|飲み物|のみもの|drink|飲料|饮料
@は行
は|ha|花|はな|flower|花|花
ひ|hi|人|ひと|person|人|人
ふ|fu|冬|ふゆ|winter|冬天|冬天
へ|he|部屋|へや|room|房間|房间
ほ|ho|星|ほし|star|星星|星星
@ま行
ま|ma|窓|まど|window|窗戶|窗户
み|mi|水|みず|water|水|水
む|mu|虫|むし|insect|蟲|虫
め|me|目|め|eye|眼睛|眼睛
も|mo|森|もり|forest|森林|森林
@や行
や|ya|山|やま|mountain|山|山
ゆ|yu|雪|ゆき|snow|雪|雪
よ|yo|夜|よる|night|晚上|晚上
@ら行
ら|ra|来年|らいねん|next year|明年|明年
り|ri|理由|りゆう|reason|理由|理由
る|ru|留守|るす|not at home|不在家|不在家
れ|re|歴史|れきし|history|歷史|历史
ろ|ro|六|ろく|six|六|六
@わ行
わ|wa|私|わたし|I; me|我|我
を|o|本を読む|ほんをよむ|read a book|看書|看书
@ん
ん|n|本|ほん|book|書|书
"""

    private const val DAKUON = """
@が行
が|ga|学校|がっこう|school|學校|学校
ぎ|gi|銀行|ぎんこう|bank|銀行|银行
ぐ|gu|具合|ぐあい|condition|狀況|状况
げ|ge|元気|げんき|healthy; lively|有精神|有精神
ご|go|ご飯|ごはん|rice; meal|飯|饭
@ざ行
ざ|za|雑誌|ざっし|magazine|雜誌|杂志
じ|ji|時間|じかん|time|時間|时间
ず|zu|地図|ちず|map|地圖|地图
ぜ|ze|全部|ぜんぶ|all|全部|全部
ぞ|zo|家族|かぞく|family|家人|家人
@だ行
だ|da|大学|だいがく|university|大學|大学
ぢ|ji|鼻血|はなぢ|nosebleed|鼻血|鼻血
づ|zu|続く|つづく|to continue|繼續|继续
で|de|電話|でんわ|telephone|電話|电话
ど|do|窓|まど|window|窗戶|窗户
@ば行
ば|ba|場所|ばしょ|place|地方|地方
び|bi|美術館|びじゅつかん|art museum|美術館|美术馆
ぶ|bu|豚肉|ぶたにく|pork|豬肉|猪肉
べ|be|勉強|べんきょう|study|學習|学习
ぼ|bo|帽子|ぼうし|hat|帽子|帽子
"""

    private const val HANDAKUON = """
@ぱ行
ぱ|pa|乾杯|かんぱい|cheers|乾杯|干杯
ぴ|pi|鉛筆|えんぴつ|pencil|鉛筆|铅笔
ぷ|pu|天ぷら|てんぷら|tempura|天婦羅|天妇罗
ぺ|pe|ぺらぺら|ぺらぺら|fluently|流利|流利
ぽ|po|散歩|さんぽ|a walk|散步|散步
"""

    private const val YOON = """
@きゃ行
きゃ|kya|お客さん|おきゃくさん|customer|客人|客人
きゅ|kyu|九|きゅう|nine|九|九
きょ|kyo|今日|きょう|today|今天|今天
@しゃ行
しゃ|sha|写真|しゃしん|photo|照片|照片
しゅ|shu|趣味|しゅみ|hobby|興趣|爱好
しょ|sho|食事|しょくじ|meal|用餐|用餐
@ちゃ行
ちゃ|cha|お茶|おちゃ|tea|茶|茶
ちゅ|chu|注意|ちゅうい|caution|注意|注意
ちょ|cho|貯金|ちょきん|savings|存款|存款
@にゃ行
にゃ|nya|こんにゃく|こんにゃく|konjac|蒟蒻|魔芋
にゅ|nyu|入学|にゅうがく|school entry|入學|入学
にょ|nyo|女房|にょうぼう|wife|老婆|老婆
@ひゃ行
ひゃ|hya|百|ひゃく|hundred|一百|一百
ひゅ|hyu|ひゅうひゅう|ひゅうひゅう|whistling (wind)|風呼呼地吹|风呼呼地吹
ひょ|hyo|表|ひょう|table; chart|表格|表格
@みゃ行
みゃ|mya|脈|みゃく|pulse|脈搏|脉搏
みゅ|myu|ミュージック|ミュージック|music|音樂|音乐
みょ|myo|名字|みょうじ|surname|姓氏|姓氏
@りゃ行
りゃ|rya|略語|りゃくご|abbreviation|縮寫|缩写
りゅ|ryu|留学|りゅうがく|study abroad|留學|留学
りょ|ryo|旅行|りょこう|travel|旅行|旅行
@ぎゃ行
ぎゃ|gya|逆|ぎゃく|reverse|相反|相反
ぎゅ|gyu|牛乳|ぎゅうにゅう|milk|牛奶|牛奶
ぎょ|gyo|餃子|ぎょうざ|dumplings|煎餃|煎饺
@じゃ行
じゃ|ja|神社|じんじゃ|shrine|神社|神社
じゅ|ju|授業|じゅぎょう|class|上課|上课
じょ|jo|女性|じょせい|woman|女性|女性
@びゃ行
びゃ|bya|三百|さんびゃく|three hundred|三百|三百
びゅ|byu|びゅうびゅう|びゅうびゅう|howling (wind)|風颼颼地吹|风飕飕地吹
びょ|byo|病気|びょうき|illness|生病|生病
@ぴゃ行
ぴゃ|pya|六百|ろっぴゃく|six hundred|六百|六百
ぴゅ|pyu|ぴゅうぴゅう|ぴゅうぴゅう|whistling (wind)|風咻咻地吹|风咻咻地吹
ぴょ|pyo|発表|はっぴょう|presentation|發表|发表
"""

    // 注音|對應拼音|送給 TTS 的代表字（逗號後為候選；最後會自動加上符號本身）
    private const val ZHUYIN_INITIALS = """
ㄅ|b|玻,波
ㄆ|p|坡,潑
ㄇ|m|摸,摩
ㄈ|f|佛
ㄉ|d|德,得
ㄊ|t|特
ㄋ|n|呢,訥
ㄌ|l|勒,樂
ㄍ|g|哥,歌
ㄎ|k|科,顆
ㄏ|h|喝,呵
ㄐ|j|基,雞
ㄑ|q|七,欺
ㄒ|x|西,希
ㄓ|zh|知,之
ㄔ|ch|吃,痴
ㄕ|sh|詩,師
ㄖ|r|日
ㄗ|z|資,姿
ㄘ|c|疵,雌
ㄙ|s|思,絲
"""
    private const val ZHUYIN_MEDIALS = """
ㄧ|i|衣,醫
ㄨ|u|屋,烏
ㄩ|ü|迂,淤
"""
    private const val ZHUYIN_FINALS = """
ㄚ|a|啊,阿
ㄛ|o|喔,哦
ㄜ|e|鵝,額
ㄝ|ê|誒,耶
ㄞ|ai|哀,挨
ㄟ|ei|欸,誒
ㄠ|ao|凹,熬
ㄡ|ou|歐,鷗
ㄢ|an|安,氨
ㄣ|en|恩
ㄤ|ang|骯,昂
ㄥ|eng|鞥,燈
ㄦ|er|兒,耳
"""
    private const val ZHUYIN_TONES = """
ㄇㄚ|mā|媽
ㄇㄚˊ|má|麻
ㄇㄚˇ|mǎ|馬
ㄇㄚˋ|mà|罵
˙ㄇㄚ|ma|嗎,嘛
"""

    // 拼音|對應注音|送給 TTS 的代表字（逗號後為候選）
    private const val PINYIN_INITIALS = """
b|ㄅ|玻,波
p|ㄆ|坡,泼
m|ㄇ|摸,摩
f|ㄈ|佛
d|ㄉ|德,得
t|ㄊ|特
n|ㄋ|呢,讷
l|ㄌ|勒,乐
g|ㄍ|哥,歌
k|ㄎ|科,颗
h|ㄏ|喝,呵
j|ㄐ|基,鸡
q|ㄑ|欺,七
x|ㄒ|希,西
zh|ㄓ|知,之
ch|ㄔ|吃,痴
sh|ㄕ|诗,师
r|ㄖ|日
z|ㄗ|资,姿
c|ㄘ|疵,雌
s|ㄙ|思,丝
y|ㄧ|衣,医
w|ㄨ|乌,屋
"""
    // ong 沒有自成音節的字，只能用帶聲母的字代表
    private const val PINYIN_FINALS = """
a|ㄚ|啊,阿
o|ㄛ|喔,哦
e|ㄜ|鹅,额
i|ㄧ|衣,医
u|ㄨ|乌,屋
ü|ㄩ|迂,淤
ai|ㄞ|哀,挨
ei|ㄟ|诶,欸
ui|ㄨㄟ|威,微
ao|ㄠ|凹,熬
ou|ㄡ|欧,鸥
iu|ㄧㄡ|优,忧
ie|ㄧㄝ|耶,椰
üe|ㄩㄝ|约,曰
er|ㄦ|儿,耳
an|ㄢ|安,氨
en|ㄣ|恩
in|ㄧㄣ|因,音
un|ㄨㄣ|温
ün|ㄩㄣ|晕,云
ang|ㄤ|肮,昂
eng|ㄥ|鞥,灯
ing|ㄧㄥ|英,鹰
ong|ㄨㄥ|东,红
ia|ㄧㄚ|鸭,呀
ua|ㄨㄚ|蛙,挖
uo|ㄨㄛ|窝,我
uai|ㄨㄞ|歪
iao|ㄧㄠ|腰,邀
ian|ㄧㄢ|烟,盐
uan|ㄨㄢ|弯,湾
üan|ㄩㄢ|冤,元
iang|ㄧㄤ|央,羊
uang|ㄨㄤ|汪,王
ueng|ㄨㄥ|翁
iong|ㄩㄥ|拥,用
"""
    private const val PINYIN_TONES = """
mā|ㄇㄚ|妈
má|ㄇㄚˊ|麻
mǎ|ㄇㄚˇ|马
mà|ㄇㄚˋ|骂
ma|˙ㄇㄚ|吗,嘛
"""

    // 韓文字母|羅馬拼音|送給 TTS 的音節（逗號後為候選）|例詞|例詞拼音|英|日|繁|簡
    // ㅐ/ㅔ、ㅒ/ㅖ、ㅙ/ㅚ/ㅞ 現代發音相同：送同一個音，出題時才不會同時當選項
    private const val KO_VOWELS = """
ㅏ|a|아|아이|ai|child|子ども|小孩|小孩
ㅑ|ya|야|야구|yagu|baseball|野球|棒球|棒球
ㅓ|eo|어|어머니|eomeoni|mother|お母さん|母親|母亲
ㅕ|yeo|여|여름|yeoreum|summer|夏|夏天|夏天
ㅗ|o|오|오이|oi|cucumber|きゅうり|小黃瓜|黄瓜
ㅛ|yo|요|요리|yori|cooking|料理|烹飪|烹饪
ㅜ|u|우|우유|uyu|milk|牛乳|牛奶|牛奶
ㅠ|yu|유|유리|yuri|glass|ガラス|玻璃|玻璃
ㅡ|eu|으|음식|eumsik|food|食べ物|食物|食物
ㅣ|i|이|이름|ireum|name|名前|名字|名字
"""

    // ㅇ 在字首不發音、在字尾唸 ng，所以唸「응」
    private const val KO_CONSONANTS = """
ㄱ|g/k|가|가방|gabang|bag|かばん|包包|包
ㄴ|n|나|나무|namu|tree|木|樹|树
ㄷ|d/t|다|다리|dari|leg|脚|腿|腿
ㄹ|r/l|라|라면|ramyeon|instant noodles|ラーメン|泡麵|方便面
ㅁ|m|마|머리|meori|head|頭|頭|头
ㅂ|b/p|바|바다|bada|sea|海|海|海
ㅅ|s|사|사과|sagwa|apple|りんご|蘋果|苹果
ㅇ|-/ng|응|강|gang|river|川|河|河
ㅈ|j|자|지도|jido|map|地図|地圖|地图
ㅊ|ch|차|친구|chingu|friend|友だち|朋友|朋友
ㅋ|k|카|코|ko|nose|鼻|鼻子|鼻子
ㅌ|t|타|토끼|tokki|rabbit|うさぎ|兔子|兔子
ㅍ|p|파|포도|podo|grape|ぶどう|葡萄|葡萄
ㅎ|h|하|하늘|haneul|sky|空|天空|天空
"""

    private const val KO_TENSE = """
ㄲ|kk|까|꽃|kkot|flower|花|花|花
ㄸ|tt|따|딸기|ttalgi|strawberry|いちご|草莓|草莓
ㅃ|pp|빠|빵|ppang|bread|パン|麵包|面包
ㅆ|ss|싸|쓰레기|sseuregi|trash|ごみ|垃圾|垃圾
ㅉ|jj|짜|찌개|jjigae|stew|チゲ|韓式燉鍋|韩式炖锅
"""

    private const val KO_DIPHTHONGS = """
ㅐ|ae|에,애|배|bae|pear|梨|梨子|梨
ㅔ|e|에|가게|gage|shop|店|商店|商店
ㅒ|yae|예,얘|얘기|yaegi|talk|話|聊天|聊天
ㅖ|ye|예|예약|yeyak|reservation|予約|預約|预约
ㅘ|wa|와|과자|gwaja|snack|お菓子|零食|零食
ㅙ|wae|웨,왜|돼지|dwaeji|pig|豚|豬|猪
ㅚ|oe|웨,외|외국|oeguk|foreign country|外国|外國|外国
ㅞ|we|웨|웨이터|weiteo|waiter|ウェイター|服務生|服务员
ㅝ|wo|워|원숭이|wonsungi|monkey|猿|猴子|猴子
ㅟ|wi|위|귀|gwi|ear|耳|耳朵|耳朵
ㅢ|ui|의|의사|uisa|doctor|医者|醫生|医生
"""

    // 收尾音只有七種實際發音，用「아＋收尾音」表示
    private const val KO_FINALS = """
악|-k|악|국|guk|soup|スープ|湯|汤
안|-n|안|손|son|hand|手|手|手
앋|-t|앋|옷|ot|clothes|服|衣服|衣服
알|-l|알|물|mul|water|水|水|水
암|-m|암|밤|bam|night|夜|晚上|晚上
압|-p|압|밥|bap|cooked rice|ご飯|飯|饭
앙|-ng|앙|방|bang|room|部屋|房間|房间
"""

    /** 全部符號，依語言與分類排序。 */
    val all: List<PhonicsItem> by lazy {
        letters() +
            kana(PhonicsGroup.JA_SEION, SEION) +
            kana(PhonicsGroup.JA_DAKUON, DAKUON) +
            kana(PhonicsGroup.JA_HANDAKUON, HANDAKUON) +
            kana(PhonicsGroup.JA_YOON, YOON) +
            chinese(PhonicsGroup.ZH_INITIALS, ZHUYIN_INITIALS) +
            chinese(PhonicsGroup.ZH_MEDIALS, ZHUYIN_MEDIALS) +
            chinese(PhonicsGroup.ZH_FINALS, ZHUYIN_FINALS) +
            chinese(PhonicsGroup.ZH_TONES, ZHUYIN_TONES) +
            chinese(PhonicsGroup.PY_INITIALS, PINYIN_INITIALS) +
            chinese(PhonicsGroup.PY_FINALS, PINYIN_FINALS) +
            chinese(PhonicsGroup.PY_TONES, PINYIN_TONES) +
            hangul(PhonicsGroup.KO_VOWELS, KO_VOWELS) +
            hangul(PhonicsGroup.KO_CONSONANTS, KO_CONSONANTS) +
            hangul(PhonicsGroup.KO_TENSE, KO_TENSE) +
            hangul(PhonicsGroup.KO_DIPHTHONGS, KO_DIPHTHONGS) +
            hangul(PhonicsGroup.KO_FINALS, KO_FINALS)
    }

    fun of(lang: Lang): List<PhonicsItem> = all.filter { it.lang == lang }

    private fun rows(raw: String): List<String> = raw.lines().filter { it.isNotBlank() }

    private fun letters() = rows(LETTERS).map { line ->
        val f = line.split('|')
        val (upper, lower) = f[0].split(' ')
        PhonicsItem(
            id = "${Lang.EN.code}:$upper",
            group = PhonicsGroup.EN_LETTERS,
            symbol = upper,
            alt = lower,
            reading = f[1],
            speech = listOf(upper, lower),
            example = PhonicsExample(
                f[2], "", mapOf(Lang.EN to f[2], Lang.JA to f[3], Lang.ZH to f[4], Lang.ZH_HANS to f[5])
            )
        )
    }

    private fun kana(group: PhonicsGroup, raw: String): List<PhonicsItem> {
        var row = ""
        val vowels = if (group == PhonicsGroup.JA_YOON) "auo" else "aiueo"
        return rows(raw).mapNotNull { line ->
            if (line.startsWith("@")) {
                row = line.drop(1)
                return@mapNotNull null
            }
            val f = line.split('|')
            val katakana = toKatakana(f[0])
            PhonicsItem(
                id = "${Lang.JA.code}:${f[0]}",
                group = group,
                symbol = f[0],
                alt = katakana,
                reading = f[1],
                speech = kanaSpeech(f[0], katakana),
                row = row,
                column = vowels.indexOf(f[1].last()).coerceAtLeast(0),
                example = PhonicsExample(
                    f[2], f[3], mapOf(Lang.EN to f[4], Lang.JA to f[2], Lang.ZH to f[5], Lang.ZH_HANS to f[6])
                )
            )
        }
    }

    /** 優先送片假名：單獨的「は」「へ」可能被當成助詞唸成 wa、e。同音字送較常見的寫法。 */
    private fun kanaSpeech(hiragana: String, katakana: String): List<String> = when (hiragana) {
        "を" -> listOf("オ", katakana)
        "ぢ" -> listOf("ジ", katakana)
        "づ" -> listOf("ズ", katakana)
        else -> listOf(katakana, hiragana)
    }

    private fun chinese(group: PhonicsGroup, raw: String) = rows(raw).map { line ->
        val f = line.split('|')
        val candidates = f[2].split(',')
        PhonicsItem(
            id = "${group.lang.code}:${f[0]}",
            group = group,
            symbol = f[0],
            alt = "",
            reading = f[1],
            speech = if (group.lang == Lang.ZH) candidates + f[0] else candidates
        )
    }

    private fun hangul(group: PhonicsGroup, raw: String) = rows(raw).map { line ->
        val f = line.split('|')
        PhonicsItem(
            id = "${Lang.KO.code}:${f[0]}",
            group = group,
            symbol = f[0],
            alt = "",
            reading = f[1],
            speech = f[2].split(','),
            example = PhonicsExample(
                f[3], f[4],
                mapOf(Lang.EN to f[5], Lang.JA to f[6], Lang.ZH to f[7], Lang.ZH_HANS to f[8], Lang.KO to f[3])
            )
        )
    }

    /** 平假名 → 片假名（Unicode 固定相差 0x60）；其他字元不變。 */
    internal fun toKatakana(s: String): String =
        s.map { if (it in 'ぁ'..'ゖ') it + 0x60 else it }.joinToString("")
}
