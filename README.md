<div align="center">

# LLV — Learning Language Vocabulary

**中 · 日 · 英 單字記憶 APP** ｜ **中・日・英 単語学習アプリ** ｜ **Trilingual Vocabulary Flashcard App**

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)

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
- **三語單字記憶**：英文（附 KK 音標）、日文（附假名讀音）、中文一卡整合。
- **自由配對測驗**：自选「測驗語言 → 答案語言」（英/日/中任兩兩組合），相同語言自動互斥。
- **母語優先**：首次開啟時，答案語言自動跟隨系統語言（非英/日/中則預設英文）；所有設定（語言、聲音）都會記住。
- **語音朗讀題目**：內建 TTS 發音，可開關；開啟時會先讀一聲「哈囉」確認音量。**答案永不發音**（母語你本來就會）。
- **翻牌式閃卡**：國旗圖示標示語言、單字大字突顯、發音小字在下；點擊卡片即發音。
- **錯字復習**：結算頁統計答對率，可「只練錯的單字」重複突破。
- **單字列表**：中/日/英搜尋、新增、編輯、刪除；內建 40 個 JLPT N5 常用單字。
- **在地化介面**：APP 語系跟隨答案語言動態切換（繁中/日文/英文）。
- **間隔複習**：答對會延後下次複習（1→3→7→14→30→60 天），可只出「到期」單字；統計依測驗方向（如 日→英、中→英）分開計算。
- **備份**：單字列表右上角 ⋮ 可匯出/匯入完整備份（單字、標籤、答題紀錄）。
- **隱私地端**：資料以 JSON 存於手機內部儲存，無網路權限、無追蹤。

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
Kotlin · Jetpack Compose (Material 3) · Navigation Compose · TextToSpeech · SharedPreferences + JSON 持久化

---

## 🇯🇵 日本語

### 機能
- **3言語 vocabulary 学習**：英語（KK 発音記号付き）・日本語（仮名読み付き）・中国語を 1 枚のカードに統合。
- **ペア自由設定**：「テスト言語 → 解答言語」を英/日/中のどこからでも選択（同言語は自動で除外）。
- **母語ファースト**：初回起動時はシステム言語が解答言語に自動設定（英/日/中以外なら英語）。設定（言語・音声）は記憶されます。
- **問題の音声読み上げ**：内蔵 TTS で問題のみ読み上げ（OFF 可）。ON にすると「こんにちは」で音量確認。**解答は読み上げません**（母語は既知のため）。
- **フリップ式フラッシュカード**：国旗アイコンで言語を表示、単語は大きく、読みは小さく下段。タップで読み上げ。
- **苦手復習**：結果画面で正答率を表示、「間違えた単語だけ練習」で弱点を集中的に突破。
- **単語リスト**：中/日/英から検索、追加・編集・削除。JLPT N5 語彙 40 語を内蔵。
- **UI 多言語化**：APP の表示言語は解答言語に連動（繁中/日本語/English）。
- **プライバシー**：データは端末内の JSON のみ。ネットワーク権限なし、追跡なし。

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
Kotlin · Jetpack Compose (Material 3) · Navigation Compose · TextToSpeech · SharedPreferences + JSON 永続化

---

## 🇬🇧 English

### Features
- **Trilingual vocabulary trainer**: English (with KK phonetics), Japanese (with kana readings), and Chinese on a single flashcard.
- **Flexible pairing**: pick "Test language → Answer language" from any EN/JA/ZH combination (same language auto-excluded).
- **Native-first defaults**: on first launch the answer language follows your system language (falls back to English). All settings (languages, sound) are remembered.
- **Question audio via TTS**: toggleable; switching it on plays a "Hello" in the test language as a volume check. **Answers are never spoken** — your native language is already known.
- **Flip-style flashcards**: flag icons mark the languages, the word is large and colored, the reading is smaller below. Tap the card to hear pronunciation.
- **Mistake review**: the results screen shows your score; practice *only the wrong words* until you master them.
- **Word list**: search in CN/JP/EN, add, edit, delete. Ships with 40 JLPT-N5 words.
- **Localized UI**: the app language follows the answer language (Traditional Chinese / Japanese / English).
- **Local-first & private**: data stored as JSON on-device; no internet permission, no tracking.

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
Kotlin · Jetpack Compose (Material 3) · Navigation Compose · TextToSpeech · SharedPreferences + JSON persistence

---

## 📁 專案結構 / Structure

```
app/src/main/
├── assets/seed.json   內建單字＋標籤（由 tools/gen_seed.py 從 CSV 產生）
└── java/com/llv/app/
    ├── MainActivity.kt
    ├── data/
    │   ├── Word.kt         Lang / Word / Tag / WordStats（含間隔複習）/ StatsKey
    │   ├── JsonCodec.kt    所有 JSON 格式（words / tags / stats / seed / 備份）
    │   ├── LocalStore.kt   AtomicFile 讀寫，背景單一執行緒寫入
    │   ├── SeedMerger.kt   種子升級合併（使用者資料不會被清除）
    │   └── StudyLogic.kt   出題篩選、QuizSession 測驗狀態
    └── ui/
        ├── AppNav.kt       navigation
        ├── AppState.kt     ViewModel（狀態跨旋轉/回收保留）
        ├── Speaker.kt      共用 TextToSpeech
        ├── UiText.kt       EN/JA/繁中/简中 字串表
        └── screens/        Home / Setup / Study / List / Edit / Tags
```

### 內建單字更新流程 / Updating the built-in vocabulary
1. 修改 `tools/base_vocabulary_v2.csv`。
2. 若內容有變動，將 `tools/gen_seed.py` 的 `SEED_VERSION` 加 1。
3. 執行 `python tools/gen_seed.py` → 產生 `app/src/main/assets/seed.json`。

App 偵測到種子版本變更時會**合併**：沒被使用者動過的內建單字換成新內容；
使用者編輯過的保留、刪除過的不復活；自建單字、標籤與答題紀錄一律保留。

### 測試 / Tests
```bash
./gradlew testDebugUnitTest   # Gradle 9.9：JDK 17–25（Android Studio 內建 JBR 即可）
```
