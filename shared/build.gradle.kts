import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 共用模組（Kotlin Multiplatform）：資料邏輯＋全部 Compose 畫面，Android 與 iOS 共用。
// 平台相關的部分（檔案、設定、朗讀、備份檔選擇、日期/語系）在 androidMain / iosMain 各自實作。
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val composeMp = "1.13.0"          // Compose Multiplatform（runtime / foundation / ui / material3）
val lifecycleMp = "2.11.0"        // JetBrains 版 androidx.lifecycle（ViewModel 跨平台）
val navigationMp = "2.10.0"       // JetBrains 版 androidx.navigation

kotlin {
    android {
        namespace = "com.llv.app.shared"
        // Compose 1.13（androidx 對應版本）需要 37.1 以上
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        withHostTest {}
    }

    // iOS：實機（arm64）＋ Apple Silicon 模擬器；編成靜態 framework 給 Xcode 專案連結
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.compose.runtime:runtime:$composeMp")
            implementation("org.jetbrains.compose.foundation:foundation:$composeMp")
            implementation("org.jetbrains.compose.ui:ui:$composeMp")
            implementation("org.jetbrains.compose.material3:material3:$composeMp")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycleMp")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-savedstate:$lifecycleMp")
            implementation("org.jetbrains.androidx.navigation:navigation-compose:$navigationMp")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.13.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
