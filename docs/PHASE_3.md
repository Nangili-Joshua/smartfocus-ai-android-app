# Phase 3: App usage monitoring

SmartFocus now records your real app use. The sample numbers are gone.

## 1. What was built

| Part | What it does |
|---|---|
| Permission card | Explains Usage Access and opens the Android setting |
| App Monitoring, **Time** | Apps sorted by time used |
| App Monitoring, **Opens** | Apps sorted by how often you opened them |
| App Monitoring, **History** | Each opening and closing, with times |
| Categories | Tap an app to change its category. Your choice is kept. |
| Dashboard | Uses your real numbers, and points out time that is not categorised |
| Background saving | Saves usage about every 6 hours, even if you do not open SmartFocus |

### How it works

```text
Android usage events > sessions (opened, closed) > database on your phone > Dashboard and App Monitoring
```

- **Only one app counts at a time.** With split screen, the app you used last is counted.
- **Not counted:** SmartFocus itself, the home screen, and time with the screen off.
- **A use that crosses midnight** is shared between the two days, but counts as one opening.
- **The first time,** the app copies up to seven days that Android still remembers. After that it keeps its own history.

### Categories are only a starting point

An app's name cannot show whether you are learning or being entertained. YouTube, browsers, LinkedIn and unknown apps therefore start as **Not categorised**. Their time appears in your screen time but not in your score, and the dashboard tells you how much was left out. Until Phase 5 looks at the content, you can choose one category for each app yourself.

### Changes to the dashboard

- A day with no productive or unproductive use now has no score. Before, it would have scored 100.
- The tiles for focus sessions and distractions are hidden, because nothing measures them yet. They return in Phases 6 and 7.

## 2. Update your project

You do not need to paste any code. If you have not changed the Phase 2 code:

1. Close the project in Android Studio.
2. Rename your old `SmartFocusAI` folder to `SmartFocusAI-Phase2`, as a backup.
3. Extract `SmartFocusAI-Phase3.zip` in the same place.
4. Open the new `SmartFocusAI` folder, wait for the sync, and press **Run**.

If you did change the code, use the files in section 7. Files marked **New** must be created; files marked **Changed** replace the old version completely. Also delete `SampleUsageRepository.kt`, which is no longer used.

## 3. Turn on Usage Access

1. Open SmartFocus and tap **Open Android settings**.
2. Find **SmartFocus AI** in the list and turn it on.
3. Press Back until you return to SmartFocus. Your numbers appear after a moment.

**If the switch is grey or Android says "Restricted setting":** this can happen on newer Android versions when you install from the APK file. Open **Settings > Apps > SmartFocus AI**, tap **⋮** at the top right, choose **Allow restricted settings**, and try again. Installing with **Run** in Android Studio normally avoids this.

**On Xiaomi, Oppo, Vivo, Realme, OnePlus and Samsung,** set SmartFocus to **Unrestricted** or **No restrictions** in the app's battery settings. Otherwise the phone may stop the background saving.

## 4. Check that it works

- [ ] Before you allow access, both Dashboard and Apps show the explanation.
- [ ] After you allow access, Apps lists the apps you have used.
- [ ] Use another app for two minutes and return: its time and openings go up.
- [ ] Change an app's category: it stays changed after you close and reopen SmartFocus.
- [ ] Turn off Usage Access: the explanation returns, and earlier history stays visible.

You can compare with **Settings > Digital Wellbeing**. Small differences are normal, because each app counts split screen and short switches in its own way.

## 5. Dependencies and permissions

| Library | Why it is needed |
|---|---|
| Room | The database on your phone |
| KSP | Lets Room write its database code while the app is built. Not included in the app. |
| WorkManager | Saves usage in the background |

| Permission | Who grants it | Why |
|---|---|---|
| Usage Access (`PACKAGE_USAGE_STATS`) | You, in Android settings | To see which apps were open and when. It does not show screen content. |
| `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, `ACCESS_NETWORK_STATE` | Automatic, added by WorkManager | To continue background saving after a restart |

`ACCESS_NETWORK_STATE` only tells an app whether the phone is online. SmartFocus still has no internet permission and cannot send anything.

**Deleting your history:** a delete button comes with the Settings screen in Phase 6. Until then, use **Settings > Apps > SmartFocus AI > Storage > Clear storage**. While Usage Access is on, the app will copy the last few days from Android again, so turn it off first.

## 6. Common errors

| Problem | Solution |
|---|---|
| The list is empty after allowing access | Use another app for a minute and return. A new phone or emulator has no history yet. |
| Usage Access turns itself off | Some phones remove permissions from unused apps. In the app's settings, turn off **Pause app activity if unused**. |
| An app is missing | Apps without an icon on the home screen are left out on purpose. |
| Plugin `com.google.devtools.ksp` was not found | Replace `gradle/libs.versions.toml` and both `build.gradle.kts` files, then sync. |
| `Schema export directory` error | The `room { }` block is missing from `app/build.gradle.kts`. |
| Room cannot verify the data integrity | The database code was changed without a new version number. While developing, uninstall the app and run it again. This deletes its history. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed copy was built on a different computer. Uninstall it, then press **Run**. |

## 7. New and changed files

Paths start from the `SmartFocusAI` folder. Room creates `app/schemas/` by itself. Keep that folder: it lets later versions update the database without losing your history.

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
room = "2.8.5"
work = "2.12.0"
ksp = "2.3.16"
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
androidx-room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
androidx-room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
androidx-work-runtime = { module = "androidx.work:work-runtime", version.ref = "work" }
junit = { module = "junit:junit", version.ref = "junit" }
robolectric = { module = "org.robolectric:robolectric", version.ref = "robolectric" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
room = { id = "androidx.room", version.ref = "room" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

### `build.gradle.kts`

**Changed** · Folder: `SmartFocusAI (project root)`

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
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
```

### `build.gradle.kts`

**Changed** · Folder: `app`

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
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
        versionCode = 3
        versionName = "0.3.0"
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
<!-- There is deliberately no INTERNET permission: without it, Android itself prevents the app
     from sending your data anywhere. -->
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- Usage Access: lets the app see which apps were open and when, but not what was on screen.
         Declaring it is not enough. You turn it on yourself in Android settings. -->
    <uses-permission
        android:name="android.permission.PACKAGE_USAGE_STATS"
        tools:ignore="ProtectedPermissions" />

    <!-- Lets the app read the name, icon and type of apps that can be opened from the home screen. -->
    <queries>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.HOME" />
        </intent>
    </queries>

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

        <!-- SmartFocusApplication configures WorkManager, so its automatic start is turned off. -->
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="${applicationId}.androidx-startup"
            android:exported="false"
            tools:node="merge">
            <meta-data
                android:name="androidx.work.WorkManagerInitializer"
                android:value="androidx.startup"
                tools:node="remove" />
        </provider>
    </application>
</manifest>
```

### `SmartFocusApplication.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai`

```kotlin
package com.smartfocus.ai

import android.app.Application
import androidx.work.Configuration
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.usage.AndroidAppCatalog
import com.smartfocus.ai.data.usage.AndroidUsageEventSource
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import com.smartfocus.ai.work.UsageSyncWorker

