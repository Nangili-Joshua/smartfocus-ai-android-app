# Phase 1: Project setup

When you finish this guide, SmartFocus AI will be running on your phone with its six sections, light and dark mode, and an icon. It does not monitor anything yet. That starts in Phase 3.

## 1. What was built

- **Gradle project:** the files that tell Android Studio how to build the app and which libraries to download.
- **Theme:** the app's colours, which follow your phone's light or dark setting.
- **Navigation:** Dashboard, AI Assistant, App Monitoring, Focus Mode and Reports are in the bottom bar. Settings opens from the gear icon.
- **Placeholder screens:** each says which phase will fill it in.
- **Tests:** four automatic checks that the app opens and navigation works.

How a tap becomes a screen:

```text
MainActivity > SmartFocusTheme > SmartFocusApp (title bar, bottom bar) > SmartFocusNavHost > a screen
```

MVVM and the database are not here yet, because there is no data to manage. The first ViewModel arrives in Phase 2 and Room arrives in Phase 3.

## 2. Open the project

You do not need to paste any code. The ZIP is the complete project.

1. Install the latest stable Android Studio from <https://developer.android.com/studio>. In the setup wizard, choose **Standard**.
2. Extract `SmartFocusAI-Phase1.zip` to a short path without spaces, for example `C:\Projects`.
3. In Android Studio, choose **Open** and select the `SmartFocusAI` folder, the one that contains `settings.gradle.kts`.
4. If asked, choose **Trust Project**.
5. Wait for the Gradle sync at the bottom of the window. The first one downloads a lot, so use Wi-Fi. If Android Studio offers to install a missing SDK, accept.

If you would rather type the code yourself, section 8 lists every file with its exact folder.

## 3. Run it on your phone

1. On the phone, open **Settings > About phone** and tap **Build number** seven times.
2. Open **Developer options** and turn on **USB debugging**.
3. Connect the phone by USB and accept the **Allow USB debugging** message.
4. In Android Studio, choose your phone in the device list at the top and press the green **Run** button.

To use an emulator instead, open **Device Manager**, add a phone, and press **Run**.

## 4. Check that it works

- [ ] The app opens on **Dashboard**.
- [ ] Each of the five bottom tabs opens a different section.
- [ ] The gear icon opens **Settings**, and the arrow returns you to the section you came from.
- [ ] Back from any other tab returns to **Dashboard**.
- [ ] Turning on dark mode on the phone changes the app's colours.

To run the automatic tests, right-click `NavigationTest` in the project panel and choose **Run**. No phone is needed. The first run downloads a few hundred MB.

## 5. Dependencies

All versions are in `gradle/libs.versions.toml`.

| Library | Why it is needed |
|---|---|
| Core KTX | Kotlin-friendly Android functions |
| Activity Compose | Shows Compose screens inside the activity |
| Navigation Compose | Moves between sections and handles Back |
| Compose UI and Material 3 | Buttons, cards, colours, layout |
| JUnit, Robolectric, Compose UI Test | Tests only, not included in the app |

Room, WorkManager, LiteRT and charts will be added in the phase that first uses them.

## 6. Permissions

You are not asked for any permission in Phase 1.

