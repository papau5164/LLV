<div align="center">

# LLV — Learning Language Vocabulary

**中 · 日 · 英 · 韓 單字記憶 APP** ｜ **中・日・英・韓 単語学習アプリ** ｜ **영어 · 일본어 · 중국어 · 한국어 단어 학습 앱** ｜ **Multilingual Vocabulary Flashcard App**

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![iOS](https://img.shields.io/badge/iOS-16%2B-000000?logo=apple&logoColor=white)](#-ios)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)

</div>

---

## 📸 介面預覽 / 画面プレビュー / UI Preview

> 範例：母語（答案語言）＝英文、測驗語言＝日文 → App 語系跟隨答案語言，介面顯示英文。
> Example: Answer＝English, Test＝Japanese → UI follows the answer language (English).

| 首頁 Home | 答題 Study | 結果 Results |
|:---:|:---:|:---:|
| ![Home](docs/screens/home.svg) | ![Study](docs/screens/study.svg) | ![Results](docs/screens/results.svg) |

---

## 🇹🇼 繁體中文

### 功能特色
- **多語單字記憶**：英文（附 KK 音標）、日文（附假名讀音）、繁體中文（附注音）、簡體中文（附拼音）、韓文（附羅馬拼音）一卡整合。
- **自由配對測驗**：自选「測驗語言 → 答案語言」（五種語言任兩兩組合），相同語言自動互斥。
- **母語優先**：首次開啟時，答案語言自動跟隨系統語言（不支援的語言則預設英文）；所有設定（語言、聲音）都會記住。
- **語音朗讀題目**：內建 TTS 發音，可開關；開啟時會先讀一聲「哈囉」確認音量。**答案永不發音**（母語你本來就會）。
- **翻牌式閃卡**：國旗圖示標示語言、單字大字突顯、發音小字在下；點擊卡片即發音。
- **錯字復習**：結算頁統計答對率，可「只練錯的單字」重複突破。
- **單字列表**：各語言搜尋、新增、編輯、刪除；內建 602 個常用單字。
- **基礎音**：英文字母、五十音、注音、拼音、韓文字母的發音表與練習。
- **在地化介面**：APP 語系跟隨答案語言動態切換（繁中／簡中／日文／英文／韓文）。
- **間隔複習**：答對會延後下次複習（1→3→7→14→30→60 天），可只出「到期」單字；統計依測驗方向（如 日→英、中→英）分開計算。
- **備份**：單字列表右上角 ⋮ 可匯出/匯入完整備份（單字、標籤、答題紀錄）。
- **對話訓練**：選情境與程度跟 AI 對話，可打字或按住說話；每句回答都有評分、錯誤說明與更好的說法，喜歡的句子可收藏進單字庫。
- **AI 模型設定**：可接 OpenAI 相容的雲端服務或自己架的 LLM（Ollama、vLLM、Tailscale 等），供對話訓練使用。
- **隱私**：學習資料以 JSON 存於手機內部儲存，無追蹤。網路只用來連線你自己設定的 LLM；API 金鑰以 Android Keystore / iOS Keychain 加密。

### 操作說明
1. **首頁**：選「測驗語言」（要學習的語言）與「答案語言」（您的母語），點 🔊 開啟語音，按「開始測驗」。
2. **答題**：看題目語言的單字 → 心想答案 → 點「看答案」翻牌 → 標記「答對 / 答錯」。點擊卡片可重聽發音。
3. **結算**：查看得分；可按「只練錯的單字」加強，或「重新開始全部」。
4. **單字列表**：右上角 ✏️ 新增單字，點項目編輯，長按/刪除鈕移除。

### 建置
```bash
# 需要 Android Studio 或 JDK 17+ 與 Android SDK
git clone https://github.com/papau5164/LLV.git
cd LLV
./gradlew assembleDebug   # Windows: gradlew.bat assembleDebug
# APK 輸出於 app/build/outputs/apk/debug/
```
或直接用 **Android Studio** 開啟資料夾 → 等待 Gradle Sync → Run ▶（minSdk 26 / Android 8.0+）。

### 技術棧
Kotlin Multiplatform · Compose Multiplatform (Material 3) · Navigation Compose · TextToSpeech / AVSpeechSynthesizer · JSON 持久化（kotlinx.serialization）

---

## 🇯🇵 日本語

### 機能
- **多言語の単語学習**：英語（KK 発音記号付き）・日本語（仮名読み付き）・中国語（繁体字・簡体字）・韓国語（ローマ字付き）を 1 枚のカードに統合。
- **ペア自由設定**：「テスト言語 → 解答言語」を5つの言語から自由に選択（同言語は自動で除外）。
- **母語ファースト**：初回起動時はシステム言語が解答言語に自動設定（未対応の言語なら英語）。設定（言語・音声）は記憶されます。
- **問題の音声読み上げ**：内蔵 TTS で問題のみ読み上げ（OFF 可）。ON にすると「こんにちは」で音量確認。**解答は読み上げません**（母語は既知のため）。
- **フリップ式フラッシュカード**：国旗アイコンで言語を表示、単語は大きく、読みは小さく下段。タップで読み上げ。
- **苦手復習**：結果画面で正答率を表示、「間違えた単語だけ練習」で弱点を集中的に突破。
- **単語リスト**：各言語で検索、追加・編集・削除。よく使う 602 語を内蔵。
- **文字と発音の基礎**：アルファベット、五十音、注音、ピンイン、ハングルの発音表と練習。
- **UI 多言語化**：APP の表示言語は解答言語に連動（繁体字／簡体字／日本語／English／한국어）。
- **会話練習**：場面とレベルを選んで AI と会話。文字入力または押しながら話す入力に対応し、返事ごとに採点・間違いの説明・より良い言い方を表示。気に入った文は単語リストに保存できます。
- **AI モデル設定**：OpenAI 互換のクラウドサービスや自前の LLM（Ollama、vLLM、Tailscale など）を会話練習用に登録できます。
- **プライバシー**：学習データは端末内の JSON のみ、追跡なし。ネットワークは自分で設定した LLM への接続にだけ使い、API キーは Android Keystore / iOS Keychain で暗号化します。

### 操作方法
1. **ホーム**：「テスト言語」（学習する言語）と「解答言語」（母語/システム言語）を選択 → 🔊 で音声を ON → 「テスト開始」。
2. **学習**：問題言語の単語を見て答案を想う → 「解答を見る」でカード反転 → 「正解 / 不正解」をマーク。カードタップで読み上げ再生。
3. **結果**：得点を確認。「間違えた単語だけ練習」または「最初からやり直す」。
4. **リスト**：✏️ で単語追加、項目タップで編集、削除ボタンで削除。

### ビルド
```bash
git clone https://github.com/papau5164/LLV.git
cd LLV
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/ に出力
```
または **Android Studio** で開く → Gradle Sync → Run ▶（minSdk 26 / Android 8.0+）。

### 技術スタック
Kotlin Multiplatform · Compose Multiplatform (Material 3) · Navigation Compose · TextToSpeech / AVSpeechSynthesizer · JSON 永続化（kotlinx.serialization）

---

## 🇬🇧 English

### Features
- **Multilingual vocabulary trainer**: English (with KK phonetics), Japanese (with kana readings), Traditional and Simplified Chinese (with zhuyin / pinyin), and Korean (with romanization) on a single flashcard.
- **Flexible pairing**: pick "Test language → Answer language" from any combination of the five languages (same language auto-excluded).
- **Native-first defaults**: on first launch the answer language follows your system language (falls back to English). All settings (languages, sound) are remembered.
- **Question audio via TTS**: toggleable; switching it on plays a "Hello" in the test language as a volume check. **Answers are never spoken** — your native language is already known.
- **Flip-style flashcards**: flag icons mark the languages, the word is large and colored, the reading is smaller below. Tap the card to hear pronunciation.
- **Mistake review**: the results screen shows your score; practice *only the wrong words* until you master them.
- **Word list**: search in any language, add, edit, delete. Ships with 602 common words.
- **Letters & sounds**: pronunciation charts and practice for the alphabet, kana, zhuyin, pinyin and Hangul.
- **Localized UI**: the app language follows the answer language (English / Japanese / Traditional Chinese / Simplified Chinese / Korean).
- **Conversation practice**: pick a situation and level, then talk with the AI by typing or holding to talk. Every reply gets a score, an explanation of mistakes, and better ways to say it; save phrases you like to your word list.
- **AI model settings**: connect an OpenAI-compatible cloud service or your own LLM (Ollama, vLLM, over Tailscale, etc.) for conversation practice.
- **Local-first & private**: study data is stored as JSON on-device, with no tracking. The network is used only to reach the LLM you set up; API keys are encrypted with Android Keystore / iOS Keychain.

### How to use
1. **Home**: choose *Test language* (the language you're learning) and *Answer language* (your native/system language) → toggle 🔊 on → tap **Start test**.
2. **Study**: read the word in the test language, recall the answer → tap **Show answer** to flip → mark **Correct / Wrong**. Tap the card to replay pronunciation.
3. **Results**: check your score; drill *wrong words only* or restart the full deck.
4. **List**: ✏️ to add a word, tap an item to edit, delete button to remove.

### Build
```bash
git clone https://github.com/papau5164/LLV.git
cd LLV
./gradlew assembleDebug   # Windows: gradlew.bat assembleDebug
# APK output: app/build/outputs/apk/debug/
```
Or open the folder in **Android Studio** → wait for Gradle Sync → Run ▶ (minSdk 26 / Android 8.0+).

### Tech stack
Kotlin Multiplatform · Compose Multiplatform (Material 3) · Navigation Compose · TextToSpeech / AVSpeechSynthesizer · JSON persistence (kotlinx.serialization)

---

## 🇰🇷 한국어

### 기능
- **다국어 단어 학습**: 영어(KK 발음 기호), 일본어(가나), 중국어 번체·간체(주음부호·병음), 한국어(로마자)를 카드 한 장에 담았습니다.
- **자유로운 언어 조합**: 다섯 언어 중에서 ‘문제 언어 → 정답 언어’를 고릅니다. 앱 화면은 정답 언어로 표시됩니다.
- **글자와 발음**: 알파벳, 가나, 주음부호, 병음, 한글의 발음표와 연습 문제.
- **간격 반복 복습**: 맞힐 때마다 다음 복습이 늦춰지고, 틀린 단어만 다시 풀 수 있습니다.
- **단어 목록**: 자주 쓰는 단어 602개가 들어 있으며, 추가·편집·삭제·백업할 수 있습니다.
- **회화 연습**: 상황과 수준을 골라 AI와 대화합니다. 글자로 입력하거나 버튼을 누르고 말할 수 있으며, 답변마다 점수와 설명, 더 좋은 표현을 보여 줍니다.
- **AI 모델 설정**: OpenAI 호환 클라우드 서비스나 직접 운영하는 LLM(Ollama, vLLM 등)을 연결합니다.
- **개인정보 보호**: 학습 데이터는 기기에만 저장되고 추적하지 않습니다. 네트워크는 직접 설정한 LLM에 연결할 때만 사용하며, API 키는 암호화됩니다.

### 빌드
```bash
git clone https://github.com/papau5164/LLV.git
cd LLV
./gradlew assembleDebug
```

---

## 📁 專案結構 / Structure

Android 與 iOS 共用同一份 Kotlin 程式（畫面＋邏輯）；平台相關的部分各自實作。

```
shared/src/                       Kotlin Multiplatform 共用模組
├── commonMain/kotlin/com/llv/app/
│   ├── data/
│   │   ├── Word.kt         Lang / Word / Tag / WordStats（含間隔複習）/ StatsKey
│   │   ├── JsonCodec.kt    所有 JSON 格式（words / tags / stats / seed / 備份；兩平台互通）
│   │   ├── LocalStore.kt   讀寫資料檔，背景單一執行緒寫入
│   │   ├── SeedMerger.kt   種子升級合併（使用者資料不會被清除）
│   │   └── StudyLogic.kt   出題篩選、QuizSession 測驗狀態
│   ├── i18n/               語言檔（韓文…）；新增語言見 docs/新增語言.md
│   ├── platform/Platform.kt  平台介面：檔案、設定、朗讀、備份檔選擇、日期 / 語系
│   └── ui/
│       ├── AppNav.kt       navigation（LLVRoot = 兩平台共同進入點）
│       ├── AppState.kt     ViewModel（狀態跨旋轉/回收保留）
│       ├── UiText.kt       EN/JA/繁中/简中 字串表（其他語言在 i18n/）
│       ├── icons/Icons.kt  用到的 Material 圖示
│       └── screens/        Home / Setup / Study / List / Edit / Tags
├── androidMain/            AtomicFile、SharedPreferences、TextToSpeech、SAF
└── iosMain/                NSFileManager、NSUserDefaults、AVSpeechSynthesizer、UIDocumentPicker
app/                        Android App（MainActivity、圖示、assets/seed.json）
iosApp/                     iOS App（project.yml → XcodeGen、Swift 進入點、圖示）
.github/workflows/ios.yml   iOS 雲端打包
```

## 🍎 iOS

不需要 Mac：推送到 GitHub 後，**Actions → iOS build** 會在雲端 macOS 上編譯，
產出 **LLV-ios-unsigned**（未簽章的 `.ipa`，在該次執行頁面最下方 Artifacts 下載）。

安裝到 iPhone / iPad（Windows 可用）：
1. 安裝 [Sideloadly](https://sideloadly.io/)（或 AltStore），iPhone 用 USB 連接電腦。
2. 把 `LLV-unsigned.ipa` 拖進 Sideloadly，輸入 Apple ID（建議用另外申請的測試帳號）→ Start。
3. iPhone：「設定 → 一般 → VPN 與裝置管理」信任該開發者；iOS 16 以上另需開啟「設定 → 隱私權與安全性 → 開發者模式」。
4. 免費 Apple ID 簽的 App **7 天後失效**，重新用 Sideloadly 簽一次即可（資料會保留）。

在 Mac 上開發：`brew install xcodegen && cd iosApp && xcodegen generate`，再用 Xcode 開啟 `LLV.xcodeproj`。

### 內建單字更新流程 / Updating the built-in vocabulary
1. 修改 `tools/base_vocabulary_v2.csv`。
2. 若內容有變動，將 `tools/gen_seed.py` 的 `SEED_VERSION` 加 1。
3. 執行 `python tools/gen_seed.py` → 產生 `app/src/main/assets/seed.json`（Android 與 iOS 共用）。

App 偵測到種子版本變更時會**合併**：沒被使用者動過的內建單字換成新內容；
使用者編輯過的保留、刪除過的不復活；自建單字、標籤與答題紀錄一律保留。

### 測試 / Tests
```bash
./gradlew :shared:testAndroidHostTest   # JVM 上執行共用邏輯測試（Gradle 9.9：JDK 17–25）
./gradlew :shared:iosSimulatorArm64Test # iOS 模擬器（需 macOS；CI 會自動執行）
```
