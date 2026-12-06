plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.acxxcxx.zecwear.wear"
    compileSdk = 36

    defaultConfig {
        // Must equal the phone app's id so the Wearable Data Layer can pair them.
        applicationId = "io.github.acxxcxx.zecwear"
        // Wear OS 3 and later.
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0-dev"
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

    lint {
        warningsAsErrors = true
        abortOnError = true
        // targetSdk stays at 36 until the Zcash SDK and AGP support API 37.
        disable += "OldTargetApi"
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.wear.compose.material3)
    implementation(libs.play.services.wearable)

    testImplementation(libs.junit)
}
