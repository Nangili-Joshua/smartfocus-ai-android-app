# Phase 2: Dashboard

The dashboard now shows a discipline score, a seven-day chart, six key numbers and time per category. **All numbers are samples**, and a notice on the screen says so. Phase 3 replaces them with your real phone use.

## 1. What was built

| Part | What it does |
|---|---|
| Score card | Shows the daily score, the change since the day before, and a message. **How it works** explains the score. |
| Last 7 days | One column per day, split into productive, neutral and unproductive time. Tap a day and the whole dashboard shows that day. |
| Six tiles | Screen time, focus sessions, productive and unproductive time, distractions detected and interrupted |
| Time by category | All seven categories, longest first, including educational and entertainment time |

### The discipline score

| Points | Rule |
|---|---|
| Up to 60, balance | Productive time as a share of productive + unproductive time |
| Up to 40, restraint | All 40 with no unproductive time, falling to 0 at two hours |

Example: 60 productive and 60 unproductive minutes give 30 + 20 = **50**. Calls and messages are neutral and do not count. To change the rule, edit `DisciplineScore.kt`.

### How the parts connect (MVVM)

```text
UsageRepository > DashboardViewModel > DashboardUiState > DashboardScreen
   (the data)      (prepares it)       (what to show)      (draws it)
```

The screen does not know that the data is made up. In Phase 3, a real repository replaces `SampleUsageRepository` in `SmartFocusApplication.kt`, and the dashboard code stays the same.

## 2. Update your project

You do not need to paste any code. If you have not changed the Phase 1 code:

1. Close the project in Android Studio.
2. Rename your old `SmartFocusAI` folder to `SmartFocusAI-Phase1`, as a backup.
3. Extract `SmartFocusAI-Phase2.zip` in the same place.
4. Open the new `SmartFocusAI` folder, wait for the sync, and press **Run**.

The app updates on your phone; you do not need to uninstall it. If you did change the code, copy the files from section 7 into your project instead. Files marked **New** must be created; files marked **Changed** replace the old version completely.

## 3. Check that it works

- [ ] The orange notice says the numbers are samples.
- [ ] Tapping another day in the chart changes the date, score, tiles and categories.
- [ ] The selected day stays selected after you rotate the phone.
- [ ] **How it works** opens and closes the explanation.
- [ ] The dashboard is readable in dark mode.

To run all automatic tests, right-click the `app/src/test/java` folder and choose **Run 'All Tests'**.

## 4. Dependencies

| Library | Why it is needed |
|---|---|
| Lifecycle ViewModel Compose | Connects a ViewModel to a screen |
| Lifecycle Runtime Compose | Stops updating the screen while the app is in the background |

No chart library was added. The two charts are small enough to draw with Compose itself, which keeps the app light.

## 5. Permissions

None. Usage Access comes in Phase 3.

## 6. Common errors

| Message | Solution |
|---|---|
| Unresolved reference: lifecycle | Update both `gradle/libs.versions.toml` and `app/build.gradle.kts`, then sync Gradle. |
| `ClassCastException`: Application cannot be cast to SmartFocusApplication | `AndroidManifest.xml` is missing `android:name=".SmartFocusApplication"`. |
| Unresolved reference: `score_title`, or another string name | Replace `strings.xml` with the new version. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed copy was built on a different computer, for example from the ready-made APK. Uninstall it, then press **Run** again. |
| Android Studio still shows the old screen | Choose **Build > Clean Project**, then **Run**. |

## 7. New and changed files

Paths start from the `SmartFocusAI` folder.

### `libs.versions.toml`

**Changed** · Folder: `gradle`

