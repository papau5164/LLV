package com.llv.app

import androidx.compose.ui.window.ComposeUIViewController
import com.llv.app.platform.iosPlatform
import com.llv.app.ui.LLVRoot
import platform.UIKit.UIViewController

/** iOS 進入點：Swift 端以 MainViewControllerKt.MainViewController() 取得畫面。 */
fun MainViewController(): UIViewController {
    val platform = iosPlatform()
    return ComposeUIViewController { LLVRoot(platform) }
}