/** Created once when the app starts. Holds the objects that several screens share. */
class SmartFocusApplication : Application(), Configuration.Provider {
    val usageAccess by lazy { UsageAccess(this) }

    val usageRepository by lazy {
        UsageRepository(
            dao = SmartFocusDatabase.create(this).usageDao(),
            eventSource = AndroidUsageEventSource(this),
            catalog = AndroidAppCatalog(this),
            hasAccess = usageAccess::isGranted,
        )
    }

    /** Lets WorkManager start when it is first used, instead of before the app is ready. */
    override val workManagerConfiguration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        UsageSyncWorker.schedule(this)
    }
}
```

### `Entities.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.smartfocus.ai.data.usage.AppCategory
import java.time.LocalDate

/** An app that has been used at least once, with the category you or SmartFocus gave it. */
@Entity(tableName = "apps")
data class AppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val category: AppCategory,
)

/** One opening and closing of an app. Sessions that cross midnight are stored as two rows. */
@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = AppEntity::class,
            parentColumns = ["packageName"],
            childColumns = ["packageName"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("date"), Index("packageName")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val packageName: String,
    val startMillis: Long,
    val endMillis: Long,
    val isOpening: Boolean,
)
```

### `SmartFocusDatabase.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.LocalDate

/** The app's private database. Other apps cannot read it, and it is not backed up. */
@Database(entities = [AppEntity::class, SessionEntity::class], version = 1)
@TypeConverters(DateConverter::class)
abstract class SmartFocusDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao

    companion object {
        fun create(context: Context): SmartFocusDatabase =
            Room.databaseBuilder(context, SmartFocusDatabase::class.java, "smartfocus.db").build()
    }
}

/** Stores dates as day numbers, so that the database can compare and sort them. */
class DateConverter {
    @TypeConverter
    fun toNumber(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toDate(number: Long?): LocalDate? = number?.let(LocalDate::ofEpochDay)
}
```

### `UsageDao.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.smartfocus.ai.data.usage.AppCategory
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

data class CategoryTimeRow(val date: LocalDate, val category: AppCategory, val millis: Long)

data class AppUsageRow(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val millis: Long,
    val opens: Int,
)

data class SessionRow(val packageName: String, val label: String, val startMillis: Long, val endMillis: Long)

@Dao
interface UsageDao {
    @Query(
        """
        SELECT s.date AS date, a.category AS category, SUM(s.endMillis - s.startMillis) AS millis
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date BETWEEN :first AND :last
        GROUP BY s.date, a.category
        """,
    )
    fun timeByCategory(first: LocalDate, last: LocalDate): Flow<List<CategoryTimeRow>>

    @Query(
        """
        SELECT a.packageName AS packageName, a.label AS label, a.category AS category,
            SUM(s.endMillis - s.startMillis) AS millis, SUM(s.isOpening) AS opens
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date = :date
        GROUP BY a.packageName
        """,
    )
    fun appUsage(date: LocalDate): Flow<List<AppUsageRow>>

    @Query(
        """
        SELECT s.packageName AS packageName, a.label AS label, s.startMillis AS startMillis,
            s.endMillis AS endMillis
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date = :date
        ORDER BY s.startMillis DESC
        """,
    )
    fun sessions(date: LocalDate): Flow<List<SessionRow>>

    @Query("SELECT MAX(date) FROM sessions")
    suspend fun latestDate(): LocalDate?

    @Query("SELECT packageName FROM apps")
    suspend fun knownPackages(): List<String>

    @Query("UPDATE apps SET category = :category WHERE packageName = :packageName")
    suspend fun setCategory(packageName: String, category: AppCategory)

    /** Keeps the existing row, and so the category you chose, when the app is already known. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addApps(apps: List<AppEntity>)

    @Insert
    suspend fun addSessions(sessions: List<SessionEntity>)

    @Query("DELETE FROM sessions WHERE date >= :first")
    suspend fun deleteSessionsFrom(first: LocalDate)

    /** Replaces everything from [first] onwards in one step, so screens never see half an update. */
    @Transaction
    suspend fun replaceFrom(first: LocalDate, newApps: List<AppEntity>, sessions: List<SessionEntity>) {
        addApps(newApps)
        deleteSessionsFrom(first)
        addSessions(sessions)
    }
}
```

### `AppCatalog.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class InstalledApp(val packageName: String, val label: String, val category: AppCategory)

fun interface AppCatalog {
    /** Details of an app whose use should be counted, or null when it should be left out. */
    fun find(packageName: String): InstalledApp?
}

/**
 * Leaves out SmartFocus itself, the home screen, and system parts that cannot be opened as apps,
 * so that they do not count as screen time.
 */
class AndroidAppCatalog(private val context: Context) : AppCatalog {
    private val packages: PackageManager = context.packageManager