If you inspect the APK, you will see `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. An Android library adds it to protect the app's own internal messages. It gives no access to your data.

Later phases will ask for Usage Access (3), Accessibility (4), and Notifications and possibly Display over other apps (6). Each will be explained before you are asked.

## 7. Common errors

| Message | Solution |
|---|---|
| Project is using an incompatible version of the Android Gradle plugin | Your Android Studio is too old. Use **Help > Check for Updates**. |
| SDK location not found | Open **Settings > Languages & Frameworks > Android SDK**, install an SDK, then sync again. |
| Failed to find target android-37.1 | On the same SDK page, install **Android SDK Platform 37.1**. |
| Minimum supported Gradle version is 9.6.0 | `gradle/wrapper/gradle-wrapper.properties` was changed. Restore `gradle-9.6.1-bin.zip`. |
| Dependency requires compiling against version 37.1 or later | `compileSdk` was lowered. Restore the block shown in `app/build.gradle.kts`. |
| Could not resolve, or status code 429 | A download failed or the server is busy. Check your connection and sync again later. |
| Unresolved reference: R | Usually an error in an XML file. Fix the first error in the **Build** window, then rebuild. |
| Phone is not in the device list | Use a USB cable that carries data, choose **File transfer** on the phone, and accept the debugging message. |
| INSTALL_FAILED_USER_RESTRICTED (Xiaomi) | Turn on **Install via USB** in Developer options. |

Android Studio may suggest newer plugin versions or a newer target SDK. You can ignore this: the versions here were built and tested together.

## 8. Every file

Paths start from the `SmartFocusAI` folder. In Android Studio, switch the project panel from **Android** to **Project** to see the same folders.

The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) is standard generated tooling, so it is not listed.

### `settings.gradle.kts`

Folder: `SmartFocusAI (project root)`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SmartFocusAI"
include(":app")
```

### `build.gradle.kts`

Folder: `SmartFocusAI (project root)`

```kotlin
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
}
```

### `gradle.properties`

Folder: `SmartFocusAI (project root)`

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
android.useAndroidX=true
kotlin.code.style=official
```

### `libs.versions.toml`

Folder: `gradle`

```toml
# Version catalog: every library version used by the project is listed in this one file.
[versions]
agp = "9.4.1"
kotlin = "2.4.21"
coreKtx = "1.20.0"
activityCompose = "1.13.1"
composeBom = "2026.12.00"
navigationCompose = "2.10.2"
junit = "4.13.2"
robolectric = "4.18.1"

