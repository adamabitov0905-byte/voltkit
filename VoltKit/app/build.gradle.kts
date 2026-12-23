plugins {
    id("com.android.application")
}

android {
    namespace = "com.voltkit.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.voltkit.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 5
        versionName = "1.1.3"

        buildConfigField("String", "REPO_URL", "\"https://github.com/adamabitov0905-byte/voltkit\"")
        buildConfigField("String", "PC_APP_URL", "\"https://github.com/adamabitov0905-byte/voltkit/releases/latest\"")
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

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
