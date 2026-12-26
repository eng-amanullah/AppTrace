import java.io.File

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.apptrace"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = JavaVersion.VERSION_17.toString()
    }
}

dependencies {
    api(project(":core:common"))
    api(project(":core:network"))
    api(project(":core:service"))
    api(project(":core:ui"))
    api(project(":domain"))
    api(project(":data"))
    api(project(":feature:inspector"))
    api(project(":feature:feed"))
    api(project(":feature:mock"))
    api(project(":feature:db"))
    api(project(":feature:curl"))
    api(project(":feature:settings"))
    api(project(":feature:detail"))
    api(project(":feature:logcat"))
    api(project(":feature:leaks"))
    api(project(":feature:profiler"))
    api(project(":feature:tools"))
    api(project(":feature:recomposition"))
    api(project(":feature:lifecycle"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}

fun extractPublicFunctionNames(file: File): Set<String> {
    val regex = Regex(pattern = """^\s*fun\s+([A-Za-z0-9_]+)\s*\(""")
    return file.readLines()
        .mapNotNull { line -> regex.find(line)?.groupValues?.getOrNull(1) }
        .toSet()
}

tasks.register("verifyPublicApi") {
    description = "Verifies apptrace/no-op API parity and stable public API baseline."
    group = "verification"
    doLast {
        val debugFile = file("src/main/kotlin/com/apptrace/AppTrace.kt")
        val noOpFile = file("../apptrace-no-op/src/main/kotlin/com/apptrace/AppTrace.kt")
        val baselineFile = file("api/public-functions.txt")

        check(debugFile.exists()) { "Missing AppTrace debug source: ${debugFile.path}" }
        check(noOpFile.exists()) { "Missing AppTrace no-op source: ${noOpFile.path}" }
        check(baselineFile.exists()) {
            "Missing API baseline: ${baselineFile.path}. Create it intentionally before release."
        }

        val debugFunctions = extractPublicFunctionNames(file = debugFile)
        val noOpFunctions = extractPublicFunctionNames(file = noOpFile)
        check(debugFunctions == noOpFunctions) {
            "API parity mismatch between :apptrace and :apptrace-no-op.\nDebug: $debugFunctions\nNo-op: $noOpFunctions"
        }

        val baselineFunctions = baselineFile.readLines()
            .map { line -> line.trim() }
            .filter { line -> line.isNotBlank() && !line.startsWith("#") }
            .toSet()
        check(debugFunctions == baselineFunctions) {
            "Public API changed. Update apptrace/api/public-functions.txt intentionally.\nCurrent: $debugFunctions\nBaseline: $baselineFunctions"
        }
    }
}

tasks.named("check") {
    dependsOn("verifyPublicApi")
}
