# AppTrace Android

[![JitPack](https://jitpack.io/v/eng-amanullah/apptrace-android.svg)](https://jitpack.io/#eng-amanullah/apptrace-android)

AppTrace is a **debug-only Android inspector** for network traffic, events, crashes, ANRs, API mocking, and local DB snapshots — built with Kotlin + Jetpack Compose.

Looking for Flutter? See [apptrace_flutter on pub.dev](https://pub.dev/packages/apptrace_flutter) ([GitHub](https://github.com/eng-amanullah/apptrace-flutter)).

If you use Chucker-style tooling today, AppTrace gives you that plus **event/crash/ANR timeline**, **mock rules**, **local DB visibility**, and an optional **floating bubble inspector**.

## What You Get

- Live HTTP capture from OkHttp interceptor with `Cache-Control: max-age` support and inline `CACHED` badge
- Lazy disk-backed network body storage (split metadata vs. payload) for fast startup & smooth scrolling on multi-MB JSON
- Tree-only JSON viewer with automatic background pagination, live search scrolling, full-width ripples, and native long-press text selection & copy everywhere
- Request/response headers + body previews + direct topbar Copy cURL & Share actions
- Crash and ANR timeline with event stream
- API mocking (match by method/path, delay, status/body override, chunked large-body editor, prefill from response)
- Local DB + SharedPreferences scanning and inspection
- Session export (text + HAR)
- Persistent notification summary + redesigned OS floating bubble (live API & Crash/ANR/Leak badges, compact two-line endpoint peek flyout, isolated navigation, cold-start auto-init loader)
- On-device **Device Studio** built-in (Logcat, Leaks, Profiler, Compose Recompositions, **Tools**)
- **Replay & Edit Request** in Network Detail (method dropdown, editable URL/headers/body, safe large-payload >32 KB handling)
- **Network Throttling & Offline Simulation** in Settings (`Off`, `4G`, `Slow 3G`, `3s Lag`, `HTTP 500`, `Offline`)
- Unified dual Jump-to-Top / Jump-to-Bottom scrollbar pill across long lists & JSON views
- Delayed shimmers (`150 ms`) and in-app multi-line Snackbar/Banner messages (no truncated system Toasts)
- Light / Dark / System theme, compact feed density, and English + বাংলা language support
- Biometric lock (verifies before enabling, no lock-screen flash, retry screen on cancel, configurable grace period) & automatic log retention pruning

## Install (JitPack)

Add JitPack in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

### Option 1 (Recommended): Zero Bytes in Release (No `apptrace-no-op` Needed)

Add **only** `debugImplementation` + the debug-only Gradle plugin — **nothing** is added to your release APK (0 bytes, 0 dependencies, 0 lines of Kotlin in `src/main/`):

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://jitpack.io") }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.apptrace.compose-tracker") {
                useModule("com.github.eng-amanullah.apptrace-android:compose-gradle-plugin:${requested.version}")
            }
        }
    }
}
```

```kotlin
// app/build.gradle.kts
plugins {
    id("com.apptrace.compose-tracker") version "1.0.12"
}

dependencies {
    debugImplementation("com.github.eng-amanullah.apptrace-android:apptrace:1.0.12")
    // No releaseImplementation needed!
}
```

> **Note:** With Option 1, do **not** call `AppTrace.*` directly inside `src/main/`. Everything (OkHttp, Firebase Analytics events, crashes, ANRs, Logcat, Leaks, Profiler, Screens, Compose, DB/Prefs, JobScheduler/WorkManager, Notification & Bubble) works automatically in debug builds. If you need custom `AppTrace.*` calls, put them inside `src/debug/` — or use Option 2 below.

### Option 2: Calling `AppTrace.*` Directly in `src/main/`

If you want to call `AppTrace.logEvent(...)`, `AppTrace.addMockRule(...)`, `AppTrace.Overlay { ... }`, etc. inside `src/main/` without `src/debug/` source sets:

```kotlin
val appTraceVersion = "1.0.12"

dependencies {
    debugImplementation("com.github.eng-amanullah.apptrace-android:apptrace:$appTraceVersion")
    releaseImplementation("com.github.eng-amanullah.apptrace-android:apptrace-no-op:$appTraceVersion")
}
```

### Using Version Catalog (`libs.versions.toml`)

`gradle/libs.versions.toml`:

```toml
[versions]
apptrace = "1.0.12"

