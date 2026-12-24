# AppTrace Android

[![JitPack v1.0.0](https://img.shields.io/badge/JitPack-v1.0.0-0A7BBB?logo=jitpack)](https://jitpack.io/#eng-amanullah/apptrace-android/v1.0.0)

AppTrace is a **debug-only Android inspector** for network traffic, events, crashes, ANRs, API mocking, and local DB snapshots — built with Kotlin + Jetpack Compose.

Looking for Flutter? See [apptrace_flutter on pub.dev](https://pub.dev/packages/apptrace_flutter) ([GitHub](https://github.com/eng-amanullah/apptrace-flutter)).

If you use Chucker-style tooling today, AppTrace gives you that plus **event/crash/ANR timeline**, **mock rules**, **local DB visibility**, and an optional **floating bubble inspector**.

## What You Get

- Live HTTP capture from OkHttp interceptor
- Request/response headers + body previews + cURL copy/share
- Crash and ANR timeline with event stream
- API mocking (match by method/path, delay, status/body override)
- Local DB + SharedPreferences scanning and inspection
- Session export (text + HAR)
- Persistent notification summary + optional OS floating bubble (live error badge & `MOCK` indicator)
- On-device **Device Studio** (optional modules: Logcat, Memory Leaks, Live Profiler)
- Light / Dark / System theme, compact feed density, and English + বাংলা language support
- Biometric lock with configurable grace period & automatic log retention pruning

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

Add dependencies in your app module:

```kotlin
val appTraceVersion = "1.0.0"

dependencies {
    debugImplementation("com.github.eng-amanullah.apptrace-android:apptrace:$appTraceVersion")
    releaseImplementation("com.github.eng-amanullah.apptrace-android:apptrace-no-op:$appTraceVersion")
}
```

### Using Version Catalog (`libs.versions.toml`) — Recommended

`gradle/libs.versions.toml`:

```toml
[versions]
apptrace = "1.0.0"

[libraries]
apptrace-debug = { group = "com.github.eng-amanullah.apptrace-android", name = "apptrace", version.ref = "apptrace" }
apptrace-noop = { group = "com.github.eng-amanullah.apptrace-android", name = "apptrace-no-op", version.ref = "apptrace" }
# Optional Device Studio modules:
apptrace-logcat = { group = "com.github.eng-amanullah.apptrace-android", name = "apptrace-logcat", version.ref = "apptrace" }
apptrace-leaks = { group = "com.github.eng-amanullah.apptrace-android", name = "apptrace-leaks", version.ref = "apptrace" }
apptrace-profiler = { group = "com.github.eng-amanullah.apptrace-android", name = "apptrace-profiler", version.ref = "apptrace" }
```

`build.gradle.kts`:

```kotlin
dependencies {
    debugImplementation(libs.apptrace.debug)
    releaseImplementation(libs.apptrace.noop)
}
```

## Quick Start

```kotlin
import com.apptrace.AppTrace
import okhttp3.OkHttpClient

// 1) Initialize (Application or first Activity)
AppTrace.init(context = this)

// Optional manual override when needed:
// AppTrace.init(context = this, config = AppTraceConfig(appDomains = setOf("api.example.com", "cdn.example.com")))

// Optional privacy/UX tuning:
// AppTrace.init(
//   context = this,
//   config = AppTraceConfig(
//     persistCapturedData = true,                   // default true (auto-pruned by retention setting)
//     persistMockRules = true,                      // default true
//     autoRequestNotificationPermission = true,     // default true
//   ),
// )

// 2) Attach interceptor to your OkHttp client
val client = OkHttpClient.Builder()
    .addInterceptor(AppTrace.okhttpInterceptor())
    .build()

// 3) Wrap your root Compose content
AppTrace.Overlay(context = this) {
    YourApp()
}
```

Open inspector manually when needed:

```kotlin
AppTrace.openInspector(context)
```

## Optional Device Studio Modules (JitPack)

Add only the tools you need in debug builds. Device Studio auto-detects whichever modules are on the classpath:

```kotlin
val appTraceVersion = "1.0.0"

dependencies {
    debugImplementation("com.github.eng-amanullah.apptrace-android:apptrace-logcat:$appTraceVersion")
    debugImplementation("com.github.eng-amanullah.apptrace-android:apptrace-leaks:$appTraceVersion")
    debugImplementation("com.github.eng-amanullah.apptrace-android:apptrace-profiler:$appTraceVersion")
}
```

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
- Export files are created in app cache, auto-cleaned after 24 hours, and capped to a size limit.
- For strict privacy defaults in production testing, keep:
  - `persistCapturedData = false`
  - `autoRequestNotificationPermission = false` (if you want host-controlled consent UX)

## Debug-Only Safety (Release Impact)

Use the two dependencies exactly as above (`debugImplementation` + `releaseImplementation`).

- `:apptrace` (debug): full inspector behavior
- `:apptrace-no-op` (release): same API, no-op implementation

That means **no runtime inspector behavior in release**, and no need for `if (BuildConfig.DEBUG)` guards in app code.

## Public API Cheatsheet

```kotlin
AppTrace.logEvent(title = "Checkout", subtitle = "Order #1042", meta = "Analytics")
AppTrace.logCrash(throwable)
AppTrace.logAnr(title = "Main Thread Blocked", blockedMs = 5200L)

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
- `:apptrace-logcat`, `:apptrace-leaks`, `:apptrace-profiler` → optional Device Studio modules
- `:core:common`, `:core:network`, `:core:ui`
- `:domain`, `:data`
- `:feature:inspector`, `:feature:feed`, `:feature:mock`, `:feature:db`, `:feature:settings`, `:feature:detail`
- `:sample` demo app

## Build / Verify

```bash
./gradlew test
./gradlew :sample:assembleDebug
./gradlew :sample:assembleRelease
```
