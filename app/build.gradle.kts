plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.chipchips95.morningbriefing"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.chipchips95.morningbriefing"
        minSdk = 26
        // 35로 올리면 Android 15에서 edge-to-edge가 강제되어 내비게이션 바가 웹 화면을 가립니다.
        targetSdk = 34
        // CI 실행 번호를 버전 코드로 써서 새 APK가 이전 APK 위에 업데이트 설치되게 합니다.
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0.${System.getenv("GITHUB_RUN_NUMBER") ?: "0"}"
    }

    signingConfigs {
        getByName("debug") {
            // CI에서 고정 디버그 키를 쓰면 매번 같은 서명이라 앱을 지우지 않고 업데이트할 수 있습니다.
            val ks = System.getenv("DEBUG_KEYSTORE")?.let { file(it) }
            if (ks != null && ks.exists()) {
                storeFile = ks
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
}