[libraries]
apptrace-debug = { group = "com.github.eng-amanullah.apptrace-android", name = "apptrace", version.ref = "apptrace" }
apptrace-noop = { group = "com.github.eng-amanullah.apptrace-android", name = "apptrace-no-op", version.ref = "apptrace" }
```

`build.gradle.kts`:

```kotlin
dependencies {
    debugImplementation(libs.apptrace.debug)
    // Optional: only needed if you call AppTrace.* inside src/main/
    releaseImplementation(libs.apptrace.noop)
}
```

## Quick Start

AppTrace **auto-initializes** in debug builds — no `Application.onCreate()` setup needed.

```kotlin
import com.apptrace.AppTrace
import okhttp3.OkHttpClient

// 1) Attach interceptor to your OkHttp client
val client = OkHttpClient.Builder()
    .addInterceptor(AppTrace.okhttpInterceptor())
    .build()

// 2) Optional: wrap your root Compose content for auto bubble sync
AppTrace.Overlay(context = this) {
    YourApp()
}
```

Open inspector manually when needed:

```kotlin
AppTrace.openInspector(context)
```

## Device Studio (Included)

All Device Studio tabs are bundled in `apptrace` — no extra dependencies required:

- **Logcat** — live host-app PID logs with OS/OEM/ART noise filtered out
- **Leaks** — destroyed Activity retention warnings
- **Profiler** — live FPS, jank, JVM/native heap, and thread count
- **Screens** — unified **Lifecycle** (automatic Activity, Fragment, and Compose screen transitions with `ACT`/`FRG`/`SCR` badges) + **Compose** (recomposition count, rate, and stability)
- **Tools** — Device & Build Info + Copy Report, Deeplink Launcher with history, App Info / Clear Cache / Restart App, File & Cache Browser (`cacheDir` / `filesDir`), Layout Hierarchy Snapshot, Feature Flag Overrides, Background Jobs Viewer (**JobScheduler** & **WorkManager** auto-discovered with zero setup), and Shareable Full Bug Snapshot (`.md`). **No extra Android permissions required** — auto-initializes with zero host setup.

### Optional Host Hooks for Device Studio → Tools

All Tools features work out of the box — including **JobScheduler** and **WorkManager** auto-discovery. You only need a hook if you want **Feature Flag overrides** or custom non-OS coroutine jobs (zero extra dependencies required):

```kotlin
import com.apptrace.feature.tools.devtools.BackgroundJobRecord
import com.apptrace.feature.tools.devtools.BackgroundJobStatus
import com.apptrace.feature.tools.devtools.BackgroundJobsRegistry
import com.apptrace.feature.tools.devtools.FeatureFlagRegistry

// 1) Optional: Feature Flags / Remote Config Overrides (one-line map mirror)
FeatureFlagRegistry.registerAll(
    mapOf(
        "new_checkout" to false,
        "banner_text" to "Welcome",
    ),
)
val enabled = FeatureFlagRegistry.getBoolean("new_checkout", fallback = false)
val banner = FeatureFlagRegistry.getString("banner_text", fallback = "")

