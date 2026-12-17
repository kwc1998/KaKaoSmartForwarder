plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "kr.co.kwc1998.kakaosmartforwarder"
    compileSdk = 35
    defaultConfig {
        applicationId = "kr.co.kwc1998.kakaosmartforwarder"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
}
