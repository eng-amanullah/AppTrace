package com.apptrace.composeplugin

import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.AndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Gradle plugin that automatically instruments debug `@Composable` functions in the
 * host project to report recomposition counts to `AppTrace.trackRecomposition(...)`.
 *
 * Host apps add a single plugin line — zero lines needed inside any `@Composable`.
 * Release builds are completely untouched.
 */
class AppTraceComposeTrackerPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        val androidComponents = target.extensions.findByType(AndroidComponentsExtension::class.java)
            ?: return

        androidComponents.onVariants(
            selector = androidComponents.selector().withBuildType("debug"),
        ) { variant ->
            variant.instrumentation.transformClassesWith(
                RecompositionAsmClassVisitorFactory::class.java,
                InstrumentationScope.PROJECT,
            ) {}
            variant.instrumentation.setAsmFramesComputationMode(
                FramesComputationMode.COMPUTE_FRAMES_FOR_INSTRUMENTED_METHODS,
            )
        }
    }
}
