plugins {
    id("com.android.application")
}

android {
    namespace = "com.easyapps.opposeconds"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.easyapps.opposeconds"
        // Android 12+ wird für die dynamischen Systemfarben (system_accent / system_neutral) benötigt
        minSdk = 31
        targetSdk = 37
        versionCode = 2
        versionName = "1.0.0_2612"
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

dependencies {
    implementation("com.google.android.material:material:1.12.0")
}

