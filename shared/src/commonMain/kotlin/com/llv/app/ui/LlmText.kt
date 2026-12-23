package com.llv.app.ui

import com.llv.app.data.Lang
import com.llv.app.llm.DraftError
import com.llv.app.llm.LlmErrorKind
import com.llv.app.llm.LlmPurpose

/** LLM 設定頁的字串（用 [UiText.t] 取得目前語系）。 */
object LlmText {
    private fun s(en: String, ja: String, zh: String, hans: String) =
        mapOf(Lang.EN to en, Lang.JA to ja, Lang.ZH to zh, Lang.ZH_HANS to hans)

    val TITLE = s("AI model settings", "AI モデル設定", "AI 模型設定", "AI 模型设置")
    val PRIVACY = s(
        "Used for conversation practice. What you say is sent to the service you set up here. API keys are stored encrypted on this device and are not included in backups.",
        "会話練習に使います。会話の内容は、ここで設定したサービスに送信されます。API キーはこの端末に暗号化して保存され、バックアップには含まれません。",
        "用於對話訓練。對話內容會送到你在這裡設定的服務。API 金鑰加密存在這台裝置，不會放進備份檔。",
        "用于对话训练。对话内容会发送到你在这里设置的服务。API 密钥加密存在这台设备，不会放进备份文件。"
    )
    val PURPOSES = s("Models in use", "使用するモデル", "使用的模型", "使用的模型")
    fun purpose(p: LlmPurpose) =
        if (p == LlmPurpose.CHAT) s("Conversation", "会話", "對話", "对话") else s("Scoring", "採点", "評分", "评分")

    val NOT_SELECTED = s("Not selected", "未選択", "尚未選擇", "尚未选择")
    val PROVIDERS = s("Providers", "プロバイダー", "供應商", "供应商")
    val ADD_PROVIDER = s("Add provider", "プロバイダーを追加", "新增供應商", "新增供应商")
    val EDIT_PROVIDER = s("Edit provider", "プロバイダーを編集", "編輯供應商", "编辑供应商")
    val NO_PROVIDER = s(
        "No provider yet. Add a cloud service or your own server first.",
        "プロバイダーがまだありません。クラウドサービスまたは自分のサーバーを追加してください。",
        "還沒有供應商，請先新增雲端服務或自己架的伺服器。",
        "还没有供应商，请先新增云端服务或自己架的服务器。"
    )
    val KEY_SAVED = s("Key: ••••%1\$s", "キー：••••%1\$s", "金鑰：••••%1\$s", "密钥：••••%1\$s")
    val NO_KEY = s("No key", "キーなし", "沒有金鑰", "没有密钥")
    val ADD_MODEL = s("Add models", "モデルを追加", "加入模型", "加入模型")
    val NO_MODEL = s("No models yet.", "モデルがまだありません。", "還沒有模型。", "还没有模型。")
    val TEST = s("Test", "テスト", "測試", "测试")
    val ENABLED = s("Enabled", "有効", "啟用", "启用")

