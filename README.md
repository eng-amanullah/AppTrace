# AppTrace Android

[![JitPack v1.0.0](https://img.shields.io/badge/JitPack-v1.0.0-0A7BBB?logo=jitpack)](https://jitpack.io/#eng-amanullah/AppTrace/v1.0.0)

AppTrace is a **debug-only Android inspector** for network traffic, events, crashes, ANRs, API mocking, and local DB snapshots — built with Kotlin + Jetpack Compose.

If you use Chucker-style tooling today, AppTrace gives you that plus **event/crash/ANR timeline**, **mock rules**, **local DB visibility**, and an optional **floating bubble inspector**.

## What You Get

- Live HTTP capture from OkHttp interceptor
- Request/response headers + body previews + cURL copy/share
- Crash and ANR timeline with event stream
- API mocking (match by method/path, delay, status/body override)
- Local DB + SharedPreferences scanning and inspection
- Session export (text + HAR)
- Persistent notification summary + optional OS bubble
- English + বাংলা UI language support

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
dependencies {
    debugImplementation("com.github.eng-amanullah.AppTrace:apptrace:v1.0.0")
    releaseImplementation("com.github.eng-amanullah.AppTrace:apptrace-no-op:v1.0.0")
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
