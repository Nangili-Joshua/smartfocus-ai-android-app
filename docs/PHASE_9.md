# Phase 9: Testing and optimisation

## 1. What was done

| Area | Result |
|---|---|
| Size | Unused code and resources are removed from the release build (R8). The APK is about 16 MB instead of 29 MB. Most of what is left is the engine that runs the title classifier, for three kinds of processor. |
| Battery | The screen is only examined while one of your chosen apps is open. History is copied four times a day. There is no permanent background service of our own besides screen detection. |
| Safety | The cover disappears by itself if SmartFocus cannot confirm for a few seconds that the interrupted app is still open. The phone can never be stuck behind it. |
| Large text | Numbers use one column when text is very large. |
| Automatic tests | They cover the score, reports, detection rules, title classifier, blocking rules, focus plans, database upgrades and screens. |

## 2. Run the tests yourself

In Android Studio, right-click `app/src/test/java` and choose **Run 'Tests in java'**. Or in the terminal:

```bash
./gradlew testDebugUnitTest lintDebug
```

On Windows, write `gradlew` instead of `./gradlew`. No phone is needed.

## 3. What only your phone can show

The real YouTube, Instagram and Facebook could not be tested here. Please check:

| Check | Expected |
|---|---|
| Watch Shorts, Reels or Facebook videos longer than the waiting time | SmartFocus interrupts you |
| Watch a normal, long video | It is not called a short video |
| Read a chat in Instagram | Nothing happens |
| Press Home while the cover is shown | The cover disappears within a few seconds |
| Restart the phone, then watch short videos | Detection still works |
| Use the phone for a day | SmartFocus is not near the top of **Settings > Battery** |

If something is not recognised: **Settings** > **Test it** > **Copy technical details**. They contain names of screen parts, not your content.

## 4. New and changed files

### `build.gradle.kts`

**Changed** · Folder: `app`

```kotlin
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Your own signing key, if you made one (docs/PHASE_10.md). The file must never be shared.
val keystoreFile = rootProject.file("keystore.properties")

android {
    namespace = "com.smartfocus.ai"
    compileSdk {
        version = release(37) { minorApiLevel = 1 } // Android 17, SDK 37.1
    }

    defaultConfig {
        applicationId = "com.smartfocus.ai"
        minSdk = 26 // Android 8.0
        targetSdk = 36 // Android 16
        versionCode = 10
        versionName = "1.0.0"

        // The two kinds of phone processor, and x86_64 for the emulator.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                val keys = Properties().apply { keystoreFile.inputStream().use(::load) }
                storeFile = rootProject.file(keys.getProperty("storeFile"))
                storePassword = keys.getProperty("storePassword")
                keyAlias = keys.getProperty("keyAlias")
                keyPassword = keys.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Removes unused code and resources, which makes the app much smaller and faster.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Without your own key the debug key is used: fine on your own phone, not for a store.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        // Lets Robolectric tests read the app's strings and icons.
        unitTests.isIncludeAndroidResources = true
    }
}

room {
    // Room saves a description of each database version here. Later versions need it so that
    // updating the app keeps your history.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.litert) // Runs the title classifier on the phone

    // The Compose BOM chooses matching versions for every Compose library below.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
```

### `proguard-rules.pro`

**New** · Folder: `app`

```text
# The title classifier's native code looks up these classes by name.
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# Keeps line numbers, so that error reports can be traced back to the source.
-keepattributes SourceFile,LineNumberTable
```