// 2) Optional: Custom non-OS jobs (JobScheduler & WorkManager are auto-detected)
BackgroundJobsRegistry.record(
    BackgroundJobRecord(
        id = "sync_job_1",
        name = "CustomSyncCoroutine",
        status = BackgroundJobStatus.RUNNING,
    ),
)
```

### Zero-Host-Code Auto-Instrumentation (Optional — OkHttp + Firebase Events + Compose + Screens)

Apply the `com.apptrace.compose-tracker` Gradle plugin once in your app module to enable **zero lines of Kotlin** in debug builds for:
- **Automatic OkHttp HTTP capture** — instruments `okhttp3.OkHttpClient$Builder.build()` so every client in the app (including Retrofit, Coil, Apollo, and third-party SDKs) attaches `AppTrace.okhttpInterceptor()` automatically, with duplicate protection if you also add it manually.
- **Automatic Analytics event capture** — zero-code instrumentation for **Firebase Analytics**, **Mixpanel**, **Amplitude** (Legacy & Kotlin SDKs), **Segment** (Java & Kotlin SDKs), **AppsFlyer**, **CleverTap**, **Braze**, and **MoEngage** (JSON payloads open in the collapsible JSON tree viewer; Bundle/`key=value` payloads render as Properties).
- **Automatic Compose & Screen tracking** — instruments `@Composable` functions and automatically records `SCR` transitions in the unified **Screens** tab.

1. In `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://jitpack.io") }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.apptrace.compose-tracker") {
                useModule("com.github.eng-amanullah.apptrace-android:compose-gradle-plugin:${requested.version}")
            }
        }
    }
}
```

2. In your app module's `build.gradle.kts`:

```kotlin
plugins {
    id("com.apptrace.compose-tracker") version "1.0.12"
}
```

> Runs on **debug builds only** (zero code injected into release APKs). Using `InstrumentationScope.ALL`, applying it **once in `:app/build.gradle.kts`** automatically covers `:app` and all `:feature:*` library modules in multi-module host apps while skipping `@Preview`, synthetic helpers, `com.apptrace.*`, `androidx.*`, `android.*`, `kotlin.*`, `kotlinx.*`, `java.*`, `com.google.*` (except `FirebaseAnalytics.logEvent`), and `okio.*` (only `okhttp3.OkHttpClient$Builder.build()` is instrumented in `okhttp3.*`).

## Host Integration Behavior Matrix

| Area | Default | Config |
|---|---|---|
| Notification runtime prompt (Android 13+) | SDK auto-requests on first resumed host Activity | `autoRequestNotificationPermission = false` to disable auto-prompt |
| Captured logs/events/db persistence | Enabled (auto-pruned by retention window in Settings) | `persistCapturedData = false` for ephemeral per-process storage |
| Mock rules persistence | Enabled | `persistMockRules = false` to keep mocks ephemeral |
| Domain filtering | Auto-detected from captured traffic (multi-domain) | `appDomains = setOf(...)` for manual overrides |
| Biometric lock | Off | Enable in Settings, with 30s/2m/5m grace period (requires auth to disable) |

## Privacy & Storage Policy

- AppTrace stores data **only in app-private internal storage** (no external/shared storage).
- Persisted index files (`network_logs.json`, `trace_events.json`, `db_tables.json`, `mock_rules.json`) and lazy HTTP body files (`network_bodies/*.req` / `*.res`) are **encrypted at rest with Android Keystore AES-256-GCM** (unique random 12-byte IV + 128-bit auth tag per write; no NDK binary bloat across ABIs).
- Legacy plaintext files are read transparently and upgraded to encrypted storage on the next write.
- Export files are created in app cache, auto-cleaned after 24 hours, and capped to a size limit.
- For strict privacy defaults in production testing, keep:
  - `persistCapturedData = false`
  - `autoRequestNotificationPermission = false` (if you want host-controlled consent UX)

## Debug-Only Safety (Release Impact)

- **Option 1 (`debugImplementation` + `com.apptrace.compose-tracker` plugin only):** Literally **0 dependencies and 0 bytes** in your release APK. No `apptrace-no-op` required.
- **Option 2 (`debugImplementation` + `releaseImplementation(apptrace-no-op)`):** Only needed if you call `AppTrace.*` directly inside `src/main/`. Every stub method is empty (`= Unit`), so **no ProGuard/R8 `-keep` rules are needed** — when `isMinifyEnabled = true`, R8 inlines and strips them completely (~0 KB impact).

## Public API Cheatsheet

```kotlin
AppTrace.logEvent(title = "Checkout", subtitle = "Order #1042", meta = "Analytics")
AppTrace.logCrash(throwable)
AppTrace.logAnr(title = "Main Thread Blocked", blockedMs = 5200L)
AppTrace.trackRecomposition(name = "ProductCard", tag = "Home")

AppTrace.addMockRule(rule)
AppTrace.toggleMockRule(rule.id)
AppTrace.removeMockRule(rule.id)

AppTrace.registerDbTable(table)
AppTrace.refreshDbTables()
AppTrace.clearDbTable(name = "users")

AppTrace.requestNotificationPermission(activity)
AppTrace.refreshNotification()
AppTrace.openAsBubble(context)
AppTrace.pruneExpiredLogs()
AppTrace.clearAll()

// Optional Tools hooks (debug-only)
FeatureFlagRegistry.registerBoolean("new_checkout", defaultValue = false)
FeatureFlagRegistry.getBoolean("new_checkout", fallback = false)
BackgroundJobsRegistry.record(BackgroundJobRecord(id = "sync-1", name = "SyncWorker", status = BackgroundJobStatus.RUNNING))
```

## Requirements

- `minSdk` 24+
- `compileSdk` 35
- Java 17
- Kotlin 2.x
- OkHttp integration point

## Module Layout (High Level)

- `:apptrace` → debug SDK facade
- `:apptrace-no-op` → release stub (API-compatible no-op)
- `:core:common`, `:core:network`, `:core:ui`
- `:domain`, `:data`
- `:feature:inspector`, `:feature:feed`, `:feature:mock`, `:feature:db`, `:feature:settings`, `:feature:detail`, `:feature:logcat`, `:feature:leaks`, `:feature:profiler`
- `:sample` demo app

## Build / Verify

```bash
./gradlew test
./gradlew :sample:assembleDebug
./gradlew :sample:assembleRelease
```
