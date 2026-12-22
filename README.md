# AppTrace Android

Native Kotlin + Jetpack Compose companion library for **AppTrace**, mirroring the Flutter package's architecture and features using:

- **Kotlin 2.1 + Gradle Kotlin DSL + Version Catalog (`libs.versions.toml`)**
- **Multi-module Clean Architecture:** `:core`, `:domain`, `:data`, `:feature-inspector`, `:apptrace`, `:sample`
- **MVI** (`MviIntent` / `MviState` / `MviEffect` / `InspectorStore`) + `StateFlow`
- **Jetpack Compose + Material 3** (Edge-to-edge, Light/Dark/System themes, English & বাংলা)
- **OkHttp Interceptor** with live request/response capture, header redaction, and **API Mocking**
- **Crash Handler + ANR Watchdog + Alert Vibration (`Vibrator`) + Chucker-style Persistent Notification**
- **Draggable & Resizable Floating Overlay Bubble** with numbered left badges, accordion `Request`/`Response` preview, copy button, and directional first/last scroll jump
- **Local DB Inspector** supporting Room, SQLite, DataStore, SharedPreferences, Hive, Isar, Secure Storage, and Web store types with per-table swipe navigation and sensitive value masking

## Quick Start

```kotlin
// 1. Initialize in Application/Activity onCreate
AppTrace.init(context, config = AppTraceConfig(appDomain = "api.example.com"))

// 2. Attach to OkHttp
val client = OkHttpClient.Builder()
    .addInterceptor(AppTrace.okhttpInterceptor())
    .build()

// 3. Wrap root Compose UI with the floating bubble overlay
AppTrace.Overlay(context = this) {
    YourApp()
}
```

## Build & Test

```bash
cd apptrace-android
./gradlew test
./gradlew :sample:assembleDebug
```