    override fun find(packageName: String): InstalledApp? {
        if (packageName == context.packageName || packageName == homeApp()) return null
        if (packages.getLaunchIntentForPackage(packageName) == null) return null
        val info = try {
            packages.getApplicationInfo(packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        return InstalledApp(
            packageName = packageName,
            label = packages.getApplicationLabel(info).toString(),
            category = defaultCategory(packageName, info.category),
        )
    }

    private fun homeApp(): String? {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packages.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }
}
```

### `DayUsage.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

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

    /** Not judged: the app is unknown, or can be used for both learning and entertainment. */
    Uncategorised(UsageKind.Neutral),
}

/** Everything the app knows about one day of phone use. */
data class DayUsage(
    val date: LocalDate,
    val timeByCategory: Map<AppCategory, Duration>,
    /** The next three are null until the phase that measures them is built. */
    val focusTime: Duration? = null,
    val distractionsDetected: Int? = null,
    val distractionsInterrupted: Int? = null,
) {
    val screenTime: Duration = timeByCategory.values.fold(Duration.ZERO, Duration::plus)

    fun timeFor(kind: UsageKind): Duration =
        timeByCategory.filterKeys { it.kind == kind }.values.fold(Duration.ZERO, Duration::plus)
}
```

### `DefaultCategories.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.content.pm.ApplicationInfo

/**
 * A first guess at an app's category, which you can change in App Monitoring.
 *
 * An app's name cannot tell learning from entertainment. YouTube, browsers and other apps with
 * mixed content are therefore left uncategorised until Phase 5 looks at the content itself.
 */
fun defaultCategory(packageName: String, androidCategory: Int): AppCategory =
    knownApps[packageName] ?: when (androidCategory) {
        ApplicationInfo.CATEGORY_GAME -> AppCategory.Entertainment
        ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SocialMedia
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.Productivity
        else -> AppCategory.Uncategorised
    }

private val knownApps: Map<String, AppCategory> = buildMap {
    fun put(category: AppCategory, vararg packages: String) = packages.forEach { put(it, category) }

    put(
        AppCategory.Educational,
        "org.khanacademy.android",
        "org.coursera.android",
        "org.edx.mobile",
        "com.udemy.android",
        "com.duolingo",
        "com.ichi2.anki",
        "com.google.android.apps.classroom",
        "com.sololearn",
    )
    put(
        AppCategory.Research,
        "com.mendeley",
        "org.zotero.android",
        "com.adobe.reader",
        "com.amazon.kindle",
        "org.wikipedia",
    )
    put(
        AppCategory.Productivity,
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.apps.docs.editors.slides",
        "com.google.android.calendar",
        "com.google.android.keep",
        "com.google.android.apps.tasks",
        "com.microsoft.office.word",
        "com.microsoft.office.excel",
        "com.microsoft.office.powerpoint",
        "com.microsoft.office.officehubrow",
        "com.microsoft.office.onenote",
        "com.microsoft.todos",
        "notion.id",
        "com.todoist",
        "com.github.android",
    )
    put(
        AppCategory.Communication,
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.thoughtcrime.securesms",
        "com.facebook.orca",
        "com.google.android.gm",
        "com.google.android.apps.messaging",
        "com.google.android.dialer",
        "com.google.android.apps.tachyon",
        "com.google.android.apps.meetings",
        "com.samsung.android.dialer",
        "com.samsung.android.messaging",
        "com.microsoft.office.outlook",
        "com.microsoft.teams",
        "com.Slack",
        "us.zoom.videomeetings",
    )
    put(
        AppCategory.SocialMedia,
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.twitter.android",
        "com.instagram.barcelona",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.pinterest",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "in.mohalla.sharechat",
        "in.mohalla.video",
    )
    put(
        AppCategory.Entertainment,
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "in.startv.hotstar",
        "com.disney.disneyplus",
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "tv.twitch.android.app",
    )
    put(
        AppCategory.Uncategorised,
        "com.google.android.youtube",
        "com.linkedin.android",
    )
}
```

### `DisciplineScore.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** Unproductive time at which the second part of the score reaches zero. */
private val UNPRODUCTIVE_CEILING = 2.hours

/**
 * The daily discipline score, from 0 to 100, or null when there was no productive or
 * unproductive use to judge.
 *
 * - Up to 60 points for balance: productive time as a share of productive + unproductive time.
 * - Up to 40 points for restraint: all 40 with no unproductive time, falling to 0 at two hours.
 *
 * Neutral time, such as messages and uncategorised apps, neither helps nor hurts.
 */
fun DayUsage.disciplineScore(): Int? {
    val productive = timeFor(UsageKind.Productive)
    val unproductive = timeFor(UsageKind.Unproductive)
    val judged = productive + unproductive
    if (judged == Duration.ZERO) return null

    val balance = productive / judged
    val restraint = (1.0 - unproductive / UNPRODUCTIVE_CEILING).coerceAtLeast(0.0)
    return (60 * balance + 40 * restraint).roundToInt()
}
```

### `Sessions.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One stretch of time during which an app was in front. */
data class Session(val packageName: String, val start: Long, val end: Long)

/** The part of a session that falls on one calendar day. */
data class DaySession(
    val date: LocalDate,
    val packageName: String,
    val start: Long,
    val end: Long,
    /** False for the part after midnight, so an app is not counted as opened twice. */
    val isOpening: Boolean,
)

/** Moving between two screens of one app leaves a tiny gap. Shorter gaps than this are ignored. */
private const val SAME_APP_GAP_MILLIS = 1_000L

/**
 * Turns "screen shown / hidden" events into sessions.
 *
 * Only one app counts at a time, so split screen is never counted twice: the app shown most
 * recently is the one in use. An app that is still open ends at [now].
 */
fun sessionsFrom(events: List<UsageEvent>, now: Long): List<Session> {
    val sessions = mutableListOf<Session>()
    val visible = LinkedHashSet<Pair<String, String>>() // package and activity, latest last
    var current: String? = null
    var startedAt = 0L

    fun switchTo(packageName: String?, time: Long) {
        if (packageName == current) return
        current?.let { sessions.addMerged(Session(it, startedAt, time)) }
        current = packageName
        startedAt = time
    }

    for (event in events) {
        when (event) {
            is UsageEvent.ScreenShown -> {
                val screen = event.packageName to event.activity
                visible.remove(screen)
                visible.add(screen)
            }
            is UsageEvent.ScreenHidden -> visible.remove(event.packageName to event.activity)
            is UsageEvent.PhoneIdle -> visible.clear()
        }
        switchTo(visible.lastOrNull()?.first, event.time)
    }
    switchTo(null, now)
    return sessions
}

private fun MutableList<Session>.addMerged(session: Session) {
    if (session.end <= session.start) return
    val previous = lastOrNull()
    if (previous?.packageName == session.packageName && session.start - previous.end <= SAME_APP_GAP_MILLIS) {
        this[lastIndex] = previous.copy(end = session.end)
    } else {
        add(session)
    }
}

/** Splits a session at every midnight it crosses. */
fun Session.splitByDay(zone: ZoneId): List<DaySession> = buildList {
    var partStart = start
    while (partStart < end) {
        val date = Instant.ofEpochMilli(partStart).atZone(zone).toLocalDate()
        val midnight = date.plusDays(1).startMillis(zone)
        val partEnd = minOf(end, midnight)
        add(DaySession(date, packageName, partStart, partEnd, isOpening = partStart == start))
        partStart = partEnd
    }
}

fun LocalDate.startMillis(zone: ZoneId): Long = atStartOfDay(zone).toInstant().toEpochMilli()
```

### `UsageAccess.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings

/** Checks and opens the Usage Access setting, which only you can turn on. */
class UsageAccess(private val context: Context) {