```toml
# Version catalog: every library version used by the project is listed in this one file.
[versions]
agp = "9.4.1"
kotlin = "2.4.21"
coreKtx = "1.20.0"
activityCompose = "1.13.1"
lifecycle = "2.11.1"
composeBom = "2026.12.00"
navigationCompose = "2.10.2"
junit = "4.13.2"
robolectric = "4.18.1"

[libraries]
kotlin-gradle-plugin = { module = "org.jetbrains.kotlin:kotlin-gradle-plugin", version.ref = "kotlin" }
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "coreKtx" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activityCompose" }
androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }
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

### `build.gradle.kts`

**Changed** · Folder: `app`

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
        versionCode = 2
        versionName = "0.2.0"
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
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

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

**Changed** · Folder: `app/src/main`

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- The app requests no permissions yet. There is deliberately no INTERNET permission:
     without it, Android itself prevents the app from sending your data anywhere. -->
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <application
        android:name=".SmartFocusApplication"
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

### `SmartFocusApplication.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai`

```kotlin
package com.smartfocus.ai

import android.app.Application
import com.smartfocus.ai.data.usage.SampleUsageRepository
import com.smartfocus.ai.data.usage.UsageRepository

/** Created once when the app starts. Holds the objects that several screens share. */
class SmartFocusApplication : Application() {
    val usageRepository: UsageRepository by lazy { SampleUsageRepository() }
}
```

### `DayUsage.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import java.time.LocalDate
import kotlin.time.Duration

/** How a kind of phone use affects your discipline score. */
enum class UsageKind { Productive, Neutral, Unproductive }

/** The app categories, each counted as productive, neutral or unproductive. */
enum class AppCategory(val kind: UsageKind) {
    Educational(UsageKind.Productive),
    Research(UsageKind.Productive),
    Productivity(UsageKind.Productive),
    Communication(UsageKind.Neutral),
    Entertainment(UsageKind.Unproductive),
    SocialMedia(UsageKind.Unproductive),
    Unproductive(UsageKind.Unproductive),
}

/** Everything the app knows about one day of phone use. */
data class DayUsage(
    val date: LocalDate,
    val timeByCategory: Map<AppCategory, Duration>,
    val focusTime: Duration,
    val distractionsDetected: Int,
    val distractionsInterrupted: Int,
) {
    val screenTime: Duration = timeByCategory.values.fold(Duration.ZERO, Duration::plus)

    fun timeFor(kind: UsageKind): Duration =
        timeByCategory.filterKeys { it.kind == kind }.values.fold(Duration.ZERO, Duration::plus)
}
```

### `DisciplineScore.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** Unproductive time at which the second part of the score reaches zero. */
private val UNPRODUCTIVE_CEILING = 2.hours

/**
 * The daily discipline score, from 0 to 100, or null when no phone use was recorded.
 *
 * - Up to 60 points for balance: productive time as a share of productive + unproductive time.
 * - Up to 40 points for restraint: all 40 with no unproductive time, falling to 0 at two hours.
 *
 * Neutral time, such as calls and messages, neither helps nor hurts.
 */
fun DayUsage.disciplineScore(): Int? {
    if (screenTime == Duration.ZERO) return null

    val productive = timeFor(UsageKind.Productive)
    val unproductive = timeFor(UsageKind.Unproductive)
    val judged = productive + unproductive

    val balance = if (judged == Duration.ZERO) 1.0 else productive / judged
    val restraint = (1.0 - unproductive / UNPRODUCTIVE_CEILING).coerceAtLeast(0.0)
    return (60 * balance + 40 * restraint).roundToInt()
}
```

### `SampleUsageRepository.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Made-up numbers for building the dashboard. Phase 3 replaces this with real usage. */
class SampleUsageRepository : UsageRepository {
    override val isSampleData = true

    override fun lastSevenDays(): Flow<List<DayUsage>> = flow {
        val today = LocalDate.now()
        emit(
            listOf(
                day(today.minusDays(6), 35, 20, 40, 45, 70, 85, 30, focus = 25, detected = 14, interrupted = 5),
                day(today.minusDays(5), 50, 35, 45, 40, 55, 60, 20, focus = 50, detected = 11, interrupted = 6),
                day(today.minusDays(4), 65, 40, 60, 50, 40, 45, 15, focus = 75, detected = 9, interrupted = 6),
                day(today.minusDays(3), 40, 15, 30, 55, 80, 70, 25, focus = 25, detected = 13, interrupted = 7),
                day(today.minusDays(2), 75, 50, 55, 35, 30, 35, 10, focus = 100, detected = 7, interrupted = 6),
                day(today.minusDays(1), 80, 45, 70, 40, 25, 25, 10, focus = 100, detected = 6, interrupted = 5),
                day(today, 70, 40, 35, 25, 20, 15, 5, focus = 75, detected = 4, interrupted = 4),
            ),
        )
    }

