plugins {
    id("com.android.application") version "9.5.3" apply false
    // KMP 共用模組的 Android 目標（AGP 9 起 KMP 模組只能用這個外掛，不能再用 com.android.library）
    id("com.android.kotlin.multiplatform.library") version "9.5.3" apply false
    // AGP 9 內建 Kotlin 支援（app 不再套用 org.jetbrains.kotlin.android）；
    // 這裡宣告 KGP 版本只是把指定版本放上 classpath，讓內建 Kotlin 與 Compose 編譯器使用同一版。
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.5.0" apply false
}