[libraries]
kotlin-gradle-plugin = { module = "org.jetbrains.kotlin:kotlin-gradle-plugin", version.ref = "kotlin" }
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "coreKtx" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activityCompose" }
androidx-compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { module = "androidx.compose.ui:ui" }
androidx-compose-ui-tooling = { module = "androidx.compose.ui:ui-tooling" }
androidx-compose-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
androidx-compose-ui-test-junit4 = { module = "androidx.compose.ui:ui-test-junit4" }
androidx-compose-ui-test-manifest = { module = "androidx.compose.ui:ui-test-manifest" }
androidx-compose-material3 = { module = "androidx.compose.material3:material3" }
androidx-navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "navigationCompose" }
junit = { module = "junit:junit", version.ref = "junit" }
robolectric = { module = "org.robolectric:robolectric", version.ref = "robolectric" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

### `.gitignore`

Folder: `SmartFocusAI (project root)`

```text
.gradle/
.kotlin/
build/
/local.properties
/.idea/
*.iml
.DS_Store
captures/
# Signing keys must never be committed
*.jks
*.keystore
keystore.properties
```

### `build.gradle.kts`

Folder: `app`

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.smartfocus.ai"
    compileSdk {
        version = release(37) { minorApiLevel = 1 } // Android 17, SDK 37.1
    }

    defaultConfig {
        applicationId = "com.smartfocus.ai"
        minSdk = 26 // Android 8.0
        targetSdk = 36 // Android 16
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            // Code shrinking is configured in Phase 10, together with signing.
            isMinifyEnabled = false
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

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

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

### `AndroidManifest.xml`

Folder: `app/src/main`

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Phase 1 requests no permissions. There is deliberately no INTERNET permission:
     without it, Android itself prevents the app from sending your data anywhere. -->
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <application
        android:allowBackup="false"
        android:fullBackupContent="false"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.SmartFocus"
        tools:targetApi="31">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### `MainActivity.kt`

Folder: `app/src/main/java/com/smartfocus/ai`

```kotlin
package com.smartfocus.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.smartfocus.ai.ui.SmartFocusApp
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/** The app's only activity. Every screen is a Compose function shown inside it. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartFocusTheme {
                SmartFocusApp()
            }
        }
    }
}
```

### `SmartFocusApp.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui`

```kotlin
package com.smartfocus.ai.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.navigation.SmartFocusNavHost
import com.smartfocus.ai.ui.navigation.TopLevelDestination
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/** The app frame: title bar on top, current screen in the middle, navigation at the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartFocusApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = TopLevelDestination.entries
        .find { it.route == backStackEntry?.destination?.route }
        ?: TopLevelDestination.Dashboard
    val inSettings = current == TopLevelDestination.Settings

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(current.title)) },
                navigationIcon = {
                    if (inSettings) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.nav_back))
                        }
                    }
                },
                actions = {
                    if (!inSettings) {
                        IconButton(onClick = { navController.openSettings() }) {
                            Icon(
                                painterResource(TopLevelDestination.Settings.icon),
                                stringResource(TopLevelDestination.Settings.label),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!inSettings) {
                NavigationBar {
                    TopLevelDestination.bottomBarItems.forEach { destination ->
                        NavigationBarItem(
                            selected = destination == current,
                            onClick = { navController.openTab(destination) },
                            icon = {
                                // The label below already names the item for screen readers.
                                Icon(painterResource(destination.icon), contentDescription = null)
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.label),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        SmartFocusNavHost(
            navController = navController,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

/** Opens a bottom-bar section without stacking copies; Back always returns to the dashboard first. */
private fun NavHostController.openTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Opens Settings on top of the current section, so Back returns to where you were. */
private fun NavHostController.openSettings() {
    navigate(TopLevelDestination.Settings.route) { launchSingleTop = true }
}

@Preview
@Composable
private fun SmartFocusAppPreview() {
    SmartFocusTheme { SmartFocusApp() }
}
```

### `Color.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/theme`

```kotlin
package com.smartfocus.ai.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val LightColors = lightColorScheme(
    primary = Color(0xFF0B5C5A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBFE9E5),
    onPrimaryContainer = Color(0xFF00201F),
    secondary = Color(0xFF4A6361),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE8E5),
    onSecondaryContainer = Color(0xFF06201E),
    tertiary = Color(0xFF8A5100),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2C1600),
    background = Color(0xFFF6FAF9),
    onBackground = Color(0xFF171D1C),
    surface = Color(0xFFF6FAF9),
    onSurface = Color(0xFF171D1C),
    surfaceVariant = Color(0xFFDAE5E3),
    onSurfaceVariant = Color(0xFF3F4948),
    surfaceContainerLow = Color(0xFFF0F5F3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEAEFEE),
    surfaceContainerHigh = Color(0xFFE4EAE8),
    surfaceContainerHighest = Color(0xFFDFE6E4),
    outline = Color(0xFF6F7978),
    outlineVariant = Color(0xFFBEC9C7),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF84D4CF),
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF00504D),
    onPrimaryContainer = Color(0xFFBFE9E5),
    secondary = Color(0xFFB1CCC9),
    onSecondary = Color(0xFF1C3533),
    secondaryContainer = Color(0xFF334B49),
    onSecondaryContainer = Color(0xFFCDE8E5),
    tertiary = Color(0xFFFFB870),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFF0F1514),
    onBackground = Color(0xFFDEE4E2),
    surface = Color(0xFF0F1514),
    onSurface = Color(0xFFDEE4E2),
    surfaceVariant = Color(0xFF3F4948),
    onSurfaceVariant = Color(0xFFBEC9C7),
    surfaceContainerLow = Color(0xFF171D1C),
    surfaceContainerLowest = Color(0xFF0A0F0F),
    surfaceContainer = Color(0xFF1B2120),
    surfaceContainerHigh = Color(0xFF252B2A),
    surfaceContainerHighest = Color(0xFF303635),
    outline = Color(0xFF899391),
    outlineVariant = Color(0xFF3F4948),
)
```

### `Theme.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/theme`

```kotlin
package com.smartfocus.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Applies the SmartFocus colours. Follows the phone's light/dark setting by default. */
@Composable
fun SmartFocusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
```

### `TopLevelDestination.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/navigation`

```kotlin
package com.smartfocus.ai.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.smartfocus.ai.R

/** The six main sections of the app. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val label: Int,
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
) {
    Dashboard("dashboard", R.string.nav_dashboard, R.string.title_dashboard, R.drawable.ic_nav_dashboard),
    Assistant("assistant", R.string.nav_assistant, R.string.title_assistant, R.drawable.ic_nav_assistant),
    Monitoring("monitoring", R.string.nav_monitoring, R.string.title_monitoring, R.drawable.ic_nav_monitoring),
    Focus("focus", R.string.nav_focus, R.string.title_focus, R.drawable.ic_nav_focus),
    Reports("reports", R.string.nav_reports, R.string.title_reports, R.drawable.ic_nav_reports),
    Settings("settings", R.string.nav_settings, R.string.title_settings, R.drawable.ic_nav_settings),
    ;

    companion object {
        /** Five items is the most that fit a phone, so Settings opens from the top bar instead. */
        val bottomBarItems = entries - Settings
    }
}
```

### `SmartFocusNavHost.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/navigation`

```kotlin
package com.smartfocus.ai.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.smartfocus.ai.ui.assistant.AssistantScreen
import com.smartfocus.ai.ui.dashboard.DashboardScreen
import com.smartfocus.ai.ui.focus.FocusScreen
import com.smartfocus.ai.ui.monitoring.MonitoringScreen
import com.smartfocus.ai.ui.reports.ReportsScreen
import com.smartfocus.ai.ui.settings.SettingsScreen

/** Connects each route to the screen it opens. */
@Composable
fun SmartFocusNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.Dashboard.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.Dashboard.route) { DashboardScreen() }
        composable(TopLevelDestination.Assistant.route) { AssistantScreen() }
        composable(TopLevelDestination.Monitoring.route) { MonitoringScreen() }
        composable(TopLevelDestination.Focus.route) { FocusScreen() }
        composable(TopLevelDestination.Reports.route) { ReportsScreen() }
        composable(TopLevelDestination.Settings.route) { SettingsScreen() }
    }
}
```

### `PlaceholderScreen.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R

/** Temporary screen content that says what will be built here and in which phase. */
@Composable
fun PlaceholderScreen(phase: Int, @StringRes description: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.placeholder_phase, phase),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(description),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}
```

### `AssistantScreen.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/assistant`

```kotlin
package com.smartfocus.ai.ui.assistant

import androidx.compose.runtime.Composable
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.PlaceholderScreen

@Composable
fun AssistantScreen() {
    PlaceholderScreen(phase = 8, description = R.string.placeholder_assistant)
}
```

### `DashboardScreen.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.runtime.Composable
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.PlaceholderScreen

@Composable
fun DashboardScreen() {
    PlaceholderScreen(phase = 2, description = R.string.placeholder_dashboard)
}
```

### `FocusScreen.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/focus`

```kotlin
package com.smartfocus.ai.ui.focus

import androidx.compose.runtime.Composable
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.PlaceholderScreen

@Composable
fun FocusScreen() {
    PlaceholderScreen(phase = 7, description = R.string.placeholder_focus)
}
```

### `MonitoringScreen.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/monitoring`

```kotlin
package com.smartfocus.ai.ui.monitoring

import androidx.compose.runtime.Composable
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.PlaceholderScreen

@Composable
fun MonitoringScreen() {
    PlaceholderScreen(phase = 3, description = R.string.placeholder_monitoring)
}
```

### `ReportsScreen.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/reports`

```kotlin
package com.smartfocus.ai.ui.reports

import androidx.compose.runtime.Composable
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.PlaceholderScreen

@Composable
fun ReportsScreen() {
    PlaceholderScreen(phase = 8, description = R.string.placeholder_reports)
}
```

### `SettingsScreen.kt`

Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import androidx.compose.runtime.Composable
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.PlaceholderScreen

@Composable
fun SettingsScreen() {
    PlaceholderScreen(phase = 6, description = R.string.placeholder_settings)
}
```

### `ic_back.xml`

Folder: `app/src/main/res/drawable`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960"
    android:autoMirrored="true">
  <path
      android:fillColor="@android:color/white"
      android:pathData="M313,520L537,744L480,800L160,480L480,160L537,216L313,440L800,440L800,520L313,520Z"/>
</vector>
```

### `ic_launcher_foreground.xml`

Folder: `app/src/main/res/drawable`

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- A focus target: outer ring plus centre dot. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:pathData="M54,34a20,20 0,1 0,0 40a20,20 0,1 0,0 -40"
        android:strokeWidth="5"
        android:strokeColor="#FFFFFF" />
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M54,45a9,9 0,1 0,0 18a9,9 0,1 0,0 -18" />
</vector>
```

### `ic_nav_assistant.xml`

Folder: `app/src/main/res/drawable`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960">
  <path
      android:fillColor="@android:color/white"
      android:pathData="M880,880L720,720L320,720Q287,720 263.5,696.5Q240,673 240,640L240,600L680,600Q713,600 736.5,576.5Q760,553 760,520L760,240L800,240Q833,240 856.5,263.5Q880,287 880,320L880,880ZM160,487L207,440L600,440Q600,440 600,440Q600,440 600,440L600,160Q600,160 600,160Q600,160 600,160L160,160Q160,160 160,160Q160,160 160,160L160,487ZM80,680L80,160Q80,127 103.5,103.5Q127,80 160,80L600,80Q633,80 656.5,103.5Q680,127 680,160L680,440Q680,473 656.5,496.5Q633,520 600,520L240,520L80,680ZM160,440L160,160Q160,160 160,160Q160,160 160,160L160,160Q160,160 160,160Q160,160 160,160L160,440Q160,440 160,440Q160,440 160,440L160,440Z"/>
</vector>
```

### `ic_nav_dashboard.xml`

Folder: `app/src/main/res/drawable`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960">
  <path
      android:fillColor="@android:color/white"
      android:pathData="M520,360L520,120L840,120L840,360L520,360ZM120,520L120,120L440,120L440,520L120,520ZM520,840L520,440L840,440L840,840L520,840ZM120,840L120,600L440,600L440,840L120,840ZM200,440L360,440L360,200L200,200L200,440ZM600,760L760,760L760,520L600,520L600,760ZM600,280L760,280L760,200L600,200L600,280ZM200,760L360,760L360,680L200,680L200,760ZM360,440L360,440L360,440L360,440ZM600,280L600,280L600,280L600,280ZM600,520L600,520L600,520L600,520ZM360,680L360,680L360,680L360,680Z"/>
</vector>
```

### `ic_nav_focus.xml`

Folder: `app/src/main/res/drawable`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960">
  <path
      android:fillColor="@android:color/white"
      android:pathData="M272,800Q242,800 221,779Q200,758 200,728Q200,707 212,688.5Q224,670 244,662L400,600L400,510Q346,573 274.5,606.5Q203,640 120,640L120,560Q188,560 243.5,532Q299,504 344,452L398,388Q410,374 426,367Q442,360 460,360L500,360Q518,360 534,367Q550,374 562,388L616,452Q661,504 716.5,532Q772,560 840,560L840,640Q757,640 685.5,606.5Q614,573 560,510L560,600L716,662Q736,670 748,688.5Q760,707 760,728Q760,758 739,779Q718,800 688,800L400,800L400,780Q400,754 417,737Q434,720 460,720L580,720Q589,720 594.5,714.5Q600,709 600,700Q600,691 594.5,685.5Q589,680 580,680L460,680Q418,680 389,709Q360,738 360,780L360,800L272,800ZM423.5,296.5Q400,273 400,240Q400,207 423.5,183.5Q447,160 480,160Q513,160 536.5,183.5Q560,207 560,240Q560,273 536.5,296.5Q513,320 480,320Q447,320 423.5,296.5Z"/>
</vector>
```

### `ic_nav_monitoring.xml`

Folder: `app/src/main/res/drawable`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960"
    android:autoMirrored="true">
  <path
      android:fillColor="@android:color/white"
      android:pathData="M120,840L120,760L200,680L200,840L120,840ZM280,840L280,600L360,520L360,520L360,840L280,840ZM440,840L440,520L520,601L520,840L440,840ZM600,840L600,601L680,521L680,840L600,840ZM760,840L760,440L840,360L840,840L760,840ZM120,633L120,520L400,240L560,400L840,120L840,233L560,513L400,353L120,633Z"/>
</vector>
```

### `ic_nav_reports.xml`

Folder: `app/src/main/res/drawable`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960">
  <path
      android:fillColor="@android:color/white"
      android:pathData="M640,800L640,520L800,520L800,800L640,800ZM400,800L400,160L560,160L560,800L400,800ZM160,800L160,360L320,360L320,800L160,800Z"/>
</vector>
```

### `ic_nav_settings.xml`

Folder: `app/src/main/res/drawable`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960">
  <path
      android:fillColor="@android:color/white"
      android:pathData="M370,880L354,752Q341,747 329.5,740Q318,733 307,725L188,775L78,585L181,507Q180,500 180,493.5Q180,487 180,480Q180,473 180,466.5Q180,460 181,453L78,375L188,185L307,235Q318,227 330,220Q342,213 354,208L370,80L590,80L606,208Q619,213 630.5,220Q642,227 653,235L772,185L882,375L779,453Q780,460 780,466.5Q780,473 780,480Q780,487 780,493.5Q780,500 778,507L881,585L771,775L653,725Q642,733 630,740Q618,747 606,752L590,880L370,880ZM440,800L519,800L533,694Q564,686 590.5,670.5Q617,655 639,633L738,674L777,606L691,541Q696,527 698,511.5Q700,496 700,480Q700,464 698,448.5Q696,433 691,419L777,354L738,286L639,328Q617,305 590.5,289.5Q564,274 533,266L520,160L441,160L427,266Q396,274 369.5,289.5Q343,305 321,327L222,286L183,354L269,418Q264,433 262,448Q260,463 260,480Q260,496 262,511Q264,526 269,541L183,606L222,674L321,632Q343,655 369.5,670.5Q396,686 427,694L440,800ZM482,620Q540,620 581,579Q622,538 622,480Q622,422 581,381Q540,340 482,340Q423,340 382.5,381Q342,422 342,480Q342,538 382.5,579Q423,620 482,620ZM480,480L480,480Q480,480 480,480Q480,480 480,480L480,480L480,480L480,480Q480,480 480,480Q480,480 480,480Q480,480 480,480Q480,480 480,480L480,480L480,480L480,480Q480,480 480,480Q480,480 480,480L480,480L480,480L480,480Q480,480 480,480Q480,480 480,480L480,480L480,480L480,480Q480,480 480,480Q480,480 480,480Q480,480 480,480Q480,480 480,480L480,480L480,480L480,480Q480,480 480,480Q480,480 480,480L480,480Z"/>
</vector>
```

### `ic_launcher.xml`

Folder: `app/src/main/res/mipmap-anydpi`

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

### `colors.xml`

Folder: `app/src/main/res/values-night`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="window_background">#0F1514</color>
</resources>
```

### `colors.xml`

Folder: `app/src/main/res/values`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="launcher_background">#0B5C5A</color>
    <!-- Shown for a moment while the app starts. Matches the background in Color.kt. -->
    <color name="window_background">#F6FAF9</color>
</resources>
```

### `strings.xml`

Folder: `app/src/main/res/values`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">SmartFocus AI</string>

    <!-- Bottom navigation labels: keep them short, five must fit side by side -->
    <string name="nav_dashboard">Home</string>
    <string name="nav_assistant">Assistant</string>
    <string name="nav_monitoring">Apps</string>
    <string name="nav_focus">Focus</string>
    <string name="nav_reports">Reports</string>
    <!-- Read aloud for the gear icon in the top bar -->
    <string name="nav_settings">Settings</string>
    <string name="nav_back">Back</string>

    <!-- Screen titles -->
    <string name="title_dashboard">Dashboard</string>
    <string name="title_assistant">AI Assistant</string>
    <string name="title_monitoring">App Monitoring</string>
    <string name="title_focus">Focus Mode</string>
    <string name="title_reports">Reports</string>
    <string name="title_settings">Settings</string>

    <!-- Temporary text, removed as each phase replaces its screen -->
    <string name="placeholder_phase">Coming in Phase %1$d</string>
    <string name="placeholder_dashboard">Your screen time, productive time and daily discipline score will appear here.</string>
    <string name="placeholder_assistant">Your assistant will review your day and suggest better habits here.</string>
    <string name="placeholder_monitoring">Time spent in each app, grouped by category, will appear here.</string>
    <string name="placeholder_focus">Focus sessions, daily limits and rest periods will be set up here.</string>
    <string name="placeholder_reports">Daily, weekly and monthly reports, with PDF and CSV export, will appear here.</string>
    <string name="placeholder_settings">Monitoring, blocking, privacy and data deletion controls will appear here.</string>
</resources>
```

### `themes.xml`

Folder: `app/src/main/res/values`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Used only until Compose draws its first frame. The real theme is in Theme.kt. -->
    <style name="Theme.SmartFocus" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/window_background</item>
    </style>
</resources>
```

### `data_extraction_rules.xml`

Folder: `app/src/main/res/xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Keeps usage history out of cloud backups and phone-to-phone transfers (Android 12+). -->
<data-extraction-rules>
    <cloud-backup>
        <exclude domain="root" />
        <exclude domain="file" />
        <exclude domain="database" />
        <exclude domain="sharedpref" />
        <exclude domain="external" />
    </cloud-backup>
    <device-transfer>
        <exclude domain="root" />
        <exclude domain="file" />
        <exclude domain="database" />
        <exclude domain="sharedpref" />
        <exclude domain="external" />
    </device-transfer>
</data-extraction-rules>
```

### `NavigationTest.kt`

Folder: `app/src/test/java/com/smartfocus/ai`

```kotlin
package com.smartfocus.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.smartfocus.ai.ui.navigation.TopLevelDestination
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Starts the real MainActivity on the computer (no phone needed) and taps through it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val descriptions = mapOf(
        TopLevelDestination.Dashboard to R.string.placeholder_dashboard,
        TopLevelDestination.Assistant to R.string.placeholder_assistant,
        TopLevelDestination.Monitoring to R.string.placeholder_monitoring,
        TopLevelDestination.Focus to R.string.placeholder_focus,
        TopLevelDestination.Reports to R.string.placeholder_reports,
        TopLevelDestination.Settings to R.string.placeholder_settings,
    )

    private fun tab(destination: TopLevelDestination) =
        rule.onNode(hasText(rule.activity.getString(destination.label)) and hasClickAction())

    private fun assertScreenShown(destination: TopLevelDestination) {
        rule.onNodeWithText(rule.activity.getString(descriptions.getValue(destination))).assertIsDisplayed()
    }

    private fun tapIcon(description: Int) {
        rule.onNodeWithContentDescription(rule.activity.getString(description)).performClick()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    }

    @Test
    fun appOpensOnDashboard() {
        tab(TopLevelDestination.Dashboard).assertIsSelected()
        assertScreenShown(TopLevelDestination.Dashboard)
    }

    @Test
    fun everyTabOpensItsOwnScreen() {
        TopLevelDestination.bottomBarItems.reversed().forEach { destination ->
            tab(destination).performClick()
            tab(destination).assertIsSelected()
            assertScreenShown(destination)
        }
    }

    @Test
    fun backReturnsToDashboard() {
        tab(TopLevelDestination.Reports).performClick()
        tab(TopLevelDestination.Focus).performClick()
        pressBack()
        assertScreenShown(TopLevelDestination.Dashboard)
    }

    @Test
    fun settingsReturnsToTheSectionItWasOpenedFrom() {
        tab(TopLevelDestination.Reports).performClick()
        tapIcon(R.string.nav_settings)
        assertScreenShown(TopLevelDestination.Settings)
        tapIcon(R.string.nav_back)
        assertScreenShown(TopLevelDestination.Reports)
    }
}
```