    private fun day(
        date: LocalDate,
        vararg categoryMinutes: Int,
        focus: Int,
        detected: Int,
        interrupted: Int,
    ) = DayUsage(
        date = date,
        timeByCategory = AppCategory.entries.zip(categoryMinutes.map { it.minutes }).toMap(),
        focusTime = focus.minutes,
        distractionsDetected = detected,
        distractionsInterrupted = interrupted,
    )
}
```

### `UsageRepository.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import kotlinx.coroutines.flow.Flow

/** Where screens get usage data from. They do not know whether it is real or sample data. */
interface UsageRepository {
    /** True while the numbers are made up, so the screen can say so. */
    val isSampleData: Boolean

    /** The last seven days, oldest first, ending today. */
    fun lastSevenDays(): Flow<List<DayUsage>>
}
```

### `Formatting.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.smartfocus.ai.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.time.Duration

/** For example "3h 25m", "2h" or "40m". */
@Composable
fun formatDuration(duration: Duration): String {
    val hours = duration.inWholeHours.toInt()
    val minutes = (duration.inWholeMinutes % 60).toInt()
    return when {
        hours == 0 -> stringResource(R.string.duration_minutes, minutes)
        minutes == 0 -> stringResource(R.string.duration_hours, hours)
        else -> stringResource(R.string.duration_hours_minutes, hours, minutes)
    }
}

/** For example "Tuesday, 29 December", in the order your language uses. */
@Composable
fun formatDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}
```

### `PlaceholderScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
        SectionCard(modifier = Modifier.fillMaxWidth()) {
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
```

### `SectionCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The standard card used on every screen. */
@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}
```

### `UsageLabels.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.UsageKind

@get:StringRes
val UsageKind.label: Int
    get() = when (this) {
        UsageKind.Productive -> R.string.kind_productive
        UsageKind.Neutral -> R.string.kind_neutral
        UsageKind.Unproductive -> R.string.kind_unproductive
    }

@get:StringRes
val AppCategory.label: Int
    get() = when (this) {
        AppCategory.Educational -> R.string.category_educational
        AppCategory.Research -> R.string.category_research
        AppCategory.Productivity -> R.string.category_productivity
        AppCategory.Communication -> R.string.category_communication
        AppCategory.Entertainment -> R.string.category_entertainment
        AppCategory.SocialMedia -> R.string.category_social_media
        AppCategory.Unproductive -> R.string.category_unproductive
    }
```

### `CategoryCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.label
import com.smartfocus.ai.ui.theme.LocalUsageColors
import kotlin.time.Duration

/** Time per category, longest first. Bar colours mean the same as in the week chart. */
@Composable
fun CategoryCard(day: DayUsage, modifier: Modifier = Modifier) {
    val categories = AppCategory.entries
        .map { it to (day.timeByCategory[it] ?: Duration.ZERO) }
        .sortedByDescending { it.second }
    val longest = categories.first().second

    SectionCard(modifier) {
        Text(stringResource(R.string.categories_title), style = MaterialTheme.typography.titleMedium)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            categories.forEach { (category, time) ->
                CategoryRow(category, time, longest)
            }
        }
    }
}

@Composable
private fun CategoryRow(category: AppCategory, time: Duration, longest: Duration) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(category.label),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(formatDuration(time), style = MaterialTheme.typography.bodyMedium)
        }
        if (time > Duration.ZERO) {
            Box(
                Modifier
                    .fillMaxWidth((time / longest).toFloat())
                    .height(8.dp)
                    .background(
                        color = LocalUsageColors.current.of(category.kind),
                        shape = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp),
                    ),
            )
        }
    }
}
```

### `DashboardScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.theme.SmartFocusTheme
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes

@Composable
fun DashboardScreen(viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    state?.let { DashboardContent(it, onSelectDay = viewModel::selectDay) }
}

