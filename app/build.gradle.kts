plugins {
    id("com.android.application")
}

android {
    namespace = "com.skypin.pembersihcache"
    compileSdk = 35

    defaultConfig {
        applicationId = "skypin.cleaner.id"
        minSdk = 26
        targetSdk = 35
        versionCode = 969
        versionName = "9.6.9"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
