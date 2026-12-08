plugins {
    alias(libs.plugins.android.application)
}

// A Watch Face Format watch face: resources only, no code. Installed as its own APK next to the
// watch app, whose complication it shows.
android {
    namespace = "io.github.acxxcxx.zecwear.watchface.ledger"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.acxxcxx.zecwear.watchface.ledger"
        // Watch Face Format version 1 needs Wear OS 4 (API 33).
        minSdk = 33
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
            // Resources are referenced only from the watch face XML; keep them all.
            isShrinkResources = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        // targetSdk stays at 36 like the other modules.
        disable += "OldTargetApi"
        // Lint cannot see references from the watch face XML (res/raw, res/xml).
        disable += "UnusedResources"
    }
}