@Composable
private fun DashboardContent(state: DashboardUiState, onSelectDay: (LocalDate) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (state.isSampleData) SampleDataNotice()
        Text(
            text = if (state.isLatestDay) stringResource(R.string.today) else formatDate(state.selected.date),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        ScoreCard(state, Modifier.fillMaxWidth())
        WeekChart(state.days, state.selected.date, onSelectDay, Modifier.fillMaxWidth())
        StatTiles(state.selected)
        CategoryCard(state.selected, Modifier.fillMaxWidth())
    }
}

@Composable
private fun SampleDataNotice() {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.sample_notice),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun DashboardPreview() {
    val today = LocalDate.of(2026, 1, 7)
    val days = (6L downTo 0L).map { daysAgo ->
        DayUsage(
            date = today.minusDays(daysAgo),
            timeByCategory = AppCategory.entries.associateWith { (20 + 5 * daysAgo).minutes },
            focusTime = 50.minutes,
            distractionsDetected = 6,
            distractionsInterrupted = 4,
        )
    }
    SmartFocusTheme {
        dashboardState(days, selectedDate = null, isSampleData = true)?.let { DashboardContent(it) {} }
    }
}
```

### `DashboardUiState.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.disciplineScore
import java.time.LocalDate

/** Everything the dashboard needs in order to draw itself. */
data class DashboardUiState(
    val days: List<DayUsage>,
    val selected: DayUsage,
    val score: Int?,
    /** Points gained or lost since the day before, or null when there is nothing to compare. */
    val scoreChange: Int?,
    val isSampleData: Boolean,
) {
    val isLatestDay: Boolean = selected == days.last()
}

/** Shows [selectedDate], or the latest day when nothing is selected. Returns null without data. */
fun dashboardState(
    days: List<DayUsage>,
    selectedDate: LocalDate?,
    isSampleData: Boolean,
): DashboardUiState? {
    val selected = days.find { it.date == selectedDate } ?: days.lastOrNull() ?: return null
    val score = selected.disciplineScore()
    val previousScore = days.find { it.date == selected.date.minusDays(1) }?.disciplineScore()
    return DashboardUiState(
        days = days,
        selected = selected,
        score = score,
        scoreChange = if (score != null && previousScore != null) score - previousScore else null,
        isSampleData = isSampleData,
    )
}
```

### `DashboardViewModel.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.usage.UsageRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Prepares dashboard data and remembers the selected day, even when the phone is rotated. */
class DashboardViewModel(repository: UsageRepository) : ViewModel() {
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    /** Null until the first data arrives. */
    val uiState: StateFlow<DashboardUiState?> =
        combine(repository.lastSevenDays(), selectedDate) { days, date ->
            dashboardState(days, date, repository.isSampleData)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    fun selectDay(date: LocalDate) {
        selectedDate.value = date
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                DashboardViewModel(app.usageRepository)
            }
        }
    }
}
```

### `ScoreCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.math.abs

