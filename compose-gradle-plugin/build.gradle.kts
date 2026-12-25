plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-gradle-plugin`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}

gradlePlugin {
    plugins {
        create("apptraceComposeTracker") {
            id = "com.apptrace.compose-tracker"
            implementationClass = "com.apptrace.composeplugin.AppTraceComposeTrackerPlugin"
        }
    }
}

dependencies {
    compileOnly("com.android.tools.build:gradle-api:${libs.versions.agp.get()}")
    implementation("org.ow2.asm:asm:9.7.1")
    testImplementation(libs.junit)
}
