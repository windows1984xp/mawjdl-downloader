plugins {
    id("com.android.application")
}

android {
    namespace = "app.mawjdl.sizeguess"
    compileSdk = 37
    defaultConfig {
        applicationId = "app.mawjdl.sizeguess"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
