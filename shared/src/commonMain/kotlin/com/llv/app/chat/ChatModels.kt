package com.llv.app.chat

import com.llv.app.data.Lang
import com.llv.app.llm.LlmErrorKind
import kotlinx.serialization.Serializable

private fun n(en: String, ja: String, zh: String, hans: String) =
    mapOf(Lang.EN to en, Lang.JA to ja, Lang.ZH to zh, Lang.ZH_HANS to hans)

/** 程度；[prompt] 是給模型的說明。 */
enum class ChatLevel(val names: Map<Lang, String>, val prompt: String) {
    BEGINNER(
        n("Beginner", "初級", "初級", "初级"),
        "beginner: use very common words and short, simple sentences (one sentence per turn)"
    ),
    INTERMEDIATE(
        n("Intermediate", "中級", "中級", "中级"),
        "intermediate: use everyday vocabulary and natural sentences (one or two per turn)"
    ),
    ADVANCED(
        n("Advanced", "上級", "高級", "高级"),
        "advanced: speak as you would to a native speaker, with idioms and nuance (one to three sentences per turn)"
    )
}

/** 情境；[prompt] 說明場景、模型扮演的角色與使用者扮演的角色。 */
enum class ChatScenario(val icon: String, val names: Map<Lang, String>, val prompt: String) {
    RESTAURANT("🍽️", n("Ordering food", "レストランで注文", "餐廳點餐", "餐厅点餐"),
        "Ordering at a restaurant. You are the server; the learner is a customer who has just sat down."),
    DIRECTIONS("🗺️", n("Asking for directions", "道を尋ねる", "問路", "问路"),
        "On a street in town. You are a friendly local; the learner is a lost traveler looking for a place."),
    SHOPPING("🛍️", n("Shopping", "買い物", "購物", "购物"),
        "In a clothing shop. You are the shop assistant; the learner is a customer."),
    HOTEL("🏨", n("Hotel check-in", "ホテルのチェックイン", "飯店入住", "酒店入住"),
        "At a hotel front desk. You are the receptionist; the learner is a guest checking in."),
    AIRPORT("✈️", n("At the airport", "空港で", "機場", "机场"),
        "At an airport check-in counter. You are the airline staff; the learner is a passenger."),
    DOCTOR("🩺", n("Seeing a doctor", "病院で", "看醫生", "看医生"),
        "In a clinic. You are the doctor; the learner is a patient describing minor symptoms. Keep it a language exercise; do not give real medical advice."),
    PHONE("📞", n("Making a reservation by phone", "電話で予約", "電話預約", "电话预约"),
        "A phone call to a hair salon. You are the salon staff; the learner is calling to make an appointment."),
    SMALL_TALK("☕", n("Small talk", "雑談", "日常閒聊", "日常闲聊"),
        "Casual small talk. You are a new friend the learner has just met at a café."),
    INTERVIEW("💼", n("Job interview", "面接", "工作面試", "工作面试"),
        "A job interview. You are the interviewer; the learner is the candidate. Ask one question at a time."),
    MEETING("📊", n("Work meeting", "仕事の会議", "工作會議", "工作会议"),
        "A short project meeting at work. You are a colleague; the learner reports progress and discusses problems.")
}

/** 說法的類型。 */
enum class PhraseStyle { PLAIN, NATURAL, FORMAL }

@Serializable
data class Suggestion(val style: PhraseStyle, val text: String, val translation: String, val reading: String = "")

/** 一句回答的評分；三項各 0–100。 */
@Serializable
data class Grade(
    val content: Int,
    val grammar: Int,
    val naturalness: Int,
    /** 錯在哪裡（用 App 語系說明）；空的表示沒有錯。 */
    val mistakes: List<String>,
    val suggestions: List<Suggestion>
) {
    /** 總分由程式平均計算，不採用模型自己加總的數字。 */
    val score: Int get() = (content + grammar + naturalness + 1) / 3
}

@Serializable
data class ChatTurn(
    val fromUser: Boolean,
    val text: String,
    /** AI 句子的翻譯（使用者要求時才取得）。 */
    val translation: String? = null,
    /** 使用者句子的評分。 */
    val grade: Grade? = null
)

/** 一段對話；只存在這台裝置（chats.json），不進備份檔。 */
@Serializable
data class Conversation(
    val id: Long,
    /** 練習的語言。 */
    val lang: Lang,
    /** 說明與翻譯用的語言（開始時的 App 語系）。 */
    val explain: Lang,
    val scenario: ChatScenario,
    val level: ChatLevel,
    val turns: List<ChatTurn> = emptyList(),
    val updatedAt: Long = 0L
) {
    val averageScore: Int? get() = turns.mapNotNull { it.grade?.score }.takeIf { it.isNotEmpty() }?.average()?.toInt()
}

@Serializable
data class ChatDoc(val conversations: List<Conversation> = emptyList())

/** 顯示在對話中的問題；都可以重試。 */
sealed interface ChatIssue {
    /** 還沒選模型，或模型已停用。 */
    data object NoModel : ChatIssue

    /** 模型的評分不是約定的 JSON 格式。 */
    data object BadGradeFormat : ChatIssue
    data class Llm(val kind: LlmErrorKind, val detail: String) : ChatIssue
}
