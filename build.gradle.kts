plugins {
    id("com.android.application") version "9.5.3" apply false
    // AGP 9 內建 Kotlin 支援（不再套用 org.jetbrains.kotlin.android）；
    // 這裡宣告 KGP 版本只是把指定版本放上 classpath，讓內建 Kotlin 與 Compose 編譯器使用同一版。
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