    fun isGranted(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION") // Its replacement needs Android 10 and does the same check.
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    companion object {
        fun openSettings(context: Context) {
            try {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                // A few phones hide the direct page, so open the main settings instead.
                context.startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }
}
```

### `UsageEventSource.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/** The few Android usage events the app needs, in a simple form that is easy to test. */
sealed interface UsageEvent {
    val time: Long

    data class ScreenShown(val packageName: String, val activity: String, override val time: Long) : UsageEvent
    data class ScreenHidden(val packageName: String, val activity: String, override val time: Long) : UsageEvent

    /** The display turned off or the phone shut down, so nothing is in use any more. */
    data class PhoneIdle(override val time: Long) : UsageEvent
}

fun interface UsageEventSource {
    /** Events between two times in milliseconds, oldest first. */
    fun events(from: Long, to: Long): List<UsageEvent>
}

/** Reads events from Android. Android itself keeps them for only a few days. */
class AndroidUsageEventSource(private val context: Context) : UsageEventSource {

    override fun events(from: Long, to: Long): List<UsageEvent> {
        val manager = context.getSystemService(UsageStatsManager::class.java)
        // Null while the phone has restarted and has not been unlocked yet.
        val source = manager.queryEvents(from, to) ?: return emptyList()
        val event = UsageEvents.Event()
        return buildList {
            while (source.getNextEvent(event)) {
                event.toUsageEvent()?.let(::add)
            }
        }
    }

    private fun UsageEvents.Event.toUsageEvent(): UsageEvent? = when (eventType) {
        SHOWN -> UsageEvent.ScreenShown(packageName, className.orEmpty(), timeStamp)
        HIDDEN -> UsageEvent.ScreenHidden(packageName, className.orEmpty(), timeStamp)
        SCREEN_OFF, SHUTDOWN, STARTUP -> UsageEvent.PhoneIdle(timeStamp)
        else -> null
    }

    /**
     * Values from [UsageEvents.Event]. They are repeated here because some of the names only exist
     * on newer Android versions; older versions simply never send those events.
     */
    private companion object {
        const val SHOWN = 1 // ACTIVITY_RESUMED
        const val HIDDEN = 2 // ACTIVITY_PAUSED
        const val SCREEN_OFF = 16 // SCREEN_NON_INTERACTIVE
        const val SHUTDOWN = 26 // DEVICE_SHUTDOWN
        const val STARTUP = 27 // DEVICE_STARTUP
    }
}
```

### `UsageRepository.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import com.smartfocus.ai.data.db.AppEntity
import com.smartfocus.ai.data.db.SessionEntity
import com.smartfocus.ai.data.db.UsageDao
import java.time.Clock
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One app's use on one day. */
data class AppUsage(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val time: Duration,
    val opens: Int,
)

/** One opening and closing of an app, ready to show in a list. */
data class AppSession(val packageName: String, val label: String, val start: Long, val end: Long)

/** The number of days shown on screen, and the most that is copied from Android the first time. */
const val VISIBLE_DAYS = 7L

/** Start reading this much earlier, to notice an app that was already open at midnight. */
private val LOOK_BACK = 6.hours

/** Copies usage from Android into the app's own database, and gives it to the screens. */
class UsageRepository(
    private val dao: UsageDao,
    private val eventSource: UsageEventSource,
    private val catalog: AppCatalog,
    private val hasAccess: () -> Boolean,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    private val syncLock = Mutex()

    fun today(): LocalDate = LocalDate.now(clock())

    /** The last seven days, oldest first, ending today. Days without phone use are included. */
    fun lastSevenDays(): Flow<List<DayUsage>> {
        val today = today()
        val first = today.minusDays(VISIBLE_DAYS - 1)
        return dao.timeByCategory(first, today).map { rows ->
            val byDate = rows.groupBy { it.date }
            (0 until VISIBLE_DAYS).map { offset ->
                val date = first.plusDays(offset)
                DayUsage(date, byDate[date].orEmpty().associate { it.category to it.millis.milliseconds })
            }
        }
    }

    fun appUsage(date: LocalDate): Flow<List<AppUsage>> = dao.appUsage(date).map { rows ->
        rows.map { AppUsage(it.packageName, it.label, it.category, it.millis.milliseconds, it.opens) }
    }

    /** Openings and closings on one day, latest first. */
    fun sessions(date: LocalDate): Flow<List<AppSession>> = dao.sessions(date).map { rows ->
        rows.map { AppSession(it.packageName, it.label, it.startMillis, it.endMillis) }
    }

    suspend fun setCategory(packageName: String, category: AppCategory) = dao.setCategory(packageName, category)

    /**
     * Brings the database up to date. Only the latest stored day and newer days are rewritten,
     * because Android may already have forgotten older events that the database still has.
     */
    suspend fun sync() = syncLock.withLock {
        withContext(Dispatchers.IO) {
            if (!hasAccess()) return@withContext

            val clock = clock()
            val now = clock.millis()
            val today = LocalDate.now(clock)
            val oldest = today.minusDays(VISIBLE_DAYS - 1)
            val first = (dao.latestDate() ?: oldest).coerceIn(oldest, today)
            val from = first.startMillis(clock.zone) - LOOK_BACK.inWholeMilliseconds

            val events = eventSource.events(from, now)
            if (events.isEmpty()) return@withContext

            val known = dao.knownPackages().toSet()
            val sessions = sessionsFrom(events, now)
            val newApps = sessions.map { it.packageName }.distinct()
                .filter { it !in known }
                .mapNotNull(catalog::find)
            val counted = known + newApps.map { it.packageName }

            dao.replaceFrom(
                first = first,
                newApps = newApps.map { AppEntity(it.packageName, it.label, it.category) },
                sessions = sessions
                    .filter { it.packageName in counted }
                    .flatMap { it.splitByDay(clock.zone) }
                    .filter { it.date >= first }
                    .map { SessionEntity(0, it.date, it.packageName, it.start, it.end, it.isOpening) },
            )
        }
    }
}
```

### `SmartFocusApp.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui`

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
            onReviewApps = { navController.openTab(TopLevelDestination.Monitoring) },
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

### `AppIcon.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The app's own icon, or a plain circle while it loads and for apps that were uninstalled. */
@Composable
fun AppIcon(packageName: String, modifier: Modifier = Modifier) {
    val packages = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            try {
                packages.getApplicationIcon(packageName).toBitmap(ICON_PIXELS, ICON_PIXELS).asImageBitmap()
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
    }
    // The app's name is always written next to the icon, so the icon needs no description.
    when (val image = icon) {
        null -> Box(modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape))
        else -> Image(image, contentDescription = null, modifier = modifier.size(40.dp))
    }
}

private const val ICON_PIXELS = 144
```

### `Formatting.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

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

/** For example "3h 25m", "2h", "40m" or "<1m". */
@Composable
fun formatDuration(duration: Duration): String {
    val hours = duration.inWholeHours.toInt()
    val minutes = (duration.inWholeMinutes % 60).toInt()
    return when {
        duration > Duration.ZERO && duration.inWholeMinutes == 0L -> stringResource(R.string.duration_under_minute)
        hours == 0 -> stringResource(R.string.duration_minutes, minutes)
        minutes == 0 -> stringResource(R.string.duration_hours, hours)
        else -> stringResource(R.string.duration_hours_minutes, hours, minutes)
    }
}

/** For example "Tuesday, 29 December", in the order your language uses. */
@Composable
fun formatDate(date: LocalDate): String = formatDate(date, "EEEEdMMMM")

/** For example "Tue 29". */
@Composable
fun formatShortDate(date: LocalDate): String = formatDate(date, "EEEd")

@Composable
private fun formatDate(date: LocalDate, parts: String): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = DateFormat.getBestDateTimePattern(locale, parts)
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}
```

### `UsageAccessCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.UsageAccess

/** Explains Usage Access before sending you to the Android setting. */
@Composable
fun UsageAccessCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.access_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.access_reads), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.access_privacy), style = MaterialTheme.typography.bodyLarge)
            Button(onClick = { UsageAccess.openSettings(context) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.access_button))
            }
            Text(
                text = stringResource(R.string.access_help),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
```

### `UsageLabels.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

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
        AppCategory.Uncategorised -> R.string.category_uncategorised
    }
```

### `CategoryCard.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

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