    val COMMON_SERVICES = s("Choose a common service", "主なサービスから選ぶ", "選擇常見服務", "选择常见服务")
    val NAME = s("Name", "名前", "名稱", "名称")
    val URL = s("Address", "アドレス", "位址", "地址")
    val URL_HINT = s(
        "OpenAI-compatible address, e.g. http://192.168.1.10:8000/v1",
        "OpenAI 互換のアドレス。例：http://192.168.1.10:8000/v1",
        "OpenAI 相容的位址，例如 http://192.168.1.10:8000/v1",
        "OpenAI 兼容的地址，例如 http://192.168.1.10:8000/v1"
    )
    val INSECURE = s(
        "This is an unencrypted http address on the public internet. Your key and conversations could be read by others. Use https if possible.",
        "インターネット上の暗号化されていない http アドレスです。キーや会話が第三者に読まれる恐れがあります。できるだけ https を使ってください。",
        "這是公開網路上未加密的 http 位址，金鑰和對話可能被別人看到，建議改用 https。",
        "这是公开网络上未加密的 http 地址，密钥和对话可能被别人看到，建议改用 https。"
    )
    val KEY = s("API key", "API キー", "API 金鑰", "API 密钥")
    val KEY_KEEP = s(
        "Saved: ••••%1\$s. Leave blank to keep it.", "保存済み：••••%1\$s。空欄ならそのまま使います。",
        "已儲存 ••••%1\$s，留空表示不變。", "已保存 ••••%1\$s，留空表示不变。"
    )
    val KEY_OPTIONAL = s(
        "Leave blank if your own server doesn't need one.", "自分のサーバーで不要な場合は空欄にしてください。",
        "自己架的伺服器若不需要金鑰，可以留空。", "自己架的服务器若不需要密钥，可以留空。"
    )
    val REMOVE_KEY = s("Remove the saved key", "保存済みのキーを削除", "移除已儲存的金鑰", "移除已保存的密钥")
    val TEST_CONNECTION = s("Test connection", "接続テスト", "測試連線", "测试连接")
    val TESTING = s("Testing…", "テスト中…", "測試中…", "测试中…")
    val CONNECTED = s("Connected. %1\$d models found.", "接続しました。モデル %1\$d 個。", "連線成功，找到 %1\$d 個模型。", "连接成功，找到 %1\$d 个模型。")
    val KEY_OK = s("The key is valid.", "キーは有効です。", "金鑰有效。", "密钥有效。")
    val KEY_UNVERIFIED = s(
        "This service shows its model list to anyone, so the key couldn't be checked. Add a model and test it to be sure.",
        "このサービスはモデル一覧を誰にでも公開しているため、キーを確認できませんでした。モデルを追加してテストしてください。",
        "這個服務的模型清單是公開的，無法確認金鑰是否正確。請加入模型後再測試一次。",
        "这个服务的模型列表是公开的，无法确认密钥是否正确。请加入模型后再测试一次。"
    )
    val MODEL_OK = s("Works (%1\$s s): %2\$s", "正常（%1\$s 秒）：%2\$s", "可以使用（%1\$s 秒），回答：%2\$s", "可以使用（%1\$s 秒），回答：%2\$s")
    val DELETE_PROVIDER = s("Delete provider", "プロバイダーを削除", "刪除供應商", "删除供应商")
    val DELETE_PROVIDER_MSG = s(
        "Delete \"%1\$s\" with its key and models?", "「%1\$s」とそのキー・モデルを削除しますか？",
        "確定刪除「%1\$s」？金鑰和底下的模型會一起刪除。", "确定删除「%1\$s」？密钥和下面的模型会一起删除。"
    )
    val SEARCH_MODEL = s("Search, or type a model name", "検索、またはモデル名を入力", "搜尋，或直接輸入模型名稱", "搜索，或直接输入模型名称")
    val ADD_TYPED = s("Add \"%1\$s\"", "「%1\$s」を追加", "加入「%1\$s」", "加入「%1\$s」")
    val LOADING = s("Loading models…", "モデルを読み込み中…", "讀取模型清單中…", "读取模型列表中…")
    val DONE = s("Done", "完了", "完成", "完成")

