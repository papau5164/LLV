import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 簽章設定：若專案根目錄存在 keystore.properties 则启用 release 簽章
// （keystore.properties 已加入 .gitignore，絕對不進 GitHub）
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

android {
    namespace = "com.llv.app"
    // 只影響編譯用的 API；執行行為由 targetSdk 決定（Compose 2026.12 需要 37.1 以上）
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.llv.app"
        minSdk = 26
        targetSdk = 35 // 暫不升：升到 36+ 會改變 App 在新版 Android 上的行為（強制 edge-to-edge 等）
        versionCode = 1 // 每次上架/發布遞增（1, 2, 3…），用戶不可見
        versionName = "1.0" // 顯示給用戶看的版本號
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8：移除未使用的程式碼（含 material-icons-extended 中沒用到的上千個圖示）＋資源
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystoreFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // 全部畫面與資料邏輯都在 :shared（Kotlin Multiplatform，Android / iOS 共用）
    implementation(project(":shared"))

    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
}
