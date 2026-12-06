plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.acxxcxx.zecwear"
    compileSdk = 36

    defaultConfig {
        // Phone and watch apps share one application id so the Wearable Data Layer can pair them.
        applicationId = "io.github.acxxcxx.zecwear"
        minSdk = 27
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0-alpha.1"
    }

    // Release signing comes from Gradle properties outside the repository. Without them
    // (for example on CI) the release build is left unsigned.
    val releaseKeystore = providers.gradleProperty("ZECWEAR_KEYSTORE").orNull
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.gradleProperty("ZECWEAR_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("ZECWEAR_KEY_ALIAS").get()
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // One phone APK per ABI: the Zcash SDK's native libraries make a universal APK large.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "x86_64")
            isUniversalApk = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Required by the Zcash SDK.
        isCoreLibraryDesugaringEnabled = true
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
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.zcash.android.sdk)
    implementation(libs.work.runtime.ktx)
    implementation(libs.play.services.wearable)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
