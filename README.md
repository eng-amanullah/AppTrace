# AppTrace Android

[![](https://jitpack.io/v/eng-amanullah/AppTrace.svg)](https://jitpack.io/#eng-amanullah/AppTrace)

Native Kotlin + Jetpack Compose companion library for **AppTrace** — an in-app network, event, crash, ANR, mock, and local database inspector designed for developers, QA, UAT, and backend teams.

## Architecture

- **Kotlin 2.1 + Gradle Kotlin DSL + Version Catalog (`libs.versions.toml`)**
- **Multi-module Clean Architecture:**
  - `:core:common`, `:core:network`, `:core:ui`
  - `:domain` (entities, repository interfaces, abstracted use cases, HAR exporter)
  - `:data` (in-memory/SharedPreferences repositories, notification service, crash handler, ANR watchdog)
  - `:feature:inspector`, `:feature:feed`, `:feature:mock`, `:feature:db`, `:feature:settings`, `:feature:detail`
  - `:apptrace` (public debug SDK) & `:apptrace-no-op` (empty release stub)
  - `:sample` (demo app)
- **MVI** (`MviIntent` / `MviState` / `MviEffect` / `InspectorStore`) + `StateFlow`
- **Jetpack Compose + Material 3** (Edge-to-edge, Light/Dark/System themes, English & বাংলা)
- **OkHttp Interceptor** with live request/response capture, header redaction, and **API Mocking**
- **Crash Handler + ANR Watchdog + Alert Vibration + Chucker-style Persistent Notification**
- **OS Floating Bubble** with live count badge and full inspector UI inside the bubble

## Installation (JitPack — Debug Only)

1. Add JitPack to your `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

2. Add the debug library and release no-op stub to your `app/build.gradle.kts`:

```kotlin
dependencies {
    debugImplementation("com.github.eng-amanullah.AppTrace:apptrace:v1.0.0")
    releaseImplementation("com.github.eng-amanullah.AppTrace:apptrace-no-op:v1.0.0")
}
```

No `if (BuildConfig.DEBUG)` checks are needed in your code, and zero inspector UI, code, or manifest permissions (`SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS`) ship in release APKs.

*(Requirements: `minSdk >= 24`, `compileSdk 35`, Java 17, Kotlin 2.x, Jetpack Compose.)*

## Quick Start

```kotlin
import com.apptrace.AppTrace
import com.apptrace.core.config.AppTraceConfig
// Optional models:
// import com.apptrace.domain.model.DbTable
// import com.apptrace.domain.model.MockRule

// 1. Initialize in Application/Activity onCreate
AppTrace.init(
    context = this,
    config = AppTraceConfig(appDomain = "api.example.com"),
)

// 2. Attach to OkHttp
val client = OkHttpClient.Builder()
    .addInterceptor(AppTrace.okhttpInterceptor())
    .build()

// 3. Wrap root Compose UI (handles POST_NOTIFICATIONS & OS Bubble)
AppTrace.Overlay(context = this) {
    YourApp()
}
```

### Optional Helpers

```kotlin
AppTrace.logEvent(title = "Checkout", subtitle = "Order #1042", meta = "Analytics")
AppTrace.logCrash(throwable)
AppTrace.logAnr(title = "Main Thread Blocked", blockedMs = 5200L)
AppTrace.addMockRule(rule)
AppTrace.toggleMockRule(rule.id)
AppTrace.removeMockRule(rule.id)
AppTrace.registerDbTable(table)
AppTrace.clearDbTable(name = "users")
AppTrace.refreshDbTables()
AppTrace.clearAll()
AppTrace.requestNotificationPermission(activity)
AppTrace.openInspector(context)
AppTrace.openAsBubble(context)
```

## Build & Test

```bash
./gradlew test
./gradlew :sample:assembleDebug
./gradlew :sample:assembleRelease
```