    fun error(k: LlmErrorKind) = when (k) {
        LlmErrorKind.UNREACHABLE -> s(
            "Can't reach the server. Check the address, that the server is running, and that this device is on the same network.",
            "サーバーに接続できません。アドレス、サーバーの起動状態、同じネットワークかどうかを確認してください。",
            "連不上伺服器。請確認位址、伺服器有沒有開，以及手機是否在同一個網路（或已連上 Tailscale）。",
            "连不上服务器。请确认地址、服务器有没有开，以及手机是否在同一个网络（或已连上 Tailscale）。"
        )
        LlmErrorKind.TIMEOUT -> s(
            "The server took too long to respond.", "サーバーの応答がタイムアウトしました。",
            "伺服器太久沒有回應，請稍後再試。", "服务器太久没有响应，请稍后再试。"
        )
        LlmErrorKind.AUTH -> s(
            "The API key is wrong, missing, or not allowed. Enter it again.", "API キーが間違っているか、権限がありません。入力し直してください。",
            "API 金鑰不正確、沒有填，或沒有權限，請重新輸入。", "API 密钥不正确、没有填，或没有权限，请重新输入。"
        )
        LlmErrorKind.NOT_FOUND -> s(
            "The server was reached, but nothing is at this address. Check the path (usually ends in /v1) or the model name.",
            "サーバーには接続できましたが、見つかりません。パス（多くは /v1 で終わります）やモデル名を確認してください。",
            "已連上伺服器，但找不到這個位址或模型。請確認路徑（多數以 /v1 結尾）和模型名稱。",
            "已连上服务器，但找不到这个地址或模型。请确认路径（多数以 /v1 结尾）和模型名称。"
        )
        LlmErrorKind.RATE_LIMIT -> s(
            "Too many requests, or your quota is used up.", "リクエストが多すぎるか、利用枠を使い切りました。",
            "請求太頻繁，或額度已用完。", "请求太频繁，或额度已用完。"
        )
        LlmErrorKind.SERVER -> s(
            "The server had an error.", "サーバーでエラーが発生しました。", "伺服器發生錯誤，請稍後再試。", "服务器发生错误，请稍后再试。"
        )
        LlmErrorKind.REDIRECT -> s(
            "The server redirected to another address. For your key's safety this isn't followed. Enter the final address.",
            "サーバーが別のアドレスへ転送しようとしました。キー保護のため転送しません。最終的なアドレスを入力してください。",
            "伺服器要求轉到別的位址；為了保護金鑰，App 不會跟過去。請直接填最終的位址。",
            "服务器要求转到别的地址；为了保护密钥，App 不会跟过去。请直接填最终的地址。"
        )
        LlmErrorKind.REJECTED -> s(
            "The server rejected the request.", "サーバーがリクエストを拒否しました。", "伺服器不接受這個請求。", "服务器不接受这个请求。"
        )
        LlmErrorKind.BAD_RESPONSE -> s(
            "The reply isn't in OpenAI-compatible format. Check the address.", "応答が OpenAI 互換形式ではありません。アドレスを確認してください。",
            "回應不是 OpenAI 相容格式，請確認位址。", "响应不是 OpenAI 兼容格式，请确认地址。"
        )
        LlmErrorKind.EMPTY -> s(
            "The model returned an empty reply. It may not be a chat model.", "モデルの応答が空でした。会話用モデルではない可能性があります。",
            "模型的回答是空的，可能不是對話用的模型。", "模型的回答是空的，可能不是对话用的模型。"
        )
    }

    fun error(e: DraftError) = when (e) {
        DraftError.NAME -> s("Enter a name.", "名前を入力してください。", "請輸入名稱。", "请输入名称。")
        DraftError.URL -> s(
            "The address must be an http or https URL.", "アドレスは http または https の URL にしてください。",
            "位址不正確，需為 http 或 https 網址。", "地址不正确，需为 http 或 https 网址。"
        )
        DraftError.KEY -> s(
            "The API key contains invalid characters.", "API キーに使えない文字が含まれています。",
            "API 金鑰含有不正確的字元。", "API 密钥含有不正确的字符。"
        )
        DraftError.KEY_REQUIRED_FOR_NEW_URL -> s(
            "The address changed. Enter the API key again, or remove the saved one, so it isn't sent somewhere else.",
            "アドレスが変わりました。キーが別の場所に送られないよう、API キーを入力し直すか、保存済みのキーを削除してください。",
            "位址已變更。為了避免金鑰被送到別處，請重新輸入 API 金鑰，或移除已儲存的金鑰。",
            "地址已变更。为了避免密钥被发送到别处，请重新输入 API 密钥，或移除已保存的密钥。"
        )
        DraftError.KEY_STORE_FAILED -> s(
            "The key couldn't be encrypted on this device, so nothing was saved.", "この端末でキーを暗号化できないため、保存しませんでした。",
            "這台裝置無法加密儲存金鑰，因此沒有儲存。", "这台设备无法加密保存密钥，因此没有保存。"
        )
    }
}