/** The discipline score, a short message, and an explanation of how the score is worked out. */
@Composable
fun ScoreCard(state: DashboardUiState, modifier: Modifier = Modifier) {
    var showExplanation by rememberSaveable { mutableStateOf(false) }

    SectionCard(modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScoreRing(state.score)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.score_title), style = MaterialTheme.typography.titleMedium)
                state.scoreChange?.let {
                    Text(
                        text = scoreChangeText(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(motivation(state), style = MaterialTheme.typography.bodyLarge)
            }
        }
        TextButton(
            onClick = { showExplanation = !showExplanation },
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(if (showExplanation) R.string.score_hide else R.string.score_explain))
        }
        if (showExplanation) {
            Text(
                text = stringResource(R.string.score_explanation),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun ScoreRing(score: Int?) {
    val fill = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.primaryContainer
    val description = if (score == null) {
        stringResource(R.string.score_none)
    } else {
        stringResource(R.string.score_description, score)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(112.dp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Canvas(Modifier.size(112.dp)) {
            val width = 10.dp.toPx()
            val stroke = Stroke(width, cap = StrokeCap.Round)
            val topLeft = Offset(width / 2, width / 2)
            val arcSize = Size(size.width - width, size.height - width)
            drawArc(track, 0f, 360f, useCenter = false, topLeft, arcSize, style = stroke)
            if (score != null && score > 0) {
                drawArc(fill, -90f, 3.6f * score, useCenter = false, topLeft, arcSize, style = stroke)
            }
        }
        Text(
            text = score?.toString() ?: "–",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun scoreChangeText(change: Int): String = when {
    change > 0 -> stringResource(R.string.score_up, change)
    change < 0 -> stringResource(R.string.score_down, abs(change))
    else -> stringResource(R.string.score_same)
}

@Composable
private fun motivation(state: DashboardUiState): String {
    val unproductive = formatDuration(state.selected.timeFor(UsageKind.Unproductive))
    return when {
        state.score == null -> stringResource(R.string.message_no_data)
        state.score >= 75 -> stringResource(R.string.message_high)
        state.score >= 45 -> stringResource(R.string.message_medium, unproductive)
        else -> stringResource(R.string.message_low, unproductive)
    }
}
```

### `StatTiles.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration

/** The day's six main numbers, two per row. */
@Composable
fun StatTiles(day: DayUsage, modifier: Modifier = Modifier) {
    val tiles = listOf(
        R.string.stat_screen_time to formatDuration(day.screenTime),
        R.string.stat_focus to formatDuration(day.focusTime),
        R.string.stat_productive to formatDuration(day.timeFor(UsageKind.Productive)),
        R.string.stat_unproductive to formatDuration(day.timeFor(UsageKind.Unproductive)),
        R.string.stat_detected to day.distractionsDetected.toString(),
        R.string.stat_interrupted to day.distractionsInterrupted.toString(),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(IntrinsicSize.Min),
            ) {
                row.forEach { (label, value) ->
                    // Merged so a screen reader reads the label and value together.
                    SectionCard(
                        Modifier.weight(1f).fillMaxHeight().semantics(mergeDescendants = true) {},
                    ) {
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
```

### `WeekChart.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.label
import com.smartfocus.ai.ui.theme.LocalUsageColors
import com.smartfocus.ai.ui.theme.UsageColors
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.DurationUnit

private val PlotHeight = 160.dp
private val PlotTop = 8.dp // room for the top half of the highest axis label

/** One stacked column per day. Tapping a day shows its numbers in the rest of the dashboard. */
@Composable
fun WeekChart(
    days: List<DayUsage>,
    selectedDate: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val axisStep = axisStepHours(days.maxOf { it.screenTime })
    val axisMax = (axisStep * AXIS_INTERVALS).hours

    SectionCard(modifier) {
        Text(stringResource(R.string.week_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.week_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Legend(Modifier.padding(top = 12.dp, bottom = 12.dp))
        Box {
            val axisWidth = axis(axisStep)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = axisWidth)
                    .selectableGroup(),
            ) {
                days.forEach { day ->
                    DayColumn(
                        day = day,
                        axisMax = axisMax,
                        selected = day.date == selectedDate,
                        onClick = { onSelectDay(day.date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private const val AXIS_INTERVALS = 4

/** Hours between grid lines, so that four whole-hour steps cover the longest day. */
internal fun axisStepHours(longestDay: Duration): Int =
    ceil(longestDay.toDouble(DurationUnit.HOURS) / AXIS_INTERVALS).toInt().coerceAtLeast(1)

@Composable
private fun Legend(modifier: Modifier = Modifier) {
    val colors = LocalUsageColors.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        UsageKind.entries.forEach { kind ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(colors.of(kind), CircleShape))
                Text(
                    text = stringResource(kind.label),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

/** Draws the grid lines and hour labels. Returns the width the labels need. */
@Composable
private fun axis(stepHours: Int): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val labels = (0..AXIS_INTERVALS).map { step ->
        measurer.measure(stringResource(R.string.duration_hours, step * stepHours), style)
    }
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val labelWidth = labels.maxOf { it.size.width }
    val axisWidth = with(LocalDensity.current) { labelWidth.toDp() } + 8.dp

    Canvas(Modifier.fillMaxWidth().height(PlotTop + PlotHeight).clearAndSetSemantics {}) {
        labels.forEachIndexed { step, label ->
            val y = size.height - PlotHeight.toPx() * step / AXIS_INTERVALS
            drawLine(lineColor, Offset(axisWidth.toPx(), y), Offset(size.width, y), 1.dp.toPx())
            drawText(label, topLeft = Offset((labelWidth - label.size.width).toFloat(), y - label.size.height / 2f))
        }
    }
    return axisWidth
}

@Composable
private fun DayColumn(
    day: DayUsage,
    axisMax: Duration,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUsageColors.current
    val locale = LocalConfiguration.current.locales[0]
    val description = stringResource(
        R.string.day_description,
        formatDate(day.date),
        formatDuration(day.screenTime),
        formatDuration(day.timeFor(UsageKind.Productive)),
        formatDuration(day.timeFor(UsageKind.Unproductive)),
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f) else Color.Transparent,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.padding(top = PlotTop).fillMaxWidth().height(PlotHeight)) {
            drawStack(day, axisMax, colors)
        }
        Text(
            text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 8.dp).clearAndSetSemantics {},
        )
    }
}

/** Draws the day's segments upwards from the baseline, rounding only the top of the column. */
private fun DrawScope.drawStack(day: DayUsage, axisMax: Duration, colors: UsageColors) {
    val segments = UsageKind.entries.filter { day.timeFor(it) > Duration.ZERO }
    val barWidth = minOf(20.dp.toPx(), size.width * 0.6f)
    val left = (size.width - barWidth) / 2
    val gap = 2.dp.toPx()
    var bottom = size.height

    segments.forEach { kind ->
        val height = (size.height * (day.timeFor(kind) / axisMax)).toFloat()
        val isTop = kind == segments.last()
        // The gap comes out of the segment itself, so the column's total height stays accurate.
        val visible = if (isTop) height else (height - gap).coerceAtLeast(1f)
        val rect = Rect(Offset(left, bottom - visible), Size(barWidth, visible))
        val radius = if (isTop) CornerRadius(4.dp.toPx()) else CornerRadius.Zero
        val path = Path().apply { addRoundRect(RoundRect(rect, topLeft = radius, topRight = radius)) }
        drawPath(path, colors.of(kind))
        bottom -= height
    }
}
```

### `Color.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/theme`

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
    surfaceContainerLow = Color(0xFFFFFFFF), // cards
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
    surfaceContainerLow = Color(0xFF1A201F), // cards
    surfaceContainerLowest = Color(0xFF0A0F0F),
    surfaceContainer = Color(0xFF1E2423),
    surfaceContainerHigh = Color(0xFF252B2A),
    surfaceContainerHighest = Color(0xFF303635),
    outline = Color(0xFF899391),
    outlineVariant = Color(0xFF3F4948),
)
```

### `Theme.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/theme`

```kotlin
package com.smartfocus.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** Applies the SmartFocus colours. Follows the phone's light/dark setting by default. */
@Composable
fun SmartFocusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalUsageColors provides if (darkTheme) DarkUsageColors else LightUsageColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content,
        )
    }
}
```

### `UsageColors.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/theme`

```kotlin
package com.smartfocus.ai.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.smartfocus.ai.data.usage.UsageKind

/** Chart colours, checked to stay distinguishable with common forms of colour blindness. */
data class UsageColors(val productive: Color, val neutral: Color, val unproductive: Color) {
    fun of(kind: UsageKind): Color = when (kind) {
        UsageKind.Productive -> productive
        UsageKind.Neutral -> neutral
        UsageKind.Unproductive -> unproductive
    }
}

internal val LightUsageColors = UsageColors(
    productive = Color(0xFF008A7E),
    neutral = Color(0xFF8A9391),
    unproductive = Color(0xFFC9650A),
)

internal val DarkUsageColors = UsageColors(
    productive = Color(0xFF2FA39B),
    neutral = Color(0xFF77817F),
    unproductive = Color(0xFFD9803A),
)

val LocalUsageColors = staticCompositionLocalOf { LightUsageColors }
```

### `strings.xml`

**Changed** · Folder: `app/src/main/res/values`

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
    <string name="placeholder_assistant">Your assistant will review your day and suggest better habits here.</string>
    <string name="placeholder_monitoring">Time spent in each app, grouped by category, will appear here.</string>
    <string name="placeholder_focus">Focus sessions, daily limits and rest periods will be set up here.</string>
    <string name="placeholder_reports">Daily, weekly and monthly reports, with PDF and CSV export, will appear here.</string>
    <string name="placeholder_settings">Monitoring, blocking, privacy and data deletion controls will appear here.</string>

    <!-- Time -->
    <string name="duration_hours">%1$dh</string>
    <string name="duration_minutes">%1$dm</string>
    <string name="duration_hours_minutes">%1$dh %2$dm</string>
    <string name="today">Today</string>

    <!-- Usage kinds and categories -->
    <string name="kind_productive">Productive</string>
    <string name="kind_neutral">Neutral</string>
    <string name="kind_unproductive">Unproductive</string>
    <string name="category_educational">Educational</string>
    <string name="category_research">Research</string>
    <string name="category_productivity">Productivity</string>
    <string name="category_communication">Communication</string>
    <string name="category_entertainment">Entertainment</string>
    <string name="category_social_media">Social media</string>
    <string name="category_unproductive">Other unproductive</string>

    <!-- Dashboard -->
    <string name="sample_notice">These are sample numbers, not your phone use. Real monitoring starts in Phase 3.</string>
    <string name="score_title">Discipline score</string>
    <string name="score_description">Discipline score: %1$d out of 100</string>
    <string name="score_none">No discipline score for this day</string>
    <string name="score_up">Up %1$d from the day before</string>
    <string name="score_down">Down %1$d from the day before</string>
    <string name="score_same">Same as the day before</string>
    <string name="score_explain">How it works</string>
    <string name="score_hide">Hide</string>
    <string name="score_explanation">Up to 60 points come from balance: how much of your productive and unproductive time was productive. Up to 40 points come from restraint: you get all 40 with no unproductive time, and none after two hours. Neutral time, such as messages, does not count.</string>
    <string name="message_no_data">No phone use was recorded.</string>
    <string name="message_high">Excellent! You kept distractions under control.</string>
    <string name="message_medium">Good effort. Unproductive apps took %1$s. Can you trim that?</string>
    <string name="message_low">Unproductive apps took %1$s. Choose one task and finish it first.</string>
    <string name="week_title">Last 7 days</string>
    <string name="week_hint">Tap a day to see its details</string>
    <string name="day_description">%1$s: screen time %2$s, productive %3$s, unproductive %4$s</string>
    <string name="stat_screen_time">Screen time</string>
    <string name="stat_focus">Focus sessions</string>
    <string name="stat_productive">Productive</string>
    <string name="stat_unproductive">Unproductive</string>
    <string name="stat_detected">Distractions detected</string>
    <string name="stat_interrupted">Distractions interrupted</string>
    <string name="categories_title">Time by category</string>
</resources>
```

### `NavigationTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai`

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

    private val expectedText = mapOf(
        TopLevelDestination.Dashboard to R.string.score_title,
        TopLevelDestination.Assistant to R.string.placeholder_assistant,
        TopLevelDestination.Monitoring to R.string.placeholder_monitoring,
        TopLevelDestination.Focus to R.string.placeholder_focus,
        TopLevelDestination.Reports to R.string.placeholder_reports,
        TopLevelDestination.Settings to R.string.placeholder_settings,
    )

    private fun tab(destination: TopLevelDestination) =
        rule.onNode(hasText(rule.activity.getString(destination.label)) and hasClickAction())

    private fun assertScreenShown(destination: TopLevelDestination) {
        rule.onNodeWithText(rule.activity.getString(expectedText.getValue(destination))).assertIsDisplayed()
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

### `DisciplineScoreTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisciplineScoreTest {
    private fun score(vararg minutes: Pair<AppCategory, Int>) = DayUsage(
        date = LocalDate.of(2026, 1, 1),
        timeByCategory = minutes.associate { (category, value) -> category to value.minutes },
        focusTime = 0.minutes,
        distractionsDetected = 0,
        distractionsInterrupted = 0,
    ).disciplineScore()

    @Test
    fun noPhoneUseHasNoScore() = assertNull(score())

    @Test
    fun onlyProductiveTimeScoresFull() = assertEquals(100, score(AppCategory.Research to 90))

    @Test
    fun neutralTimeIsNotPunished() = assertEquals(100, score(AppCategory.Communication to 90))

    @Test
    fun onlyScrollingForTwoHoursScoresZero() = assertEquals(0, score(AppCategory.SocialMedia to 120))

    @Test
    fun scoreNeverGoesBelowZero() = assertEquals(0, score(AppCategory.Entertainment to 600))

    @Test
    fun mixedDayAddsBalanceAndRestraint() {
        // Balance: 60 x 60/120 = 30. Restraint: 40 x (1 - 60/120) = 20.
        assertEquals(50, score(AppCategory.Educational to 60, AppCategory.SocialMedia to 60))
    }
}
```

### `DashboardScreenTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.smartfocus.ai.MainActivity
import com.smartfocus.ai.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS")
class DashboardScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int) = rule.activity.getString(id)

    @Test
    fun saysThatNumbersAreSamples() {
        rule.onNodeWithText(text(R.string.sample_notice)).assertIsDisplayed()
    }

    @Test
    fun tappingADayShowsThatDay() {
        // Values below are the oldest day and today in SampleUsageRepository.
        rule.onNodeWithText("3h 30m").assertExists()
        val oldest = LocalDate.now().minusDays(6)
            .format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))

        val column = rule.onNode(isSelectable() and hasContentDescription(oldest, substring = true))
        column.performScrollTo().performClick()

        column.assertIsSelected()
        rule.onNodeWithText(oldest).assertExists()
        rule.onNodeWithText("5h 25m").assertExists()
        rule.onNodeWithContentDescription("Discipline score: 20 out of 100").assertExists()
    }

    @Test
    fun scoreExplanationOpensAndCloses() {
        rule.onNodeWithText(text(R.string.score_explain)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.score_explanation)).assertExists()
        rule.onNodeWithText(text(R.string.score_hide)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.score_explanation)).assertDoesNotExist()
    }
}
```

### `DashboardStateTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardStateTest {
    private val today = LocalDate.of(2026, 1, 2)
    private val yesterdayUsage = day(today.minusDays(1), AppCategory.SocialMedia)
    private val todayUsage = day(today, AppCategory.Research)
    private val days = listOf(yesterdayUsage, todayUsage)

    private fun day(date: LocalDate, category: AppCategory) =
        DayUsage(date, mapOf(category to 120.minutes), 0.minutes, 0, 0)

    @Test
    fun showsLatestDayFirstAndComparesWithDayBefore() {
        val state = dashboardState(days, selectedDate = null, isSampleData = false)!!
        assertEquals(todayUsage, state.selected)
        assertTrue(state.isLatestDay)
        assertEquals(100, state.score)
        assertEquals(100, state.scoreChange)
    }

    @Test
    fun oldestDayHasNoComparison() {
        val state = dashboardState(days, yesterdayUsage.date, isSampleData = false)!!
        assertEquals(yesterdayUsage, state.selected)
        assertFalse(state.isLatestDay)
        assertNull(state.scoreChange)
    }

    @Test
    fun selectionThatLeftTheWeekFallsBackToLatestDay() {
        assertEquals(todayUsage, dashboardState(days, today.minusDays(30), false)!!.selected)
    }

    @Test
    fun noDaysMeansNoState() = assertNull(dashboardState(emptyList(), null, false))

    @Test
    fun axisCoversTheLongestDay() {
        assertEquals(1, axisStepHours(0.hours))
        assertEquals(1, axisStepHours(4.hours))
        assertEquals(2, axisStepHours(4.hours + 1.minutes))
        assertEquals(6, axisStepHours(24.hours))
    }
}
```