/** Time per category that was used, longest first. Bar colours mean the same as in the week chart. */
@Composable
fun CategoryCard(day: DayUsage, modifier: Modifier = Modifier) {
    val categories = AppCategory.entries
        .map { it to (day.timeByCategory[it] ?: Duration.ZERO) }
        .filter { it.second > Duration.ZERO }
        .sortedByDescending { it.second }
    if (categories.isEmpty()) return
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.theme.SmartFocusTheme
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes

@Composable
fun DashboardScreen(
    onReviewApps: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { DashboardContent(it, viewModel::selectDay, onReviewApps) }
}

@Composable
internal fun DashboardContent(
    state: DashboardUiState,
    onSelectDay: (LocalDate) -> Unit,
    onReviewApps: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (!state.hasAccess) UsageAccessCard(Modifier.fillMaxWidth())
        // Without access there may still be earlier history worth showing.
        if (!state.hasAccess && !state.hasAnyUsage) return@Column
        Text(
            text = if (state.isLatestDay) stringResource(R.string.today) else formatDate(state.selected.date),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        ScoreCard(state, Modifier.fillMaxWidth())
        state.uncategorisedTime?.let { UncategorisedCard(it, onReviewApps, Modifier.fillMaxWidth()) }
        WeekChart(state.days, state.selected.date, onSelectDay, Modifier.fillMaxWidth())
        StatTiles(state.selected)
        CategoryCard(state.selected, Modifier.fillMaxWidth())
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
        )
    }
    SmartFocusTheme {
        dashboardState(days, selectedDate = null, hasAccess = true)?.let { DashboardContent(it, {}, {}) }
    }
}
```

### `DashboardUiState.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.disciplineScore
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Everything the dashboard needs in order to draw itself. */
data class DashboardUiState(
    val days: List<DayUsage>,
    val selected: DayUsage,
    val score: Int?,
    /** Points gained or lost since the day before, or null when there is nothing to compare. */
    val scoreChange: Int?,
    val hasAccess: Boolean,
) {
    val isLatestDay: Boolean = selected == days.last()

    val hasAnyUsage: Boolean = days.any { it.screenTime > Duration.ZERO }

    /** Time left out of the score because its apps are not categorised, or null when it is minor. */
    val uncategorisedTime: Duration? =
        selected.timeByCategory[AppCategory.Uncategorised]?.takeIf { it >= 15.minutes }
}

/** Shows [selectedDate], or the latest day when nothing is selected. Returns null without data. */
fun dashboardState(
    days: List<DayUsage>,
    selectedDate: LocalDate?,
    hasAccess: Boolean,
): DashboardUiState? {
    val selected = days.find { it.date == selectedDate } ?: days.lastOrNull() ?: return null
    val score = selected.disciplineScore()
    val previousScore = days.find { it.date == selected.date.minusDays(1) }?.disciplineScore()
    return DashboardUiState(
        days = days,
        selected = selected,
        score = score,
        scoreChange = if (score != null && previousScore != null) score - previousScore else null,
        hasAccess = hasAccess,
    )
}
```

### `DashboardViewModel.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Prepares dashboard data and remembers the selected day, even when the phone is rotated. */
class DashboardViewModel(
    private val repository: UsageRepository,
    private val usageAccess: UsageAccess,
) : ViewModel() {
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    // Built again each time the screen is opened, so "today" is right after midnight.
    private val sevenDays = flow { emitAll(repository.lastSevenDays()) }

    /** Null until the first data arrives. */
    val uiState: StateFlow<DashboardUiState?> =
        combine(sevenDays, selectedDate, hasAccess, ::dashboardState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        viewModelScope.launch { repository.sync() }
    }

    fun selectDay(date: LocalDate) {
        selectedDate.value = date
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                DashboardViewModel(app.usageRepository, app.usageAccess)
            }
        }
    }
}
```

### `ScoreCard.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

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
import kotlin.time.Duration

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
        state.selected.screenTime == Duration.ZERO -> stringResource(R.string.message_no_data)
        state.score == null -> stringResource(R.string.message_no_score)
        state.score >= 75 -> stringResource(R.string.message_high)
        state.score >= 45 -> stringResource(R.string.message_medium, unproductive)
        else -> stringResource(R.string.message_low, unproductive)
    }
}
```

### `StatTiles.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

/** The day's main numbers, two per row. Numbers that are not measured yet are left out. */
@Composable
fun StatTiles(day: DayUsage, modifier: Modifier = Modifier) {
    val tiles = listOfNotNull(
        R.string.stat_screen_time to formatDuration(day.screenTime),
        R.string.stat_productive to formatDuration(day.timeFor(UsageKind.Productive)),
        R.string.stat_unproductive to formatDuration(day.timeFor(UsageKind.Unproductive)),
        day.focusTime?.let { R.string.stat_focus to formatDuration(it) },
        day.distractionsDetected?.let { R.string.stat_detected to it.toString() },
        day.distractionsInterrupted?.let { R.string.stat_interrupted to it.toString() },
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
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
```

### `UncategorisedCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.time.Duration

/** Points out time that the score ignores, so a high score is not misleading. */
@Composable
fun UncategorisedCard(time: Duration, onReviewApps: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)) {
            Text(
                text = stringResource(R.string.uncategorised_notice, formatDuration(time)),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onReviewApps, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.review_apps), color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }
    }
}
```

### `CategoryDialog.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/monitoring`

```kotlin
package com.smartfocus.ai.ui.monitoring

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppUsage
import com.smartfocus.ai.ui.components.label

/** Lets you choose an app's category and shows how each one counts. */
@Composable
fun CategoryDialog(app: AppUsage, onSelect: (AppCategory) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.category_dialog_title, app.label)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                AppCategory.entries.forEach { category ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = category == app.category,
                                role = Role.RadioButton,
                                onClick = { onSelect(category) },
                            ),
                    ) {
                        RadioButton(selected = category == app.category, onClick = null)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(stringResource(category.label), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = stringResource(category.kind.label),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
```

### `MonitoringScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/monitoring`

```kotlin
package com.smartfocus.ai.ui.monitoring

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppSession
import com.smartfocus.ai.data.usage.AppUsage
import com.smartfocus.ai.ui.components.AppIcon
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.formatShortDate
import com.smartfocus.ai.ui.components.label
import java.time.LocalDate
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds

/** The three ways to look at a day. */
enum class MonitoringView(@StringRes val label: Int) {
    Time(R.string.view_time),
    Opens(R.string.view_opens),
    History(R.string.view_history),
}

@Composable
fun MonitoringScreen(viewModel: MonitoringViewModel = viewModel(factory = MonitoringViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { MonitoringContent(it, viewModel::selectDay, viewModel::setCategory) }
}

@Composable
internal fun MonitoringContent(
    state: MonitoringUiState,
    onSelectDay: (LocalDate) -> Unit,
    onSetCategory: (packageName: String, AppCategory) -> Unit,
) {
    var view by rememberSaveable { mutableStateOf(MonitoringView.Time) }
    var editedPackage by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (!state.hasAccess) {
            item { UsageAccessCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) }
        }
        // Without access there may still be earlier history worth showing.
        if (state.hasAccess || state.apps.isNotEmpty()) {
            item { DayChips(state.days, state.selectedDate, onSelectDay) }
            item { ViewPicker(view, onSelect = { view = it }) }
            if (state.apps.isEmpty()) {
                item { Text(stringResource(R.string.no_usage), Modifier.padding(vertical = 24.dp)) }
            } else if (view == MonitoringView.History) {
                items(state.sessions) { SessionRow(it) }
            } else {
                item { Hint() }
                val apps = when (view) {
                    MonitoringView.Opens -> state.apps.sortedByDescending { it.opens }
                    else -> state.apps.sortedByDescending { it.time }
                }
                items(apps, key = { it.packageName }) { app ->
                    AppRow(app, onClick = { editedPackage = app.packageName })
                }
            }
        }
    }

    state.apps.find { it.packageName == editedPackage }?.let { app ->
        CategoryDialog(
            app = app,
            onSelect = { category ->
                onSetCategory(app.packageName, category)
                editedPackage = null
            },
            onDismiss = { editedPackage = null },
        )
    }
}

@Composable
private fun DayChips(days: List<LocalDate>, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(days) { day ->
            FilterChip(
                selected = day == selected,
                onClick = { onSelect(day) },
                label = { Text(if (day == days.first()) stringResource(R.string.today) else formatShortDate(day)) },
            )
        }
    }
}

