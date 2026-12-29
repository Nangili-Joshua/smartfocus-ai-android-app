// Top-level build file. Plugins are declared here once and applied in app/build.gradle.kts.
buildscript {
    dependencies {
        // Android Gradle Plugin 9 compiles Kotlin itself. This line selects the Kotlin version
        // it uses, which must match the Compose compiler plugin below.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
