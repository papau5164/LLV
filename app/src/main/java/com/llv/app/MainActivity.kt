package com.llv.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.llv.app.platform.androidPlatform
import com.llv.app.ui.LLVRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 畫面與邏輯都在 :shared（與 iOS 共用）；這裡只提供 Android 的平台實作
        val platform = androidPlatform(applicationContext)
        setContent { LLVRoot(platform) }
    }
}