@Composable
private fun ViewPicker(selected: MonitoringView, onSelect: (MonitoringView) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        MonitoringView.entries.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onSelect(view) },
                shape = SegmentedButtonDefaults.itemShape(index, MonitoringView.entries.size),
                icon = {},
            ) {
                Text(stringResource(view.label))
            }
        }
    }
}

@Composable
private fun Hint() {
    Text(
        text = stringResource(R.string.category_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun AppRow(app: AppUsage, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.change_category), onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        AppIcon(app.packageName)
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.app_details,
                    stringResource(app.category.label),
                    pluralStringResource(R.plurals.opened_times, app.opens, app.opens),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(formatDuration(app.time), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SessionRow(session: AppSession) {
    val timeFormat = DateFormat.getTimeFormat(LocalContext.current)
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        AppIcon(session.packageName)
        Column(Modifier.weight(1f)) {
            Text(session.label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.session_times,
                    timeFormat.format(Date(session.start)),
                    timeFormat.format(Date(session.end)),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = formatDuration((session.end - session.start).milliseconds),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
```

### `MonitoringViewModel.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/monitoring`

```kotlin
package com.smartfocus.ai.ui.monitoring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppSession
import com.smartfocus.ai.data.usage.AppUsage
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import com.smartfocus.ai.data.usage.VISIBLE_DAYS
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonitoringUiState(
    val hasAccess: Boolean,
    /** The days that can be chosen, latest first. */
    val days: List<LocalDate>,
    val selectedDate: LocalDate,
    val apps: List<AppUsage>,
    val sessions: List<AppSession>,
)

class MonitoringViewModel(
    private val repository: UsageRepository,
    private val usageAccess: UsageAccess,
) : ViewModel() {
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())
    private val today = MutableStateFlow(repository.today())
    private val chosenDate = MutableStateFlow<LocalDate?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<MonitoringUiState?> =
        combine(hasAccess, today, chosenDate, ::Triple).flatMapLatest { (access, today, chosen) ->
            val days = (0 until VISIBLE_DAYS).map(today::minusDays)
            val date = chosen?.takeIf { it in days } ?: today
            combine(repository.appUsage(date), repository.sessions(date)) { apps, sessions ->
                MonitoringUiState(access, days, date, apps, sessions)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        today.value = repository.today()
        viewModelScope.launch { repository.sync() }
    }

    fun selectDay(date: LocalDate) {
        chosenDate.value = date
    }

    fun setCategory(packageName: String, category: AppCategory) {
        viewModelScope.launch { repository.setCategory(packageName, category) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                MonitoringViewModel(app.usageRepository, app.usageAccess)
            }
        }
    }
}
```

### `SmartFocusNavHost.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/navigation`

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
    onReviewApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.Dashboard.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.Dashboard.route) { DashboardScreen(onReviewApps) }
        composable(TopLevelDestination.Assistant.route) { AssistantScreen() }
        composable(TopLevelDestination.Monitoring.route) { MonitoringScreen() }
        composable(TopLevelDestination.Focus.route) { FocusScreen() }
        composable(TopLevelDestination.Reports.route) { ReportsScreen() }
        composable(TopLevelDestination.Settings.route) { SettingsScreen() }
    }
}
```

### `UsageSyncWorker.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/work`

```kotlin
package com.smartfocus.ai.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartfocus.ai.SmartFocusApplication
import java.util.concurrent.TimeUnit

/** Saves usage in the background, so no history is lost if you do not open the app for days. */
class UsageSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        (applicationContext as SmartFocusApplication).usageRepository.sync()
        return Result.success()
    }

    companion object {
        /** Safe to call every time the app starts: an existing schedule is kept. */
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "usage-sync",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UsageSyncWorker>(6, TimeUnit.HOURS).build(),
            )
        }
    }
}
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
    <string name="placeholder_focus">Focus sessions, daily limits and rest periods will be set up here.</string>
    <string name="placeholder_reports">Daily, weekly and monthly reports, with PDF and CSV export, will appear here.</string>
    <string name="placeholder_settings">Monitoring, blocking, privacy and data deletion controls will appear here.</string>

    <!-- Time -->
    <string name="duration_hours">%1$dh</string>
    <string name="duration_minutes">%1$dm</string>
    <string name="duration_under_minute">&lt;1m</string>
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
    <string name="category_uncategorised">Not categorised</string>

    <!-- Dashboard -->
    <string name="score_title">Discipline score</string>
    <string name="score_description">Discipline score: %1$d out of 100</string>
    <string name="score_none">No discipline score for this day</string>
    <string name="score_up">Up %1$d from the day before</string>
    <string name="score_down">Down %1$d from the day before</string>
    <string name="score_same">Same as the day before</string>
    <string name="score_explain">How it works</string>
    <string name="score_hide">Hide</string>
    <string name="score_explanation">Up to 60 points come from balance: how much of your productive and unproductive time was productive. Up to 40 points come from restraint: you get all 40 with no unproductive time, and none after two hours. Neutral time, such as messages and uncategorised apps, does not count.</string>
    <string name="message_no_data">No phone use was recorded.</string>
    <string name="message_no_score">No productive or unproductive use to score yet.</string>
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
    <string name="uncategorised_notice">%1$s in apps that are not categorised is not part of the score.</string>
    <string name="review_apps">Review apps</string>

    <!-- Usage Access -->
    <string name="access_title">Allow Usage Access to begin</string>
    <string name="access_reads">SmartFocus needs to see which apps you open and for how long. It cannot see messages, passwords or anything else on your screen through this permission.</string>
    <string name="access_privacy">Your history stays on this phone. The app has no internet permission, so it cannot send it anywhere.</string>
    <string name="access_button">Open Android settings</string>
    <string name="access_help">Find SmartFocus AI in the list, turn it on, then come back. You can turn it off again at any time.</string>

    <!-- App Monitoring -->
    <string name="view_time">Time</string>
    <string name="view_opens">Opens</string>
    <string name="view_history">History</string>
    <string name="no_usage">No app use recorded for this day.</string>
    <string name="category_hint">Tap an app to change its category.</string>
    <string name="change_category">Change category</string>
    <string name="category_dialog_title">Category for %1$s</string>
    <string name="cancel">Cancel</string>
    <string name="session_times">%1$s – %2$s</string>
    <!-- For example "Social media · opened 5 times" -->
    <string name="app_details">%1$s · %2$s</string>
    <plurals name="opened_times">
        <item quantity="one">opened %d time</item>
        <item quantity="other">opened %d times</item>
    </plurals>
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
        TopLevelDestination.Dashboard to R.string.title_dashboard,
        TopLevelDestination.Assistant to R.string.placeholder_assistant,
        TopLevelDestination.Monitoring to R.string.title_monitoring,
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

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/data/usage`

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
    ).disciplineScore()

    @Test
    fun noPhoneUseHasNoScore() = assertNull(score())

    @Test
    fun onlyProductiveTimeScoresFull() = assertEquals(100, score(AppCategory.Research to 90))

    @Test
    fun neutralTimeAloneHasNoScore() =
        assertNull(score(AppCategory.Communication to 90, AppCategory.Uncategorised to 90))

    @Test
    fun neutralTimeDoesNotChangeTheScore() = assertEquals(
        score(AppCategory.Educational to 60, AppCategory.SocialMedia to 60),
        score(AppCategory.Educational to 60, AppCategory.SocialMedia to 60, AppCategory.Communication to 90),
    )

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

### `SessionsTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import com.smartfocus.ai.data.usage.UsageEvent.PhoneIdle
import com.smartfocus.ai.data.usage.UsageEvent.ScreenHidden
import com.smartfocus.ai.data.usage.UsageEvent.ScreenShown
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionsTest {
    private val now = 1_000_000L

    @Test
    fun openingAndClosingMakesOneSession() = assertEquals(
        listOf(Session("a", 10, 5_000)),
        sessionsFrom(listOf(ScreenShown("a", "Main", 10), ScreenHidden("a", "Main", 5_000)), now),
    )

    @Test
    fun appThatIsStillOpenEndsNow() = assertEquals(
        listOf(Session("a", 10, now)),
        sessionsFrom(listOf(ScreenShown("a", "Main", 10)), now),
    )

    @Test
    fun movingBetweenScreensOfOneAppIsOneOpening() = assertEquals(
        listOf(Session("a", 10, 9_000)),
        sessionsFrom(
            listOf(
                ScreenShown("a", "List", 10),
                ScreenHidden("a", "List", 4_000),
                ScreenShown("a", "Detail", 4_050),
                ScreenHidden("a", "Detail", 9_000),
            ),
            now,
        ),
    )

    @Test
    fun returningLaterIsASecondOpening() = assertEquals(
        listOf(Session("a", 10, 4_000), Session("a", 60_000, 70_000)),
        sessionsFrom(
            listOf(
                ScreenShown("a", "Main", 10),
                ScreenHidden("a", "Main", 4_000),
                ScreenShown("a", "Main", 60_000),
                ScreenHidden("a", "Main", 70_000),
            ),
            now,
        ),
    )

    @Test
    fun splitScreenIsNeverCountedTwice() = assertEquals(
        listOf(Session("a", 0, 10_000), Session("b", 10_000, 20_000), Session("a", 20_000, 30_000)),
        sessionsFrom(
            listOf(
                ScreenShown("a", "Main", 0),
                ScreenShown("b", "Main", 10_000),
                ScreenHidden("b", "Main", 20_000),
                ScreenHidden("a", "Main", 30_000),
            ),
            now,
        ),
    )

    @Test
    fun turningTheScreenOffEndsTheSession() = assertEquals(
        listOf(Session("a", 0, 10_000)),
        sessionsFrom(listOf(ScreenShown("a", "Main", 0), PhoneIdle(10_000)), now),
    )

    @Test
    fun sessionAcrossMidnightIsSplitButOpenedOnce() {
        val zone = ZoneId.of("Asia/Kolkata")
        val second = LocalDate.of(2026, 1, 2)
        val midnight = second.startMillis(zone)
        assertEquals(
            listOf(
                DaySession(second.minusDays(1), "a", midnight - 5_000, midnight, isOpening = true),
                DaySession(second, "a", midnight, midnight + 7_000, isOpening = false),
            ),
            Session("a", midnight - 5_000, midnight + 7_000).splitByDay(zone),
        )
    }

    @Test
    fun mixedContentAppsAreNotJudgedByName() {
        assertEquals(AppCategory.Uncategorised, defaultCategory("com.google.android.youtube", 2))
        assertEquals(AppCategory.Uncategorised, defaultCategory("some.unknown.app", -1))
        assertEquals(AppCategory.SocialMedia, defaultCategory("com.instagram.android", -1))
    }
}
```

### `UsageRepositoryTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.app.Application
import androidx.room.Room
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.usage.UsageEvent.ScreenHidden
import com.smartfocus.ai.data.usage.UsageEvent.ScreenShown
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Uses the real database in memory, with made-up Android events. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UsageRepositoryTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val monday = LocalDate.of(2026, 1, 5)
    private var now = at(monday, 12)
    private var access = true
    private var events = listOf<UsageEvent>()

    private val database = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(),
        SmartFocusDatabase::class.java,
    ).build()

    private val repository = UsageRepository(
        dao = database.usageDao(),
        eventSource = { from, to -> events.filter { it.time in from..to } },
        catalog = { if (it == "launcher") null else InstalledApp(it, it.uppercase(), AppCategory.Uncategorised) },
        hasAccess = { access },
        clock = { Clock.fixed(java.time.Instant.ofEpochMilli(now), zone) },
    )

    @After
    fun close() = database.close()

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    private fun use(app: String, date: LocalDate, hour: Int, minutes: Int) = listOf(
        ScreenShown(app, "Main", at(date, hour)),
        ScreenHidden(app, "Main", at(date, hour, minutes)),
    )

    private suspend fun usage(date: LocalDate) =
        repository.appUsage(date).first().associate { it.packageName to (it.time to it.opens) }

    @Test
    fun addsUpTimeAndOpeningsPerApp() = runBlocking {
        events = use("a", monday, 8, 10) + use("launcher", monday, 9, 30) + use("a", monday, 10, 5)
        repository.sync()
        assertEquals(mapOf("a" to (15.minutes to 2)), usage(monday))
        assertEquals(15.minutes, repository.lastSevenDays().first().last().screenTime)
    }

    @Test
    fun syncingAgainDoesNotCountTwice() = runBlocking {
        events = use("a", monday, 8, 10)
        repository.sync()
        repository.sync()
        assertEquals(mapOf("a" to (10.minutes to 1)), usage(monday))
    }

    @Test
    fun historyStaysWhenAndroidForgetsOldEvents() = runBlocking {
        events = use("a", monday, 8, 10)
        repository.sync()
        val tuesday = monday.plusDays(1)
        now = at(tuesday, 12)
        events = events + use("b", tuesday, 9, 20)
        repository.sync()
        events = use("b", tuesday, 9, 20)
        repository.sync()
        assertEquals(mapOf("a" to (10.minutes to 1)), usage(monday))
        assertEquals(mapOf("b" to (20.minutes to 1)), usage(tuesday))
    }

    @Test
    fun chosenCategorySurvivesSync() = runBlocking {
        events = use("a", monday, 8, 10)
        repository.sync()
        repository.setCategory("a", AppCategory.Research)
        repository.sync()
        assertEquals(AppCategory.Research, repository.appUsage(monday).first().single().category)
    }

    @Test
    fun nothingIsReadWithoutPermission() = runBlocking {
        access = false
        events = use("a", monday, 8, 10)
        repository.sync()
        assertTrue(usage(monday).isEmpty())
    }
}
```

### `DashboardScreenTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class DashboardScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val friday = LocalDate.of(2026, 1, 2)
    private val days = listOf(
        DayUsage(friday.minusDays(1), mapOf(AppCategory.Educational to 60.minutes, AppCategory.SocialMedia to 60.minutes)),
        DayUsage(friday, mapOf(AppCategory.Research to 90.minutes, AppCategory.Uncategorised to 45.minutes)),
    )
    private var reviewed = false

    private fun show(days: List<DayUsage>, hasAccess: Boolean) {
        var selected by mutableStateOf<LocalDate?>(null)
        rule.setContent {
            dashboardState(days, selected, hasAccess)?.let {
                DashboardContent(it, onSelectDay = { day -> selected = day }, onReviewApps = { reviewed = true })
            }
        }
    }

    @Test
    fun tappingADayShowsThatDay() {
        show(days, hasAccess = true)
        rule.onNodeWithContentDescription("Discipline score: 100 out of 100").assertExists()

        val thursday = rule.onNode(isSelectable() and hasContentDescription("Thursday, January 1", substring = true))
        thursday.performScrollTo().performClick()

        thursday.assertIsSelected()
        rule.onNodeWithText("Thursday, January 1").assertExists()
        rule.onNodeWithContentDescription("Discipline score: 50 out of 100").assertExists()
    }

    @Test
    fun uncategorisedTimeLeadsToAppReview() {
        show(days, hasAccess = true)
        rule.onNodeWithText("45m in apps that are not categorised", substring = true).assertExists()
        rule.onNodeWithText("Review apps").performScrollTo().performClick()
        assertTrue(reviewed)
    }

    @Test
    fun scoreExplanationOpensAndCloses() {
        show(days, hasAccess = true)
        rule.onNodeWithText("How it works").performScrollTo().performClick()
        rule.onNodeWithText("Up to 60 points", substring = true).assertExists()
        rule.onNodeWithText("Hide").performScrollTo().performClick()
        rule.onNodeWithText("Up to 60 points", substring = true).assertDoesNotExist()
    }

    @Test
    fun withoutAccessOrHistoryOnlyThePermissionIsExplained() {
        show(listOf(DayUsage(friday, emptyMap())), hasAccess = false)
        rule.onNodeWithText("Allow Usage Access to begin").assertExists()
        rule.onNodeWithText("Discipline score").assertDoesNotExist()
    }

    @Test
    fun earlierHistoryStaysVisibleWithoutAccess() {
        show(days, hasAccess = false)
        rule.onNodeWithText("Allow Usage Access to begin").assertExists()
        rule.onNodeWithText("Discipline score").assertExists()
    }
}
```

### `DashboardStateTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/ui/dashboard`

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
        DayUsage(date, mapOf(category to 120.minutes))

    @Test
    fun showsLatestDayFirstAndComparesWithDayBefore() {
        val state = dashboardState(days, selectedDate = null, hasAccess = true)!!
        assertEquals(todayUsage, state.selected)
        assertTrue(state.isLatestDay)
        assertEquals(100, state.score)
        assertEquals(100, state.scoreChange)
    }

    @Test
    fun oldestDayHasNoComparison() {
        val state = dashboardState(days, yesterdayUsage.date, hasAccess = true)!!
        assertEquals(yesterdayUsage, state.selected)
        assertFalse(state.isLatestDay)
        assertNull(state.scoreChange)
    }

    @Test
    fun selectionThatLeftTheWeekFallsBackToLatestDay() {
        assertEquals(todayUsage, dashboardState(days, today.minusDays(30), true)!!.selected)
    }

    @Test
    fun noDaysMeansNoState() = assertNull(dashboardState(emptyList(), null, true))

    @Test
    fun onlyNoticeableUncategorisedTimeIsPointedOut() {
        fun notice(minutes: Int) = dashboardState(
            listOf(DayUsage(today, mapOf(AppCategory.Uncategorised to minutes.minutes))),
            selectedDate = null,
            hasAccess = true,
        )!!.uncategorisedTime
        assertNull(notice(14))
        assertEquals(15.minutes, notice(15))
    }

    @Test
    fun axisCoversTheLongestDay() {
        assertEquals(1, axisStepHours(0.hours))
        assertEquals(1, axisStepHours(4.hours))
        assertEquals(2, axisStepHours(4.hours + 1.minutes))
        assertEquals(6, axisStepHours(24.hours))
    }
}
```

### `MonitoringScreenTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/monitoring`

```kotlin
package com.smartfocus.ai.ui.monitoring

import android.app.Application
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppSession
import com.smartfocus.ai.data.usage.AppUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w400dp-h800dp", application = Application::class)
class MonitoringScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = LocalDate.of(2026, 1, 2)
    private val state = MonitoringUiState(
        hasAccess = true,
        days = listOf(today, today.minusDays(1)),
        selectedDate = today,
        apps = listOf(
            AppUsage("tube", "Tube", AppCategory.Uncategorised, 80.minutes, opens = 1),
            AppUsage("chat", "Chat", AppCategory.Communication, 20.minutes, opens = 30),
        ),
        sessions = listOf(AppSession("tube", "Tube", 0, 80.minutes.inWholeMilliseconds)),
    )
    private val changes = mutableListOf<Pair<String, AppCategory>>()

    private fun show(state: MonitoringUiState) = rule.setContent {
        MonitoringContent(state, onSelectDay = {}, onSetCategory = { app, category -> changes += app to category })
    }

    private fun top(text: String) = rule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    @Test
    fun sortsByTimeOrByOpenings() {
        show(state)
        rule.onNodeWithText("opened 1 time", substring = true).assertExists()
        assertTrue(top("Tube") < top("Chat"))
        rule.onNodeWithText("Opens").performClick()
        assertTrue(top("Chat") < top("Tube"))
    }

    @Test
    fun tappingAnAppChangesItsCategory() {
        show(state)
        rule.onNodeWithText("Tube").performClick()
        rule.onNode(isSelectable() and hasText("Not categorised")).assertIsSelected()
        rule.onNode(isSelectable() and hasText("Educational")).performClick()
        assertEquals(listOf("tube" to AppCategory.Educational), changes)
        rule.onNodeWithText("Category for Tube").assertDoesNotExist()
    }

    @Test
    fun historyShowsOpeningsAndClosings() {
        show(state)
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("1h 20m").assertExists()
        rule.onNodeWithText("Chat").assertDoesNotExist()
    }

    @Test
    fun emptyDaySaysSo() {
        show(state.copy(apps = emptyList(), sessions = emptyList()))
        rule.onNodeWithText("No app use recorded for this day.").assertExists()
    }

    @Test
    fun withoutAccessThePermissionIsExplained() {
        show(state.copy(hasAccess = false, apps = emptyList(), sessions = emptyList()))
        rule.onNodeWithText("Allow Usage Access to begin").assertExists()
        rule.onNodeWithText("History").assertDoesNotExist()
    }
}
```
