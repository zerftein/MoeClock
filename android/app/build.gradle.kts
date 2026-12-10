plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.zerftein.moeclock"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.zerftein.moeclock"
        minSdk = 21
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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

// No runtime dependencies: RemoteViews + Handler only, keeps the APK tiny.
dependencies {
    testImplementation("junit:junit:4.13.2")
}
