plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit)
}

tasks.test {
    // The repository hygiene test scans tracked sources from the project root.
    systemProperty("zecwear.rootDir", rootDir.absolutePath)
}
